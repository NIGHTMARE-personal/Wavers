package com.example.audio

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.domain.AncMode
import com.example.domain.AudioDevice
import com.example.domain.BatteryMode
import com.example.domain.BatteryTelemetry
import com.example.domain.DeviceCapabilities
import com.example.domain.FormFactor
import com.example.domain.GestureMap
import com.example.domain.GestureSideMap
import com.example.domain.ProtocolAdapter
import com.example.domain.SupportTier
import kotlin.math.roundToInt

private const val TAG = "BtProtocolRegistry"

/**
 * Real Bluetooth hardware protocol registry & live headset discovery.
 *
 * - Zero fake demo headsets, zero fake battery readouts, zero fake codecs.
 * - Reads real bonded + connected Bluetooth audio devices via BluetoothManager / AudioManager.
 * - Reads real OS-reported battery level via BluetoothDevice.getBatteryLevel() when exposed.
 * - Queries real active output sample rate and buffer latency from AudioManager.
 * - Strictly keeps ANC and gesture-remap registers locked unless a real vendor ProtocolAdapter
 *   matching the headset's BLE GATT UUID is registered.
 */
class BluetoothProtocolRegistry(
    private val context: Context,
    private val adapters: List<ProtocolAdapter> = emptyList(),
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    @Volatile
    private var a2dpProxy: BluetoothA2dp? = null

    @Volatile
    private var onA2dpReady: (() -> Unit)? = null

    @Volatile
    private var audioDeviceCallback: android.media.AudioDeviceCallback? = null

    init {
        bindA2dpProxyIfPermitted()
    }

    fun setOnA2dpReadyListener(listener: (() -> Unit)?) {
        onA2dpReady = listener
    }

    fun registerAudioRouteCallback(onRouteChanged: () -> Unit) {
        if (audioDeviceCallback != null) return
        val callback = object : android.media.AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                if (addedDevices?.any { isBluetoothAudioInfo(it) } == true) {
                    onRouteChanged()
                }
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                if (removedDevices?.any { isBluetoothAudioInfo(it) } == true) {
                    onRouteChanged()
                }
            }
        }
        audioDeviceCallback = callback
        try {
            audioManager.registerAudioDeviceCallback(callback, android.os.Handler(android.os.Looper.getMainLooper()))
        } catch (_: Exception) {
            audioDeviceCallback = null
        }
    }

    fun unregisterAudioRouteCallback() {
        val cb = audioDeviceCallback ?: return
        audioDeviceCallback = null
        runCatching { audioManager.unregisterAudioDeviceCallback(cb) }
    }

    private fun isBluetoothAudioInfo(info: AudioDeviceInfo): Boolean =
        info.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
            info.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
            info.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.type == AudioDeviceInfo.TYPE_BLE_SPEAKER)

    fun findAdapter(device: AudioDevice): ProtocolAdapter? =
        adapters.firstOrNull { it.matches(device) }

    fun hasConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH,
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun isBluetoothEnabled(): Boolean = try {
        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        btManager?.adapter?.isEnabled == true
    } catch (_: Exception) {
        false
    }

    @SuppressLint("MissingPermission")
    fun bindA2dpProxyIfPermitted() {
        if (!hasConnectPermission() || a2dpProxy != null) return
        try {
            val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val adapter = btManager?.adapter ?: return
            adapter.getProfileProxy(
                context.applicationContext,
                object : BluetoothProfile.ServiceListener {
                    override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
                        if (profile == BluetoothProfile.A2DP && proxy is BluetoothA2dp) {
                            a2dpProxy = proxy
                            onA2dpReady?.invoke()
                        }
                    }

                    override fun onServiceDisconnected(profile: Int) {
                        if (profile == BluetoothProfile.A2DP) {
                            a2dpProxy = null
                        }
                    }
                },
                BluetoothProfile.A2DP,
            )
        } catch (e: Exception) {
            Log.w(TAG, "A2DP proxy unavailable: ${e.message}")
        }
    }

    fun readOutputSampleRateHz(): Int? = try {
        audioManager.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull()
    } catch (_: Exception) {
        null
    }

    fun readOutputBufferLatencyMs(): Int? = try {
        val frames = audioManager.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER)?.toFloatOrNull()
        val rate = readOutputSampleRateHz()?.toFloat()
        if (frames != null && rate != null && rate > 0f) {
            ((frames / rate) * 1000f).roundToInt().coerceAtLeast(1)
        } else {
            null
        }
    } catch (_: Exception) {
        null
    }

    /**
     * Queries active AudioManager outputs to determine which Bluetooth device MAC addresses
     * and non-generic product names are actively connected for media/voice right now.
     */
    private fun getActiveBluetoothOutputs(): List<AudioDeviceInfo> = try {
        audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .filter { isBluetoothAudioInfo(it) }
    } catch (_: Exception) {
        emptyList()
    }

    fun getActiveBluetoothAudioNames(): Set<String> =
        getActiveBluetoothOutputs()
            .mapNotNull { it.productName?.toString()?.trim()?.takeIf { n -> n.isNotEmpty() && !n.equals("Bluetooth Audio", ignoreCase = true) } }
            .toSet()

    fun getActiveBluetoothAudioAddresses(): Set<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            getActiveBluetoothOutputs()
                .mapNotNull { it.address?.trim()?.uppercase()?.takeIf { a -> a.isNotEmpty() && a != "00:00:00:00:00:00" } }
                .toSet()
        } else {
            emptySet()
        }

    fun getActiveBluetoothAudioDeviceInfo(): AudioDeviceInfo? =
        getActiveBluetoothOutputs().firstOrNull()

    /**
     * Strict real-world check for whether a specific Bluetooth device is actively connected
     * for audio (not just bonded, idle BLE, or stale cached ACL state).
     */
    @SuppressLint("MissingPermission")
    fun isDeviceAudioConnected(btDevice: BluetoothDevice): Boolean {
        val addr = try { btDevice.address?.uppercase() } catch (_: SecurityException) { null }
        val name = try { btDevice.name?.trim() } catch (_: SecurityException) { null }
        val activeOutputs = getActiveBluetoothOutputs()
        if (addr != null) {
            val a2dpConnected = try {
                a2dpProxy?.connectedDevices?.any { it.address?.equals(addr, ignoreCase = true) == true } == true
            } catch (_: Exception) {
                false
            }
            if (a2dpConnected) return true
            if (addr in getActiveBluetoothAudioAddresses()) return true
        }
        val unnamedOutputs = activeOutputs.filter {
            Build.VERSION.SDK_INT < Build.VERSION_CODES.P || it.address.isNullOrBlank() || it.address == "00:00:00:00:00:00"
        }
        if (!name.isNullOrBlank() && !name.equals("Bluetooth Audio", ignoreCase = true)) {
            return unnamedOutputs.any { it.productName?.toString()?.trim().equals(name, ignoreCase = true) }
        }
        return false
    }

    /**
     * Reads all real paired Bluetooth audio devices and flags which ones are truly connected
     * right now via A2DP proxy or active AudioManager output routing.
     * Sorts connected headsets first.
     */
    @SuppressLint("MissingPermission")
    fun discoverPairedAudioDevices(forceDisconnectedAddress: String? = null): List<AudioDevice> {
        if (!hasConnectPermission()) return emptyList()
        bindA2dpProxyIfPermitted()
        return try {
            val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val adapter = btManager?.adapter ?: return emptyList()
            if (!adapter.isEnabled) return emptyList()

            val activeOutputs = getActiveBluetoothOutputs()
            val activeAddresses = getActiveBluetoothAudioAddresses()
            val unnamedActiveRouteNames = activeOutputs
                .filter {
                    Build.VERSION.SDK_INT < Build.VERSION_CODES.P ||
                        it.address.isNullOrBlank() ||
                        it.address == "00:00:00:00:00:00"
                }
                .mapNotNull {
                    it.productName?.toString()?.trim()?.takeIf { n ->
                        n.isNotEmpty() && !n.equals("Bluetooth Audio", ignoreCase = true)
                    }
                }
                .toSet()

            val connectedA2dpAddresses = try {
                a2dpProxy?.connectedDevices?.mapNotNull { it.address?.uppercase() }?.toSet().orEmpty()
            } catch (_: Exception) {
                emptySet()
            }
            val activeAudioInfo = activeOutputs.firstOrNull()
            val bufferMs = readOutputBufferLatencyMs()
            val forcedOff = forceDisconnectedAddress?.uppercase()

            adapter.bondedDevices.orEmpty()
                .filter { isAudioDevice(it) }
                .map { bt ->
                    val name = bt.name?.takeIf { it.isNotBlank() } ?: "Bluetooth Audio"
                    val addr = bt.address ?: name
                    val upperAddr = addr.uppercase()
                    val isConnected = upperAddr != forcedOff && (
                        upperAddr in connectedA2dpAddresses ||
                            upperAddr in activeAddresses ||
                            (!name.equals("Bluetooth Audio", ignoreCase = true) &&
                                unnamedActiveRouteNames.any { it.equals(name, ignoreCase = true) })
                        )

                    val deviceClass = bt.bluetoothClass?.deviceClass
                    val isOverEar = deviceClass == BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES ||
                        deviceClass == BluetoothClass.Device.AUDIO_VIDEO_WEARABLE_HEADSET

                    val matchedAdapter = adapters.firstOrNull { p ->
                        p.serviceUuidPrefix != null &&
                            bt.uuids?.any { uuid ->
                                uuid.uuid.toString().lowercase().startsWith(p.serviceUuidPrefix!!.lowercase())
                            } == true
                    }

                    val batteryPercent = readHiddenBatteryLevel(bt)
                    val (codecName, codecRate) = if (isConnected) {
                        readActiveCodecInfo(bt, activeAudioInfo)
                    } else {
                        (if (activeAudioInfo?.type == AudioDeviceInfo.TYPE_BLE_HEADSET) "LC3" else "A2DP") to null
                    }

                    AudioDevice(
                        id = "bt-${addr.replace(":", "").lowercase()}",
                        name = name,
                        vendorLabel = if (isConnected) {
                            "Connected · $addr"
                        } else {
                            "Paired · $addr"
                        },
                        formFactor = if (isOverEar) FormFactor.HEADSET else FormFactor.EARBUDS,
                        codec = codecName,
                        sampleRateHz = codecRate ?: if (isConnected) readOutputSampleRateHz() else null,
                        latencyMs = if (isConnected) bufferMs else null,
                        defaultPresetId = "factory-general",
                        isConnected = isConnected,
                        isRealBluetooth = true,
                        bluetoothAddress = addr,
                        battery = BatteryTelemetry(
                            left = batteryPercent,
                            right = null,
                            casePercent = null,
                            mode = if (batteryPercent != null) BatteryMode.COMBINED else BatteryMode.UNAVAILABLE,
                        ),
                        capabilities = DeviceCapabilities(
                            battery = if (batteryPercent != null) SupportTier.BLE_GENERIC else SupportTier.UNSUPPORTED,
                            ancControl = if (matchedAdapter != null) SupportTier.VENDOR_GATT else SupportTier.UNSUPPORTED,
                            gestureRemap = if (matchedAdapter != null) SupportTier.VENDOR_GATT else SupportTier.UNSUPPORTED,
                            protocolNote = when {
                                matchedAdapter != null ->
                                    "Vendor protocol matched (${matchedAdapter.displayName}). Hardware ANC & gesture registers unlocked."
                                isConnected ->
                                    "Live Bluetooth ${codecName} link active. 10-band EQ, Master Gain, Leveling, Q, Balance, and Live Translate run universally. ANC & touch registers require a vendor BLE GATT adapter."
                                else ->
                                    "Paired headset is currently disconnected. Connect it to apply real-time audio routing and battery updates."
                            },
                        ),
                        ancSupportedModes = if (matchedAdapter != null) {
                            listOf(AncMode.OFF, AncMode.ANC, AncMode.ADAPTIVE, AncMode.TRANSPARENCY)
                        } else {
                            listOf(AncMode.OFF)
                        },
                        ancMode = AncMode.OFF,
                        ancDepth = 0,
                        gestures = GestureMap(left = GestureSideMap(), right = GestureSideMap()),
                        savedBalance = 0,
                        lastMeasuredLeftDb = null,
                        lastMeasuredRightDb = null,
                        calibrationNote = "No sweep logged yet — run real phone mic calibration to measure L/R output.",
                    )
                }
                .sortedWith(compareByDescending<AudioDevice> { it.isConnected }.thenBy { it.name })
        } catch (e: Exception) {
            Log.w(TAG, "Bluetooth discovery error: ${e.message}")
            emptyList()
        }
    }

    @SuppressLint("MissingPermission")
    fun readDeviceSnapshot(device: BluetoothDevice): Triple<String, Int?, FormFactor> {
        val name = try {
            device.name?.takeIf { it.isNotBlank() } ?: "Bluetooth Audio"
        } catch (_: SecurityException) {
            "Bluetooth Audio"
        }
        val battery = readHiddenBatteryLevel(device)
        val formFactor = try {
            val dc = device.bluetoothClass?.deviceClass
            if (dc == BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES) FormFactor.HEADSET else FormFactor.EARBUDS
        } catch (_: Exception) {
            FormFactor.EARBUDS
        }
        return Triple(name, battery, formFactor)
    }

    fun isAudioDevice(device: BluetoothDevice): Boolean = try {
        val btClass = device.bluetoothClass ?: return false
        btClass.majorDeviceClass == BluetoothClass.Device.Major.AUDIO_VIDEO ||
            btClass.deviceClass == BluetoothClass.Device.AUDIO_VIDEO_HANDSFREE ||
            btClass.deviceClass == BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES ||
            btClass.deviceClass == BluetoothClass.Device.AUDIO_VIDEO_WEARABLE_HEADSET ||
            btClass.deviceClass == BluetoothClass.Device.AUDIO_VIDEO_PORTABLE_AUDIO
    } catch (_: SecurityException) {
        false
    }

    private fun readHiddenBatteryLevel(device: BluetoothDevice): Int? = try {
        val method = device.javaClass.getMethod("getBatteryLevel")
        val value = method.invoke(device) as? Int
        if (value != null && value in 0..100) value else null
    } catch (_: Exception) {
        null
    }

    /**
     * Attempts to read the live A2DP negotiated codec & sample rate via BluetoothA2dp reflection.
     * Falls back cleanly to the real AudioDeviceInfo type label when hidden APIs are restricted.
     */
    private fun readActiveCodecInfo(
        device: BluetoothDevice,
        audioInfo: AudioDeviceInfo?,
    ): Pair<String, Int?> {
        try {
            val proxy = a2dpProxy
            if (proxy != null) {
                val getCodecStatus = proxy.javaClass.getMethod("getCodecStatus", BluetoothDevice::class.java)
                val status = getCodecStatus.invoke(proxy, device)
                if (status != null) {
                    val config = status.javaClass.getMethod("getCodecConfig").invoke(status)
                    if (config != null) {
                        val codecType = config.javaClass.getMethod("getCodecType").invoke(config) as? Int
                        val sampleRateMask = config.javaClass.getMethod("getSampleRate").invoke(config) as? Int
                        val codecLabel = when (codecType) {
                            0 -> "SBC"
                            1 -> "AAC"
                            2 -> "aptX"
                            3 -> "aptX HD"
                            4 -> "LDAC"
                            5 -> "LC3"
                            6 -> "Opus"
                            else -> "A2DP"
                        }
                        val hz = when {
                            sampleRateMask == null -> null
                            (sampleRateMask and 0x20) != 0 -> 192000
                            (sampleRateMask and 0x10) != 0 -> 176400
                            (sampleRateMask and 0x08) != 0 -> 96000
                            (sampleRateMask and 0x04) != 0 -> 88200
                            (sampleRateMask and 0x02) != 0 -> 48000
                            (sampleRateMask and 0x01) != 0 -> 44100
                            else -> null
                        }
                        return codecLabel to hz
                    }
                }
            }
        } catch (_: Exception) {
            // Android may restrict hidden BluetoothA2dp codec reflection on some builds
        }
        val fallbackLabel = when (audioInfo?.type) {
            AudioDeviceInfo.TYPE_BLE_HEADSET -> "LC3"
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "SCO"
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "A2DP"
            else -> "BT Audio"
        }
        val fallbackRate = audioInfo?.sampleRates?.maxOrNull()
        return fallbackLabel to fallbackRate
    }
}
