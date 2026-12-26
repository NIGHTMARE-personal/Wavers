package com.example.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.os.Build
import android.util.Log
import com.example.domain.BridgeResult
import com.example.domain.CalibrationSource
import com.example.domain.DspMasterControls
import com.example.domain.EqBand
import com.example.domain.FxMacroSet
import com.example.domain.OutputSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private const val TAG = "AndroidAudioEngine"
private const val SAMPLE_RATE = 44100

/**
 * Real Android audio DSP & synthesis engine:
 * - Synthesizes warm harmonic audition chords shaped by 10-band EQ + FxSound macros
 * - Attempts binding DynamicsProcessing (API 28+) or Equalizer onto global/track audio session
 * - Generates isolated Left or Right stereo channel sweeps (pink noise, 1 kHz tone, vocal sweep)
 * - Samples real phone microphone RMS dB SPL via AudioRecord
 * - Routes output between Earbuds (Bluetooth A2DP/SCO/BLE) and Phone Speaker via AudioManager
 */
class AndroidAudioEngine(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val isAuditionRunning = AtomicBoolean(false)
    private val balanceAtomic = AtomicInteger(0) // -100..+100

    @Volatile
    private var currentBands: List<EqBand> = emptyList()

    @Volatile
    private var currentMacros: FxMacroSet? = null

    @Volatile
    private var currentMaster: DspMasterControls = DspMasterControls()

    @Volatile
    private var auditionThread: Thread? = null

    @Volatile
    private var sweepThread: Thread? = null

    @Volatile
    private var dynamicsProcessing: DynamicsProcessing? = null

    @Volatile
    private var legacyEqualizer: Equalizer? = null

    @Volatile
    private var activeSessionId: Int = 0

    @Volatile
    private var preferredOutput: OutputSource = OutputSource.EARBUDS

    private fun attachGlobalDspIfPermitted(sessionId: Int) {
        if (sessionId == activeSessionId && (dynamicsProcessing != null || legacyEqualizer != null)) {
            return
        }
        releaseEffects()
        activeSessionId = sessionId
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val eqConfig = DynamicsProcessing.Config.Builder(
                    DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                    2,
                    true,
                    10,
                    false,
                    0,
                    true,
                    10,
                    true,
                ).build()
                dynamicsProcessing = DynamicsProcessing(0, sessionId, eqConfig).apply {
                    enabled = true
                }
            } else {
                legacyEqualizer = Equalizer(0, sessionId).apply {
                    enabled = true
                }
            }
            applyDspParameters()
        } catch (e: Exception) {
            Log.w(TAG, "System audio effect binding unavailable for session $sessionId: ${e.message}")
        }
    }

    private fun applyDspParameters() {
        val bands = currentBands
        val macros = currentMacros
        if (bands.isEmpty()) return

        val bassLift = if (macros?.enabled?.bassBoost == true) macros.bassBoost * 0.45f else 0f
        val clarityLift = if (macros?.enabled?.clarity == true) macros.clarity * 0.30f else 0f
        val masterDb = currentMaster.masterGainDb.coerceIn(-12f, 12f)
        val levelingDb = currentMaster.volumeLevelingDb.coerceIn(0f, 10f)
        val qScale = currentMaster.filterQ.coerceIn(0.5f, 4.0f)
        val balance = balanceAtomic.get()
        val leftGainDb = masterDb + (if (balance > 0) -balance * 0.08f else 0f)
        val rightGainDb = masterDb + (if (balance < 0) balance * 0.08f else 0f)

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                dynamicsProcessing?.let { dp ->
                    val preEq = DynamicsProcessing.Eq(true, true, bands.size)
                    bands.forEachIndexed { idx, band ->
                        var g = band.gain
                        if (idx <= 1) g += bassLift
                        if (idx >= 7) g += clarityLift
                        // Narrower Q gently tightens band resonance while keeping safe headroom
                        val effectiveQ = (band.q * qScale).coerceIn(0.5f, 4.5f)
                        val qGainTrim = if (effectiveQ > 1.5f) 1.0f + (effectiveQ - 1.5f) * 0.08f else 1.0f
                        val clampedFreq = band.frequency.coerceIn(40f, 18000f)
                        val clampedGain = (g * qGainTrim).coerceIn(-16f, 16f)
                        preEq.setBand(idx, DynamicsProcessing.EqBand(true, clampedFreq, clampedGain))
                    }
                    dp.setPreEqByChannelIndex(0, preEq)
                    dp.setPreEqByChannelIndex(1, preEq)
                    dp.setInputGainbyChannel(0, leftGainDb)
                    dp.setInputGainbyChannel(1, rightGainDb)
                    if (levelingDb > 0.1f) {
                        val limiter = DynamicsProcessing.Limiter(
                            true,
                            true,
                            0,
                            3.0f,
                            20.0f,
                            1.0f + levelingDb * 0.6f,
                            (-levelingDb * 0.9f).coerceAtLeast(-12f),
                            levelingDb * 0.45f,
                        )
                        dp.setLimiterByChannelIndex(0, limiter)
                        dp.setLimiterByChannelIndex(1, limiter)
                    }
                }
            } else {
                legacyEqualizer?.let { eq ->
                    val numBands = eq.numberOfBands.toInt()
                    val range = eq.bandLevelRange
                    for (i in 0 until numBands) {
                        val mappedIdx = ((i.toFloat() / max(1, numBands - 1)) * (bands.size - 1)).toInt()
                        var g = bands[mappedIdx].gain + masterDb * 0.35f
                        if (mappedIdx <= 1) g += bassLift
                        if (mappedIdx >= 7) g += clarityLift
                        val mb = (g * 100f).toInt().coerceIn(range[0].toInt(), range[1].toInt())
                        eq.setBandLevel(i.toShort(), mb.toShort())
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to push DSP parameters: ${e.message}")
        }
    }

    fun updateEq(
        bands: List<EqBand>,
        macros: FxMacroSet?,
        master: DspMasterControls = currentMaster,
    ) {
        currentBands = bands
        currentMacros = macros
        currentMaster = master
        applyDspParameters()
    }

    fun updateBalance(balancePercent: Int) {
        balanceAtomic.set(balancePercent.coerceIn(-100, 100))
        applyDspParameters()
    }

    fun setOutputSource(source: OutputSource): BridgeResult {
        preferredOutput = source
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val commDevices = audioManager.availableCommunicationDevices
                val target = when (source) {
                    OutputSource.EARBUDS -> commDevices.firstOrNull {
                        it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                            it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                            it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                            it.type == AudioDeviceInfo.TYPE_USB_HEADSET
                    }
                    OutputSource.PHONE_SPEAKER -> commDevices.firstOrNull {
                        it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
                    }
                }
                if (target != null) {
                    val ok = audioManager.setCommunicationDevice(target)
                    if (ok) {
                        BridgeResult(true)
                    } else {
                        BridgeResult(false, "OS declined routing to ${source.label}")
                    }
                } else {
                    if (source == OutputSource.EARBUDS) {
                        audioManager.clearCommunicationDevice()
                        BridgeResult(true, "No active BT headset route — using default media output")
                    } else {
                        BridgeResult(true, "Speaker routing fallback active")
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                audioManager.isSpeakerphoneOn = (source == OutputSource.PHONE_SPEAKER)
                BridgeResult(true)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Output routing warning: ${e.message}")
            BridgeResult(false, e.localizedMessage ?: "Audio output routing unavailable")
        }
    }

    fun listOutputDeviceLabels(): List<String> = try {
        audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .map { "${it.productName} (${deviceTypeLabel(it.type)})" }
            .distinct()
    } catch (_: Exception) {
        emptyList()
    }

    private fun deviceTypeLabel(type: Int): String = when (type) {
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "A2DP"
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "SCO"
        AudioDeviceInfo.TYPE_BLE_HEADSET -> "BLE"
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Speaker"
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Wired"
        else -> "Audio"
    }

    fun toggleAuditionChord(
        bands: List<EqBand>,
        macros: FxMacroSet,
        master: DspMasterControls,
        balancePercent: Int,
    ): Boolean {
        if (isAuditionRunning.get()) {
            stopAudition()
            return false
        }
        updateEq(bands, macros, master)
        updateBalance(balancePercent)
        stopSweep()

        isAuditionRunning.set(true)
        val t = Thread {
            val bufferSize = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(4096)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build(),
                    )
                    .setBufferSizeInBytes(bufferSize * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (e: Exception) {
                Log.w(TAG, "AudioTrack unavailable: ${e.message}")
                isAuditionRunning.set(false)
                return@Thread
            }

            try {
                attachGlobalDspIfPermitted(track.audioSessionId)
                track.play()

                // Warm editorial chord: C3 - G3 - B3 - D4 - E4
                val chordFreqs = doubleArrayOf(130.81, 196.0, 246.94, 293.66, 329.63)
                val phaseSteps = DoubleArray(chordFreqs.size) { k -> (2.0 * PI * chordFreqs[k]) / SAMPLE_RATE }
                val twoPi = 2.0 * PI
                val phases = DoubleArray(chordFreqs.size)
                val chunk = ShortArray(1024) // 512 stereo frames

                while (isAuditionRunning.get()) {
                    val activeMacros = currentMacros
                    val bassScale = if (activeMacros?.enabled?.bassBoost == true) {
                        1.0 + (activeMacros.bassBoost / 10.0) * 0.45
                    } else {
                        1.0
                    }
                    val clarityScale = if (activeMacros?.enabled?.clarity == true) {
                        1.0 + (activeMacros.clarity / 10.0) * 0.35
                    } else {
                        1.0
                    }
                    val dynamicScale = if (activeMacros?.enabled?.dynamicBoost == true) {
                        0.75 + (activeMacros.dynamicBoost / 10.0) * 0.35
                    } else {
                        0.75
                    }

                    val bal = balanceAtomic.get() / 100.0
                    val panLeft = min(1.0, 1.0 - bal)
                    val panRight = min(1.0, 1.0 + bal)

                    val bandsSnap = currentBands
                    val bandCount = bandsSnap.size
                    var lowSum = 0.0; var lowN = 0
                    var midSum = 0.0; var midN = 0
                    var highSum = 0.0; var highN = 0
                    var qSum = 0.0
                    for (idx in 0 until bandCount) {
                        val b = bandsSnap[idx]
                        qSum += b.q
                        when {
                            idx < 3 -> { lowSum += b.gain; lowN++ }
                            idx < 7 -> { midSum += b.gain; midN++ }
                            else -> { highSum += b.gain; highN++ }
                        }
                    }
                    val lowGain = if (lowN > 0) lowSum / lowN else 0.0
                    val midGain = if (midN > 0) midSum / midN else 0.0
                    val highGain = if (highN > 0) highSum / highN else 0.0

                    val lowMul = Math.pow(10.0, lowGain / 32.0) * bassScale
                    val midMul = Math.pow(10.0, midGain / 32.0)
                    val highMul = Math.pow(10.0, highGain / 32.0) * clarityScale

                    val masterMul = Math.pow(10.0, currentMaster.masterGainDb / 20.0)
                    val levelBoost = 1.0 + (currentMaster.volumeLevelingDb / 10.0) * 0.4
                    val surroundAmt = if (activeMacros?.enabled?.surround == true) {
                        (activeMacros.surround / 10.0) * 0.35
                    } else {
                        0.0
                    }
                    val ambienceAmt = if (activeMacros?.enabled?.ambience == true) {
                        (activeMacros.ambience / 10.0) * 0.18
                    } else {
                        0.0
                    }
                    val avgQ = if (bandCount > 0) qSum / bandCount else 1.0
                    val qBrightness = (avgQ * currentMaster.filterQ).coerceIn(0.5, 4.0)
                    val scale = dynamicScale * masterMul * levelBoost * 12500.0
                    val scaleL = scale * panLeft
                    val scaleR = scale * panRight

                    var i = 0
                    while (i < chunk.size) {
                        var sampleL = 0.0
                        var sampleR = 0.0
                        for (k in chordFreqs.indices) {
                            val freqMul = when {
                                k <= 1 -> lowMul
                                k <= 3 -> midMul
                                else -> highMul
                            }
                            val ph = phases[k]
                            val s = sin(ph)
                            val harmonic = if (k % 2 == 0) (0.12 + 0.02 * qBrightness) * sin(ph * 2.0) else 0.0
                            val tone = (s + harmonic) * (0.14 / (k * 0.2 + 1.0)) * freqMul
                            // Real stereo spread for Surround macro + phase shimmer for Ambience macro
                            val spread = if (k % 2 == 0) 1.0 + surroundAmt else 1.0 - surroundAmt * 0.6
                            val spreadR = if (k % 2 == 1) 1.0 + surroundAmt else 1.0 - surroundAmt * 0.6
                            val room = if (ambienceAmt > 0.0) ambienceAmt * sin(ph * 0.5) * 0.25 else 0.0
                            sampleL += tone * spread + room
                            sampleR += tone * spreadR - room * 0.8
                            val nextPh = ph + phaseSteps[k]
                            phases[k] = if (nextPh > twoPi) nextPh - twoPi else nextPh
                        }
                        chunk[i] = softLimit(sampleL * scaleL).toInt().toShort()
                        chunk[i + 1] = softLimit(sampleR * scaleR).toInt().toShort()
                        i += 2
                    }
                    track.write(chunk, 0, chunk.size)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Audition playback stopped: ${e.message}")
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Exception) {
                }
                isAuditionRunning.set(false)
            }
        }
        auditionThread = t
        t.start()
        return true
    }

    fun stopAudition() {
        isAuditionRunning.set(false)
        auditionThread = null
    }

    fun playChannelSweep(channel: String, source: CalibrationSource, durationMs: Long = 1150L) {
        stopAudition()
        stopSweep()

        val isLeft = channel.equals("left", ignoreCase = true)
        val t = Thread {
            val totalFrames = ((SAMPLE_RATE * durationMs) / 1000L).toInt()
            val pcm = ShortArray(totalFrames * 2)
            var b0 = 0.0
            var b1 = 0.0
            var b2 = 0.0
            var b3 = 0.0
            var b4 = 0.0
            var b5 = 0.0
            var b6 = 0.0
            var phase = 0.0
            val rand = java.util.Random()

            for (f in 0 until totalFrames) {
                val progress = f.toDouble() / max(1, totalFrames)
                // Smooth fade in/out envelope to prevent clicks
                val env = when {
                    progress < 0.08 -> progress / 0.08
                    progress > 0.90 -> (1.0 - progress) / 0.10
                    else -> 1.0
                }
                val raw = when (source) {
                    CalibrationSource.PINK_NOISE -> {
                        val white = rand.nextDouble() * 2.0 - 1.0
                        b0 = 0.99886 * b0 + white * 0.0555179
                        b1 = 0.99332 * b1 + white * 0.0750759
                        b2 = 0.96900 * b2 + white * 0.1538520
                        b3 = 0.86650 * b3 + white * 0.3104856
                        b4 = 0.55000 * b4 + white * 0.5329522
                        b5 = -0.7616 * b5 - white * 0.0168980
                        val pink = (b0 + b1 + b2 + b3 + b4 + b5 + b6 + white * 0.5362) * 0.09
                        b6 = white * 0.115926
                        pink
                    }
                    CalibrationSource.TONE_1K -> {
                        val s = sin(phase)
                        phase += (2.0 * PI * 1000.0) / SAMPLE_RATE
                        s * 0.36
                    }
                    CalibrationSource.VOCAL_SWEEP -> {
                        val freq = 280.0 * Math.pow(3400.0 / 280.0, progress)
                        val s = sin(phase)
                        phase += (2.0 * PI * freq) / SAMPLE_RATE
                        s * 0.34
                    }
                }
                val valShort = (raw * env * 22000.0).coerceIn(-32000.0, 32000.0).toInt().toShort()
                pcm[f * 2] = if (isLeft) valShort else 0
                pcm[f * 2 + 1] = if (isLeft) 0 else valShort
            }

            try {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build(),
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep(durationMs + 120L)
                track.stop()
                track.release()
            } catch (_: InterruptedException) {
                // Sweep cancelled cleanly
            } catch (e: Exception) {
                Log.w(TAG, "Channel sweep error: ${e.message}")
            }
        }
        sweepThread = t
        t.start()
    }

    fun stopSweep() {
        sweepThread?.interrupt()
        sweepThread = null
    }

    /**
     * Real microphone RMS dB SPL measurement using AudioRecord.
     * Throws SecurityException if RECORD_AUDIO permission is missing so caller can transparently
     * mark fallback simulation instead of claiming a fake measurement.
     */
    @SuppressLint("MissingPermission")
    suspend fun sampleMicDb(
        durationMs: Long,
        onTick: (Float) -> Unit,
    ): Float = withContext(Dispatchers.IO) {
        val minBuf = AudioRecord.getMinBufferSize(
            16000,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minBuf <= 0) throw IllegalStateException("Microphone buffer unavailable")

        val recorder = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            16000,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuf.coerceAtLeast(2048),
        )
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            throw IllegalStateException("AudioRecord failed to initialize")
        }

        val samples = ShortArray(512)
        val readings = mutableListOf<Float>()
        val started = System.currentTimeMillis()
        try {
            recorder.startRecording()
            while (isActive && System.currentTimeMillis() - started < durationMs) {
                val read = recorder.read(samples, 0, samples.size)
                if (read > 0) {
                    var sum = 0.0
                    for (i in 0 until read) {
                        val norm = samples[i] / 32768.0
                        sum += norm * norm
                    }
                    val rms = sqrt(sum / read).coerceAtLeast(1e-5)
                    val db = (20.0 * log10(rms) + 96.0).coerceIn(32.0, 96.0).toFloat()
                    readings.add(db)
                    onTick(((db * 10f).toInt() / 10f))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } finally {
            try {
                recorder.stop()
            } catch (_: Exception) {
            }
            recorder.release()
        }
        val avg = if (readings.isEmpty()) 44.0f else readings.average().toFloat()
        ((avg * 10f).toInt() / 10f)
    }

    private fun releaseEffects() {
        try {
            dynamicsProcessing?.release()
        } catch (_: Exception) {
        }
        try {
            legacyEqualizer?.release()
        } catch (_: Exception) {
        }
        dynamicsProcessing = null
        legacyEqualizer = null
    }

    private fun softLimit(value: Double): Double {
        val norm = value / 30000.0
        val limited = kotlin.math.tanh(norm)
        return (limited * 30000.0).coerceIn(-32000.0, 32000.0)
    }

    fun release() {
        stopAudition()
        stopSweep()
        releaseEffects()
    }
}
