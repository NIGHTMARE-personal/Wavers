package com.example.ui

import android.app.Application
import android.content.Context
import android.media.AudioManager
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AndroidAudioBridge
import com.example.audio.AndroidAudioEngine
import com.example.audio.BluetoothEventBus
import com.example.audio.BluetoothHardwareEvent
import com.example.audio.BluetoothPopupOverlayController
import com.example.audio.BluetoothProtocolRegistry
import com.example.audio.GeminiTranslateService
import com.example.audio.SpeechPipeline
import com.example.audio.UniversalMediaController
import com.example.audio.WaversControlEvent
import com.example.audio.WaversControlEventBus
import com.example.audio.WaversMediaNotificationController
import com.example.data.DeviceCatalog
import com.example.data.DeviceProfileEntity
import com.example.data.FxSoundPresets
import com.example.data.ProfileCodec
import com.example.data.WaversDatabase
import com.example.data.WaversPrefs
import com.example.data.WaversRepository
import com.example.diagnostics.CrashLogEntry
import com.example.diagnostics.CrashReporter
import com.example.domain.AncMode
import com.example.domain.AppTab
import com.example.domain.AudioDevice
import com.example.domain.CalibrationSource
import com.example.domain.CalibrationStage
import com.example.domain.CalibrationStepState
import com.example.domain.DspMasterControls
import com.example.domain.EqBand
import com.example.domain.FxMacroSet
import com.example.domain.FxPreset
import com.example.domain.GestureAction
import com.example.domain.GestureSlot
import com.example.domain.MacroKey
import com.example.domain.OutputSource
import com.example.domain.ThemeMode
import com.example.domain.TranslateLine
import com.example.domain.TranslateMode
import com.example.domain.TranslateSpeed
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private const val TAG = "WaversViewModel"

data class WaversUiState(
    val themeMode: ThemeMode = ThemeMode.PAPER,
    val activeTab: AppTab = AppTab.STUDIO,
    val devices: List<AudioDevice> = emptyList(),
    val activeDeviceId: String = "system-phone-audio",
    val activePreset: FxPreset = FxSoundPresets.ALL.first(), // General
    val bands: List<EqBand> = FxSoundPresets.ALL.first().bands,
    val macros: FxMacroSet = FxSoundPresets.ALL.first().macros,
    val master: DspMasterControls = DspMasterControls(),
    val isAuditioning: Boolean = false,
    val popupOpen: Boolean = false,
    val presetsOpen: Boolean = false,
    val outputSource: OutputSource = OutputSource.EARBUDS,
    val calibrationSource: CalibrationSource = CalibrationSource.PINK_NOISE,
    val calibration: CalibrationStepState = CalibrationStepState(),
    val sourceLangCode: String = "ja",
    val targetLangCode: String = "en",
    val translateMode: TranslateMode = TranslateMode.EARBUD_LISTEN,
    val translateSpeed: TranslateSpeed = TranslateSpeed.FAST,
    val isListening: Boolean = false,
    val isTranslating: Boolean = false,
    val partialTranscript: String = "",
    val translateError: String? = null,
    val transcript: List<TranslateLine> = emptyList(),
    val toastMessage: String? = null,
    val hasBluetoothPermission: Boolean = false,
    val isBluetoothEnabled: Boolean = false,
    val autoPopupOutsideApp: Boolean = true,
    val pinnedNotificationEnabled: Boolean = false,
    val mediaNotificationEnabled: Boolean = false,
    val canDrawOverlays: Boolean = false,
    val detectedOutputs: List<String> = emptyList(),
    val customPresets: List<FxPreset> = emptyList(),
    val currentVolumePercent: Int = 50,
    val autoRestoreVolume: Boolean = true,
    val hearingAlertsEnabled: Boolean = true,
    val safeVolumeThreshold: Int = 85,
    val safeDurationLimitMin: Int = 60,
    val listeningMinutes: Int = 0,
    val hearingWarningMessage: String? = null,
    val showFirstRunSetup: Boolean = false,
    val settingsOpen: Boolean = false,
    val crashLogs: List<CrashLogEntry> = emptyList(),
) {
    val activeDevice: AudioDevice
        get() = devices.firstOrNull { it.id == activeDeviceId }
            ?: devices.firstOrNull()
            ?: DeviceCatalog.phoneAudioDevice(null, null)

    val hasConnectedBluetoothHeadset: Boolean
        get() = devices.any { it.isRealBluetooth && it.isConnected }

    val allPresets: List<FxPreset>
        get() = customPresets + FxSoundPresets.ALL
}

class WaversViewModel(application: Application) : AndroidViewModel(application) {

    private val database = WaversDatabase.getInstance(application)
    private val repository = WaversRepository(database)
    private val audioEngine = AndroidAudioEngine(application)
    private val protocolRegistry = BluetoothProtocolRegistry(application)
    private val geminiTranslate = GeminiTranslateService()
    private val speechPipeline = SpeechPipeline(application)
    private val bridge = AndroidAudioBridge(audioEngine, protocolRegistry, geminiTranslate)

    private val audioManager = application.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val _uiState = MutableStateFlow(
        WaversUiState(
            devices = listOf(
                DeviceCatalog.phoneAudioDevice(
                    sampleRateHz = protocolRegistry.readOutputSampleRateHz(),
                    bufferLatencyMs = protocolRegistry.readOutputBufferLatencyMs(),
                ),
            ),
            hasBluetoothPermission = protocolRegistry.hasConnectPermission(),
            isBluetoothEnabled = protocolRegistry.isBluetoothEnabled(),
            autoPopupOutsideApp = BluetoothPopupOverlayController.isAutoPopupEnabled(application),
            pinnedNotificationEnabled = BluetoothPopupOverlayController.isPinnedNotificationEnabled(application),
            mediaNotificationEnabled = WaversMediaNotificationController.isMediaNotificationEnabled(application),
            canDrawOverlays = BluetoothPopupOverlayController.canDrawOverlays(application),
            currentVolumePercent = readMusicVolumePercent(),
            hearingAlertsEnabled = WaversMediaNotificationController.isHearingAlertsEnabled(application),
            safeDurationLimitMin = WaversMediaNotificationController.getHearingLimitMinutes(application),
            showFirstRunSetup = !WaversPrefs.isFirstRunCompleted(application),
            translateSpeed = WaversPrefs.getTranslateSpeed(application),
            crashLogs = CrashReporter.readLogs(application),
        ),
    )
    val uiState: StateFlow<WaversUiState> = _uiState.asStateFlow()

    private var toastJob: Job? = null
    private var calibrationJob: Job? = null
    private var persistJob: Job? = null
    private var dspApplyJob: Job? = null
    private var activeListeningSeconds: Int = 0
    private var dismissedWarningAtMin: Int = -1
    private var lastConnectedBtIds: Set<String> = emptySet()

    init {
        protocolRegistry.setOnA2dpReadyListener {
            viewModelScope.launch { scanPairedBluetooth(silent = true) }
        }
        protocolRegistry.registerAudioRouteCallback {
            viewModelScope.launch {
                delay(200L)
                scanPairedBluetooth(silent = true)
            }
        }
        hydrateFromRoom()
        refreshSystemState()
        observeBluetoothHardwareEvents()
        observeControlEvents()
        observeMediaNotificationSync()
        startVolumeAndHearingMonitor()
        // NOTE: Popup does NOT auto-open on cold app launch. It only opens when a real
        // Bluetooth headset connects or when the user manually taps the Popup button.
    }

    private fun readMusicVolumePercent(): Int {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        return ((cur.toFloat() / max) * 100f).roundToInt().coerceIn(0, 100)
    }

    private fun writeMusicVolumePercent(percent: Int) {
        val clamped = percent.coerceIn(0, 100)
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = ((clamped / 100f) * max).roundToInt().coerceIn(0, max)
        try {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        } catch (_: SecurityException) {
            // Some DND modes block programmatic volume changes
        }
    }

    private fun observeControlEvents() {
        viewModelScope.launch {
            WaversControlEventBus.events.collect { event ->
                when (event) {
                    WaversControlEvent.CyclePreset -> cyclePreset()
                }
            }
        }
    }

    private fun observeMediaNotificationSync() {
        viewModelScope.launch {
            UniversalMediaController.state
                // Only rebuild the notification when metadata/play state/art actually changes.
                .distinctUntilChangedBy { Triple(it.title, it.artist, it.isPlaying) to it.albumArt?.generationId }
                .collect { playback ->
                    if (_uiState.value.mediaNotificationEnabled) {
                        WaversMediaNotificationController.showOrUpdate(
                            getApplication<Application>(),
                            playback,
                            _uiState.value.activePreset.name,
                        )
                    }
                }
        }
    }

    private fun startVolumeAndHearingMonitor() {
        viewModelScope.launch {
            while (true) {
                delay(15_000L)
                val vol = readMusicVolumePercent()
                val s = _uiState.value
                val isListeningBt = s.hasConnectedBluetoothHeadset && audioManager.isMusicActive
                if (isListeningBt) {
                    activeListeningSeconds += 15
                }
                val minutes = activeListeningSeconds / 60

                val warning = if (!s.hearingAlertsEnabled) {
                    null
                } else if (isListeningBt && vol >= s.safeVolumeThreshold) {
                    "Volume is at $vol%. Lowering below ${s.safeVolumeThreshold}% helps protect hearing."
                } else if (isListeningBt && minutes >= s.safeDurationLimitMin && dismissedWarningAtMin != minutes) {
                    "Listening for $minutes min straight — consider a short ear break."
                } else {
                    null
                }

                if (warning != null && warning != s.hearingWarningMessage) {
                    WaversMediaNotificationController.showHearingAlertIfNeeded(
                        getApplication<Application>(),
                        warning,
                    )
                }

                val nextWarning = warning ?: if (s.hearingWarningMessage != null && !isListeningBt) null else s.hearingWarningMessage
                // Skip emitting unchanged state to avoid unnecessary full-screen recompositions.
                if (vol != s.currentVolumePercent || minutes != s.listeningMinutes || nextWarning != s.hearingWarningMessage) {
                    _uiState.update { current ->
                        current.copy(
                            currentVolumePercent = vol,
                            listeningMinutes = minutes,
                            hearingWarningMessage = nextWarning,
                        )
                    }
                }
            }
        }
    }

    private fun observeBluetoothHardwareEvents() {
        viewModelScope.launch {
            BluetoothEventBus.events.collect { event ->
                when (event) {
                    is BluetoothHardwareEvent.Connected -> {
                        delay(450L) // Let Android A2DP/audio routing settle before reading specs
                        scanPairedBluetooth(silent = true)
                        val connectedId = event.address?.let { "bt-${it.replace(":", "").lowercase()}" }
                        val target = _uiState.value.devices.firstOrNull {
                            (connectedId != null && it.id == connectedId) ||
                                it.name.equals(event.name, ignoreCase = true)
                        }
                        if (target != null) {
                            selectDevice(target.id, openPopup = true)
                        } else {
                            _uiState.update { it.copy(popupOpen = true) }
                        }
                    }

                    is BluetoothHardwareEvent.Disconnected -> {
                        val addr = event.address
                        scanPairedBluetooth(silent = true, forceDisconnectedAddress = addr)
                        if (addr != null) {
                            val id = "bt-${addr.replace(":", "").lowercase()}"
                            if (_uiState.value.activeDeviceId == id || !_uiState.value.hasConnectedBluetoothHeadset) {
                                _uiState.update { it.copy(popupOpen = false) }
                                showToast("Headset disconnected")
                            }
                        }
                        viewModelScope.launch {
                            delay(500L)
                            scanPairedBluetooth(silent = true)
                        }
                    }

                    is BluetoothHardwareEvent.BatteryUpdated -> {
                        val addr = event.address ?: return@collect
                        val id = "bt-${addr.replace(":", "").lowercase()}"
                        _uiState.update { current ->
                            current.copy(
                                devices = current.devices.map { d ->
                                    if (d.id == id) {
                                        d.copy(
                                            battery = d.battery.copy(
                                                left = event.batteryPercent,
                                                mode = com.example.domain.BatteryMode.COMBINED,
                                            ),
                                            capabilities = d.capabilities.copy(
                                                battery = com.example.domain.SupportTier.BLE_GENERIC,
                                            ),
                                        )
                                    } else {
                                        d
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    private fun hydrateFromRoom() {
        viewModelScope.launch {
            try {
                repository.allProfiles.collect { profiles ->
                    if (profiles.isEmpty()) return@collect
                    val byId = profiles.associateBy { it.deviceId }
                    _uiState.update { current ->
                        val updatedDevices = current.devices.map { dev ->
                            val saved = byId[dev.id] ?: return@map dev
                            dev.copy(
                                savedBalance = saved.savedBalance,
                                lastMeasuredLeftDb = saved.lastMeasuredLeftDb,
                                lastMeasuredRightDb = saved.lastMeasuredRightDb,
                                calibrationNote = saved.calibrationNote.ifBlank { dev.calibrationNote },
                                ancMode = if (dev.ancSupportedModes.contains(ProfileCodec.parseAncMode(saved.ancMode))) {
                                    ProfileCodec.parseAncMode(saved.ancMode)
                                } else {
                                    dev.ancMode
                                },
                                ancDepth = saved.ancDepth,
                                gestures = ProfileCodec.decodeGestures(saved.gesturesJson, dev.gestures),
                            )
                        }
                        val activeSaved = byId[current.activeDeviceId]
                        if (activeSaved != null && current.calibration.stage == CalibrationStage.IDLE) {
                            val preset = current.allPresets.firstOrNull { it.id == activeSaved.activePresetId }
                                ?: FxSoundPresets.byId(activeSaved.activePresetId)
                            current.copy(
                                devices = updatedDevices,
                                outputSource = ProfileCodec.parseOutputSource(activeSaved.outputSource),
                                activePreset = preset,
                                bands = ProfileCodec.decodeBands(activeSaved.bandsJson, preset.bands),
                                macros = ProfileCodec.decodeMacros(activeSaved.macrosJson, preset.macros),
                                master = DspMasterControls(
                                    masterGainDb = activeSaved.masterGainDb,
                                    volumeLevelingDb = activeSaved.volumeLevelingDb,
                                    filterQ = activeSaved.filterQ,
                                ),
                                autoRestoreVolume = activeSaved.autoRestoreVolume,
                            )
                        } else {
                            current.copy(devices = updatedDevices)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Profile hydration warning: ${e.message}")
            }
        }

        viewModelScope.launch {
            try {
                repository.customPresetsFlow.collect { customs ->
                    _uiState.update { current ->
                        val activeStillExists = current.activePreset.id !in emptyList<String>() &&
                            (FxSoundPresets.ALL.any { it.id == current.activePreset.id } ||
                                customs.any { it.id == current.activePreset.id })
                        val nextActive = when {
                            customs.any { it.id == current.activePreset.id } ->
                                customs.first { it.id == current.activePreset.id }
                            activeStillExists -> current.activePreset
                            else -> FxSoundPresets.ALL.first()
                        }
                        current.copy(
                            customPresets = customs,
                            activePreset = nextActive,
                        )
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Custom preset hydration warning: ${e.message}")
            }
        }

        viewModelScope.launch {
            try {
                repository.transcriptFlow.collect { entities ->
                    val lines = entities.map {
                        TranslateLine(
                            id = it.id,
                            timestamp = it.timestamp,
                            speaker = it.speaker,
                            sourceLang = it.sourceLang,
                            sourceText = it.sourceText,
                            translatedLang = it.translatedLang,
                            translatedText = it.translatedText,
                        )
                    }
                    _uiState.update { it.copy(transcript = lines) }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Transcript hydration warning: ${e.message}")
            }
        }
    }

    private fun scheduleDspApply() {
        dspApplyJob?.cancel()
        dspApplyJob = viewModelScope.launch(Dispatchers.Default) {
            delay(35L)
            val s = _uiState.value
            bridge.applyEqProfile(s.activeDeviceId, s.bands, s.macros, s.master)
        }
    }

    private fun persistActiveDevice(override: AudioDevice? = null) {
        // Coalesce rapid slider drags into a single SQLite write on IO thread.
        persistJob?.cancel()
        persistJob = viewModelScope.launch(Dispatchers.IO) {
            delay(350L)
            val state = _uiState.value
            val device = override ?: state.activeDevice
            try {
                repository.saveProfile(
                    DeviceProfileEntity(
                        deviceId = device.id,
                        activePresetId = state.activePreset.id,
                        bandsJson = ProfileCodec.encodeBands(state.bands),
                        macrosJson = ProfileCodec.encodeMacros(state.macros),
                        savedBalance = device.savedBalance,
                        lastMeasuredLeftDb = device.lastMeasuredLeftDb,
                        lastMeasuredRightDb = device.lastMeasuredRightDb,
                        calibrationNote = device.calibrationNote,
                        outputSource = state.outputSource.name,
                        ancMode = device.ancMode.name,
                        ancDepth = device.ancDepth,
                        gesturesJson = ProfileCodec.encodeGestures(device.gestures),
                        masterGainDb = state.master.masterGainDb,
                        volumeLevelingDb = state.master.volumeLevelingDb,
                        filterQ = state.master.filterQ,
                        savedVolumePercent = state.currentVolumePercent,
                        autoRestoreVolume = state.autoRestoreVolume,
                    ),
                )
            } catch (e: Exception) {
                Log.w(TAG, "Failed to persist profile: ${e.message}")
            }
        }
    }

    fun refreshSystemState() {
        val app = getApplication<Application>()
        val hasPerm = protocolRegistry.hasConnectPermission()
        val btEnabled = protocolRegistry.isBluetoothEnabled()
        val outputs = audioEngine.listOutputDeviceLabels()
        val canOverlay = BluetoothPopupOverlayController.canDrawOverlays(app)
        val autoPopup = BluetoothPopupOverlayController.isAutoPopupEnabled(app)
        val pinned = BluetoothPopupOverlayController.isPinnedNotificationEnabled(app)
        val mediaNotif = WaversMediaNotificationController.isMediaNotificationEnabled(app)
        val vol = readMusicVolumePercent()

        _uiState.update {
            it.copy(
                hasBluetoothPermission = hasPerm,
                isBluetoothEnabled = btEnabled,
                detectedOutputs = outputs,
                canDrawOverlays = canOverlay,
                autoPopupOutsideApp = autoPopup,
                pinnedNotificationEnabled = pinned,
                mediaNotificationEnabled = mediaNotif,
                currentVolumePercent = vol,
                hearingAlertsEnabled = WaversMediaNotificationController.isHearingAlertsEnabled(app),
                safeDurationLimitMin = WaversMediaNotificationController.getHearingLimitMinutes(app),
            )
        }
        if (mediaNotif) {
            WaversMediaNotificationController.showOrUpdate(
                app,
                UniversalMediaController.state.value,
                _uiState.value.activePreset.name,
            )
        }
        if (hasPerm && btEnabled) {
            scanPairedBluetooth(silent = true)
        }
    }

    fun setMediaNotificationEnabled(enabled: Boolean) {
        val app = getApplication<Application>()
        WaversMediaNotificationController.setMediaNotificationEnabled(
            context = app,
            enabled = enabled,
            playback = UniversalMediaController.state.value,
            presetName = _uiState.value.activePreset.name,
        )
        _uiState.update { it.copy(mediaNotificationEnabled = enabled) }
        showToast(
            if (enabled) "Notification-shade media player enabled" else "Notification player hidden",
        )
    }

    fun setDeviceVolume(percent: Int) {
        val clamped = percent.coerceIn(0, 100)
        writeMusicVolumePercent(clamped)
        _uiState.update {
            it.copy(
                currentVolumePercent = clamped,
                hearingWarningMessage = if (it.hearingAlertsEnabled && it.hasConnectedBluetoothHeadset && clamped >= it.safeVolumeThreshold) {
                    "Volume is at $clamped%. Lowering below ${it.safeVolumeThreshold}% helps protect hearing."
                } else {
                    null
                },
            )
        }
        persistActiveDevice()
    }

    fun setAutoRestoreVolume(enabled: Boolean) {
        _uiState.update { it.copy(autoRestoreVolume = enabled) }
        persistActiveDevice()
        showToast(if (enabled) "Auto-restore headset volume enabled" else "Auto-restore volume disabled")
    }

    fun setHearingAlertsEnabled(enabled: Boolean) {
        val app = getApplication<Application>()
        WaversMediaNotificationController.setHearingAlertsEnabled(app, enabled)
        _uiState.update {
            it.copy(
                hearingAlertsEnabled = enabled,
                hearingWarningMessage = if (!enabled) null else it.hearingWarningMessage,
            )
        }
        showToast(if (enabled) "Hearing protection alerts active" else "Hearing alerts paused")
    }

    fun setSafeDurationLimit(minutes: Int) {
        val app = getApplication<Application>()
        WaversMediaNotificationController.setHearingLimitMinutes(app, minutes)
        _uiState.update { it.copy(safeDurationLimitMin = minutes) }
        showToast("Break reminder set to $minutes min")
    }

    fun dismissHearingWarning() {
        dismissedWarningAtMin = _uiState.value.listeningMinutes
        _uiState.update { it.copy(hearingWarningMessage = null) }
    }

    fun setPinnedNotificationEnabled(enabled: Boolean) {
        val app = getApplication<Application>()
        val s = _uiState.value
        BluetoothPopupOverlayController.setPinnedNotificationEnabled(
            context = app,
            enabled = enabled,
            deviceName = s.activeDevice.name,
            presetName = s.activePreset.name,
        )
        _uiState.update { it.copy(pinnedNotificationEnabled = enabled) }
        showToast(
            if (enabled) "Always-on popup shortcut pinned" else "Pinned shortcut removed",
        )
    }

    fun setAutoPopupOutsideApp(enabled: Boolean) {
        val app = getApplication<Application>()
        BluetoothPopupOverlayController.setAutoPopupEnabled(app, enabled)
        _uiState.update {
            it.copy(
                autoPopupOutsideApp = enabled,
                canDrawOverlays = BluetoothPopupOverlayController.canDrawOverlays(app),
            )
        }
        showToast(
            if (enabled) "Auto-popup on headset connect enabled" else "Auto-popup outside app paused",
        )
    }

    fun scanPairedBluetooth(silent: Boolean = false, forceDisconnectedAddress: String? = null) {
        val hasPerm = protocolRegistry.hasConnectPermission()
        val btEnabled = protocolRegistry.isBluetoothEnabled()
        val outputs = audioEngine.listOutputDeviceLabels()
        val phoneDevice = DeviceCatalog.phoneAudioDevice(
            sampleRateHz = protocolRegistry.readOutputSampleRateHz(),
            bufferLatencyMs = protocolRegistry.readOutputBufferLatencyMs(),
        )

        if (!hasPerm || !btEnabled) {
            lastConnectedBtIds = emptySet()
            _uiState.update { current ->
                current.copy(
                    hasBluetoothPermission = hasPerm,
                    isBluetoothEnabled = btEnabled,
                    detectedOutputs = outputs,
                    devices = listOf(phoneDevice),
                    activeDeviceId = phoneDevice.id,
                )
            }
            if (!silent) {
                showToast(
                    if (!hasPerm) "Grant Bluetooth permission to discover headsets"
                    else "Turn on Bluetooth to detect paired headsets",
                )
            }
            return
        }

        val paired = protocolRegistry.discoverPairedAudioDevices(forceDisconnectedAddress = forceDisconnectedAddress)
        val merged = paired + phoneDevice
        val nowConnectedIds = paired.filter { it.isConnected }.map { it.id }.toSet()
        val droppedIds = lastConnectedBtIds - nowConnectedIds
        lastConnectedBtIds = nowConnectedIds

        _uiState.update { current ->
            val currentStillConnected = paired.any { it.id == current.activeDeviceId && it.isConnected }
            val currentWasManuallyInspected = paired.any { it.id == current.activeDeviceId } &&
                current.activeDeviceId !in droppedIds &&
                forceDisconnectedAddress?.let { "bt-${it.replace(":", "").lowercase()}" } != current.activeDeviceId
            val preferredActive = when {
                currentStillConnected -> current.activeDeviceId
                nowConnectedIds.isNotEmpty() -> paired.first { it.isConnected }.id
                current.activeDeviceId == phoneDevice.id -> phoneDevice.id
                currentWasManuallyInspected -> phoneDevice.id
                else -> phoneDevice.id
            }
            current.copy(
                hasBluetoothPermission = true,
                isBluetoothEnabled = true,
                detectedOutputs = outputs,
                devices = merged,
                activeDeviceId = preferredActive,
            )
        }

        if (!silent) {
            val connectedCount = paired.count { it.isConnected }
            showToast(
                if (paired.isEmpty()) {
                    "No paired Bluetooth headsets found — pair one in Settings"
                } else {
                    "Found ${paired.size} paired · $connectedCount connected"
                },
            )
        }
    }

    fun toggleTheme() {
        _uiState.update {
            it.copy(
                themeMode = if (it.themeMode == ThemeMode.PAPER) ThemeMode.OBSIDIAN else ThemeMode.PAPER,
            )
        }
    }

    fun setTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun setPopupOpen(open: Boolean) {
        _uiState.update { it.copy(popupOpen = open) }
    }

    fun setPresetsOpen(open: Boolean) {
        _uiState.update { it.copy(presetsOpen = open) }
    }

    fun setSettingsOpen(open: Boolean) {
        if (open) {
            refreshSystemState()
            refreshCrashLogs()
        }
        _uiState.update { it.copy(settingsOpen = open) }
    }

    fun completeFirstRunSetup() {
        WaversPrefs.setFirstRunCompleted(getApplication(), true)
        _uiState.update { it.copy(showFirstRunSetup = false) }
        refreshSystemState()
    }

    fun reopenFirstRunSetup() {
        _uiState.update { it.copy(settingsOpen = false, showFirstRunSetup = true) }
    }

    fun refreshCrashLogs() {
        _uiState.update { it.copy(crashLogs = CrashReporter.readLogs(getApplication())) }
    }

    fun clearCrashLogs() {
        CrashReporter.clearLogs(getApplication())
        _uiState.update { it.copy(crashLogs = emptyList()) }
        showToast("Crash logs cleared")
    }

    fun resetAllAppData() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                database.clearAllTables()
                CrashReporter.clearLogs(getApplication())
            }
            launch(Dispatchers.Main) {
                resetEqFlat()
                _uiState.update {
                    it.copy(
                        transcript = emptyList(),
                        customPresets = emptyList(),
                        crashLogs = emptyList(),
                    )
                }
                showToast("Local data & presets reset")
            }
        }
    }

    fun selectDevice(id: String, openPopup: Boolean = false) {
        val next = _uiState.value.devices.firstOrNull { it.id == id } ?: return
        viewModelScope.launch {
            val saved = repository.getProfile(id)
            val all = _uiState.value.allPresets
            val preset = all.firstOrNull { it.id == (saved?.activePresetId ?: next.defaultPresetId) }
                ?: FxSoundPresets.byId(saved?.activePresetId ?: next.defaultPresetId)
            val bands = if (saved != null) ProfileCodec.decodeBands(saved.bandsJson, preset.bands) else preset.bands
            val macros = if (saved != null) ProfileCodec.decodeMacros(saved.macrosJson, preset.macros) else preset.macros
            val master = if (saved != null) {
                DspMasterControls(saved.masterGainDb, saved.volumeLevelingDb, saved.filterQ)
            } else {
                preset.master ?: DspMasterControls()
            }
            val balance = saved?.savedBalance ?: next.savedBalance
            val output = if (saved != null) {
                ProfileCodec.parseOutputSource(saved.outputSource)
            } else if (next.isRealBluetooth) {
                OutputSource.EARBUDS
            } else {
                OutputSource.PHONE_SPEAKER
            }

            val autoVol = saved?.autoRestoreVolume ?: true
            val restoredVol = if (autoVol && saved?.savedVolumePercent != null) {
                writeMusicVolumePercent(saved.savedVolumePercent)
                saved.savedVolumePercent
            } else {
                readMusicVolumePercent()
            }

            bridge.applyEqProfile(id, bands, macros, master)
            bridge.applyBalance(id, balance)
            bridge.setOutputSource(output)

            _uiState.update { current ->
                current.copy(
                    activeDeviceId = id,
                    activePreset = preset,
                    bands = bands,
                    macros = macros,
                    master = master,
                    outputSource = output,
                    autoRestoreVolume = autoVol,
                    currentVolumePercent = restoredVol,
                    calibration = CalibrationStepState(recommendedBalance = balance),
                    popupOpen = openPopup,
                )
            }
            if (_uiState.value.mediaNotificationEnabled) {
                WaversMediaNotificationController.showOrUpdate(
                    getApplication<Application>(),
                    UniversalMediaController.state.value,
                    preset.name,
                )
            }
        }
    }

    fun selectPreset(preset: FxPreset) {
        val nextBands = preset.bands.map { it.copy() }
        val nextMacros = preset.macros.copy(
            enabled = preset.macros.enabled.copy(),
            rawMains = preset.macros.rawMains.toList(),
        )
        val nextMaster = preset.master ?: _uiState.value.master
        _uiState.update {
            it.copy(
                activePreset = preset,
                bands = nextBands,
                macros = nextMacros,
                master = nextMaster,
            )
        }
        viewModelScope.launch {
            bridge.applyEqProfile(_uiState.value.activeDeviceId, nextBands, nextMacros, nextMaster)
        }
        if (_uiState.value.mediaNotificationEnabled) {
            WaversMediaNotificationController.showOrUpdate(
                getApplication<Application>(),
                UniversalMediaController.state.value,
                preset.name,
            )
        }
        persistActiveDevice()
        showToast("Applied · ${preset.name}")
    }

    fun cyclePreset() {
        val list = _uiState.value.allPresets
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.id == _uiState.value.activePreset.id }
        val next = list[(idx + 1) % list.size]
        selectPreset(next)
    }

    fun saveCustomPreset(name: String) {
        val s = _uiState.value
        viewModelScope.launch {
            val saved = repository.saveCustomPreset(
                name = name,
                bands = s.bands,
                macros = s.macros,
                master = s.master,
            )
            _uiState.update { it.copy(activePreset = saved) }
            persistActiveDevice()
            showToast("Saved preset · ${saved.name}")
        }
    }

    fun renameCustomPreset(id: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.renameCustomPreset(id, clean)
            showToast("Renamed to $clean")
        }
    }

    fun deleteCustomPreset(id: String) {
        viewModelScope.launch {
            repository.deleteCustomPreset(id)
            if (_uiState.value.activePreset.id == id) {
                selectPreset(FxSoundPresets.ALL.first())
            }
            showToast("Custom preset deleted")
        }
    }

    fun updateBandGain(index: Int, gain: Float) {
        val clamped = ((gain * 2f).roundToInt() / 2f).coerceIn(-12f, 12f)
        if (_uiState.value.bands.getOrNull(index)?.gain == clamped) return
        val updated = _uiState.value.bands.mapIndexed { idx, b ->
            if (idx == index) b.copy(gain = clamped) else b
        }
        _uiState.update { it.copy(bands = updated) }
        scheduleDspApply()
        persistActiveDevice()
    }

    fun updateBandQ(index: Int, q: Float) {
        val clamped = ((q * 10f).roundToInt() / 10f).coerceIn(0.4f, 4.0f)
        if (_uiState.value.bands.getOrNull(index)?.q == clamped) return
        val updated = _uiState.value.bands.mapIndexed { idx, b ->
            if (idx == index) b.copy(q = clamped) else b
        }
        _uiState.update { it.copy(bands = updated) }
        scheduleDspApply()
        persistActiveDevice()
    }

    fun updateMasterGain(gainDb: Float) {
        val clamped = ((gainDb * 2f).roundToInt() / 2f).coerceIn(-12f, 12f)
        if (_uiState.value.master.masterGainDb == clamped) return
        val next = _uiState.value.master.copy(masterGainDb = clamped)
        _uiState.update { it.copy(master = next) }
        scheduleDspApply()
        persistActiveDevice()
    }

    fun updateVolumeLeveling(levelDb: Float) {
        val clamped = ((levelDb * 2f).roundToInt() / 2f).coerceIn(0f, 10f)
        if (_uiState.value.master.volumeLevelingDb == clamped) return
        val next = _uiState.value.master.copy(volumeLevelingDb = clamped)
        _uiState.update { it.copy(master = next) }
        scheduleDspApply()
        persistActiveDevice()
    }

    fun updateFilterQ(filterQ: Float) {
        val clamped = ((filterQ * 10f).roundToInt() / 10f).coerceIn(0.5f, 4.0f)
        if (_uiState.value.master.filterQ == clamped) return
        val next = _uiState.value.master.copy(filterQ = clamped)
        _uiState.update { it.copy(master = next) }
        scheduleDspApply()
        persistActiveDevice()
    }

    fun updateMacroValue(key: MacroKey, value: Float) {
        val rounded = (value * 10f).roundToInt() / 10f
        if (_uiState.value.macros.valueOf(key) == rounded) return
        val updated = _uiState.value.macros.withValue(key, rounded)
        _uiState.update { it.copy(macros = updated) }
        scheduleDspApply()
        persistActiveDevice()
    }

    fun toggleMacro(key: MacroKey) {
        val current = _uiState.value.macros
        val updated = current.copy(enabled = current.enabled.toggle(key))
        _uiState.update { it.copy(macros = updated) }
        scheduleDspApply()
        persistActiveDevice()
    }

    fun resetEqFlat() {
        val flat = FxSoundPresets.flatDefault
        val defaultMaster = DspMasterControls()
        _uiState.update {
            it.copy(
                activePreset = flat,
                bands = flat.bands.map { b -> b.copy(q = 1.0f) },
                macros = flat.macros.copy(),
                master = defaultMaster,
            )
        }
        viewModelScope.launch {
            bridge.applyEqProfile(_uiState.value.activeDeviceId, _uiState.value.bands, _uiState.value.macros, defaultMaster)
        }
        setBalance(0)
        persistActiveDevice()
        showToast("Reset EQ, Q, Master & Balance to flat")
    }

    fun toggleAudition() {
        val s = _uiState.value
        val playing = audioEngine.toggleAuditionChord(s.bands, s.macros, s.master, s.activeDevice.savedBalance)
        _uiState.update { it.copy(isAuditioning = playing) }
        showToast(if (playing) "Audition tone playing — adjust any slider" else "Audition stopped")
    }

    fun setOutputSource(source: OutputSource) {
        _uiState.update { it.copy(outputSource = source) }
        viewModelScope.launch {
            val res = bridge.setOutputSource(source)
            persistActiveDevice()
            val label = if (source == OutputSource.EARBUDS) _uiState.value.activeDevice.name else "Phone Speaker"
            showToast(res.reason ?: "Output: $label")
        }
    }

    fun setBalance(balancePercent: Int) {
        val clamped = balancePercent.coerceIn(-100, 100)
        var updatedDevice: AudioDevice? = null
        _uiState.update { current ->
            val list = current.devices.map { d ->
                if (d.id == current.activeDeviceId) {
                    d.copy(savedBalance = clamped).also { updatedDevice = it }
                } else d
            }
            current.copy(devices = list)
        }
        viewModelScope.launch {
            bridge.applyBalance(_uiState.value.activeDeviceId, clamped)
        }
        updatedDevice?.let { persistActiveDevice(it) }
    }

    fun setCalibrationSource(source: CalibrationSource) {
        _uiState.update { it.copy(calibrationSource = source) }
    }

    fun playTestSide(side: String) {
        val src = _uiState.value.calibrationSource
        audioEngine.playChannelSweep(side, src, 950L)
        showToast("Playing ${src.label} on $side ear only")
    }

    /**
     * Real-only phone microphone SPL calibration. Zero fake/simulated sweep fallbacks.
     * If RECORD_AUDIO is denied or AudioRecord fails, transitions cleanly to CalibrationStage.ERROR.
     */
    fun runCalibration(hasMicPermission: Boolean) {
        if (!hasMicPermission) {
            _uiState.update {
                it.copy(
                    calibration = CalibrationStepState(
                        stage = CalibrationStage.ERROR,
                        errorMessage = "Microphone permission is required for real L/R calibration.",
                    ),
                )
            }
            showToast("Grant microphone permission to run real SPL calibration")
            return
        }

        calibrationJob?.cancel()
        calibrationJob = viewModelScope.launch {
            val device = _uiState.value.activeDevice
            val src = _uiState.value.calibrationSource

            _uiState.update {
                it.copy(
                    isAuditioning = false,
                    calibration = CalibrationStepState(
                        stage = CalibrationStage.MIC_CHECK,
                        usingRealMic = true,
                        liveLevelDb = 0f,
                    ),
                )
            }

            try {
                val ambientDb = audioEngine.sampleMicDb(750L) { db ->
                    _uiState.update { s ->
                        s.copy(calibration = s.calibration.copy(usingRealMic = true, liveLevelDb = db))
                    }
                }

                _uiState.update {
                    it.copy(
                        calibration = it.calibration.copy(
                            stage = CalibrationStage.LEFT_SWEEP,
                            ambientDb = ambientDb,
                        ),
                    )
                }
                audioEngine.playChannelSweep("left", src, 1200L)
                val measuredLeft = audioEngine.sampleMicDb(1150L) { db ->
                    _uiState.update { s ->
                        s.copy(calibration = s.calibration.copy(liveLevelDb = db))
                    }
                }

                _uiState.update {
                    it.copy(
                        calibration = it.calibration.copy(
                            stage = CalibrationStage.RIGHT_SWEEP,
                            leftDb = measuredLeft,
                        ),
                    )
                }
                audioEngine.playChannelSweep("right", src, 1200L)
                val measuredRight = audioEngine.sampleMicDb(1150L) { db ->
                    _uiState.update { s ->
                        s.copy(calibration = s.calibration.copy(liveLevelDb = db))
                    }
                }

                val deltaDb = (((measuredLeft - measuredRight) * 10f).roundToInt()) / 10f
                val offset = (deltaDb * 5f).roundToInt().coerceIn(-45, 45)
                val note = if (abs(deltaDb) < 0.3f) {
                    "Measured symmetric within ${String.format("%.1f", abs(deltaDb))} dB SPL (ambient ${String.format("%.1f", ambientDb)} dB)."
                } else {
                    val dir = if (offset > 0) "+$offset% R" else "$offset% L"
                    "Measured ${String.format("%.1f", abs(deltaDb))} dB delta — applied $dir compensation."
                }

                var updatedDevice: AudioDevice? = null
                _uiState.update { current ->
                    val list = current.devices.map { d ->
                        if (d.id == device.id) {
                            d.copy(
                                savedBalance = offset,
                                lastMeasuredLeftDb = measuredLeft,
                                lastMeasuredRightDb = measuredRight,
                                calibrationNote = note,
                            ).also { updatedDevice = it }
                        } else d
                    }
                    current.copy(
                        devices = list,
                        calibration = CalibrationStepState(
                            stage = CalibrationStage.APPLIED,
                            usingRealMic = true,
                            ambientDb = ambientDb,
                            leftDb = measuredLeft,
                            rightDb = measuredRight,
                            deltaDb = deltaDb,
                            recommendedBalance = offset,
                            liveLevelDb = ambientDb,
                        ),
                    )
                }
                bridge.applyBalance(device.id, offset)
                updatedDevice?.let { persistActiveDevice(it) }
                showToast("Measured: ${if (offset > 0) "+$offset% R" else "$offset% L"}")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Real mic calibration failed: ${e.message}")
                audioEngine.stopSweep()
                _uiState.update {
                    it.copy(
                        calibration = CalibrationStepState(
                            stage = CalibrationStage.ERROR,
                            errorMessage = e.localizedMessage ?: "Phone microphone unavailable for measurement.",
                        ),
                    )
                }
                showToast("Microphone unavailable — calibration stopped")
            }
        }
    }

    fun selectAncMode(mode: AncMode) {
        val device = _uiState.value.activeDevice
        viewModelScope.launch {
            val res = bridge.setAncMode(device, mode, device.ancDepth)
            if (!res.ok) {
                showToast(res.reason ?: "ANC unavailable on this headset")
                return@launch
            }
            var updatedDevice: AudioDevice? = null
            _uiState.update { current ->
                val list = current.devices.map { d ->
                    if (d.id == device.id) {
                        d.copy(ancMode = mode).also { updatedDevice = it }
                    } else d
                }
                current.copy(devices = list)
            }
            updatedDevice?.let { persistActiveDevice(it) }
            showToast("Noise mode: ${mode.label.uppercase()}")
        }
    }

    fun setAncDepth(depth: Int) {
        val clamped = depth.coerceIn(0, 100)
        var updatedDevice: AudioDevice? = null
        _uiState.update { current ->
            val list = current.devices.map { d ->
                if (d.id == current.activeDeviceId) {
                    d.copy(ancDepth = clamped).also { updatedDevice = it }
                } else d
            }
            current.copy(devices = list)
        }
        updatedDevice?.let { persistActiveDevice(it) }
    }

    fun setGestureAction(side: String, slot: GestureSlot, action: GestureAction) {
        val device = _uiState.value.activeDevice
        viewModelScope.launch {
            val res = bridge.setGestureMapping(device, side, slot, action)
            if (!res.ok) {
                showToast(res.reason ?: "Gesture remap unavailable on this headset")
                return@launch
            }
            var updatedDevice: AudioDevice? = null
            _uiState.update { current ->
                val list = current.devices.map { d ->
                    if (d.id == device.id) {
                        val updatedGestures = if (side == "left") {
                            d.gestures.copy(left = d.gestures.left.withAction(slot, action))
                        } else {
                            d.gestures.copy(right = d.gestures.right.withAction(slot, action))
                        }
                        d.copy(gestures = updatedGestures).also { updatedDevice = it }
                    } else d
                }
                current.copy(devices = list)
            }
            updatedDevice?.let { persistActiveDevice(it) }
            val sideTitle = side.replaceFirstChar { it.uppercase() }
            showToast("Updated $sideTitle bud ${slot.label.lowercase()}")
        }
    }

    fun setSourceLang(code: String) {
        _uiState.update { it.copy(sourceLangCode = code) }
    }

    fun setTargetLang(code: String) {
        _uiState.update { it.copy(targetLangCode = code) }
    }

    fun swapLanguages() {
        _uiState.update {
            it.copy(
                sourceLangCode = it.targetLangCode,
                targetLangCode = it.sourceLangCode,
            )
        }
    }

    fun setTranslateMode(mode: TranslateMode) {
        _uiState.update { it.copy(translateMode = mode) }
    }

    fun setTranslateSpeed(speed: TranslateSpeed) {
        WaversPrefs.setTranslateSpeed(getApplication(), speed)
        _uiState.update { it.copy(translateSpeed = speed) }
    }

    fun toggleSpeechListening() {
        if (_uiState.value.isListening) {
            speechPipeline.stopListening()
            _uiState.update { it.copy(isListening = false, partialTranscript = "") }
            return
        }
        val sourceLang = DeviceCatalog.languageByCode(_uiState.value.sourceLangCode)
        _uiState.update {
            it.copy(
                isListening = true,
                partialTranscript = "",
                translateError = null,
            )
        }
        speechPipeline.startListening(
            bcp47Lang = sourceLang.bcp47,
            onPartial = { text ->
                _uiState.update { it.copy(partialTranscript = text) }
            },
            onFinal = { finalText ->
                _uiState.update { it.copy(isListening = false, partialTranscript = "") }
                translateText(finalText, speaker = "remote")
            },
            onError = { err ->
                _uiState.update {
                    it.copy(
                        isListening = false,
                        partialTranscript = "",
                        translateError = err,
                    )
                }
            },
        )
    }

    fun translateText(input: String, speaker: String = "you") {
        val cleaned = input.trim()
        if (cleaned.isEmpty()) return
        val state = _uiState.value
        val sourceLang = DeviceCatalog.languageByCode(state.sourceLangCode)
        val targetLang = DeviceCatalog.languageByCode(state.targetLangCode)

        viewModelScope.launch {
            _uiState.update { it.copy(isTranslating = true, translateError = null) }
            try {
                bridge.setOutputSource(state.outputSource)
                val result = bridge.translateUtterance(
                    sourceLang = sourceLang,
                    targetLang = targetLang,
                    mode = state.translateMode,
                    transcript = cleaned,
                    speed = state.translateSpeed,
                )
                val ts = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                val line = TranslateLine(
                    id = "tr-${System.currentTimeMillis()}",
                    timestamp = ts,
                    speaker = speaker,
                    sourceLang = result.detectedSourceLang,
                    sourceText = result.sourceText,
                    translatedLang = targetLang.label,
                    translatedText = result.translatedText,
                )
                _uiState.update { current ->
                    current.copy(
                        isTranslating = false,
                        transcript = listOf(line) + current.transcript,
                    )
                }
                repository.addTranscriptLine(line)
                speechPipeline.speak(result.translatedText, targetLang.bcp47)
                val routeName = if (state.outputSource == OutputSource.EARBUDS) {
                    state.activeDevice.name
                } else {
                    "Phone Speaker"
                }
                showToast("Spoken to $routeName · ${result.latencyMs}ms")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini translation failed", e)
                val friendly = geminiTranslate.friendlyErrorMessage(e)
                _uiState.update {
                    it.copy(
                        isTranslating = false,
                        translateError = friendly,
                    )
                }
            }
        }
    }

    fun speakLine(line: TranslateLine) {
        val target = DeviceCatalog.TRANSLATE_LANGUAGES.firstOrNull {
            it.label.equals(line.translatedLang, ignoreCase = true)
        } ?: DeviceCatalog.languageByCode(_uiState.value.targetLangCode)
        viewModelScope.launch {
            bridge.setOutputSource(_uiState.value.outputSource)
            speechPipeline.speak(line.translatedText, target.bcp47)
        }
    }

    fun clearTranscript() {
        viewModelScope.launch {
            repository.clearTranscript()
            _uiState.update { it.copy(transcript = emptyList()) }
            showToast("Transcript cleared")
        }
    }

    fun dismissTranslateError() {
        _uiState.update { it.copy(translateError = null) }
    }

    fun showToast(message: String) {
        toastJob?.cancel()
        _uiState.update { it.copy(toastMessage = message) }
        toastJob = viewModelScope.launch {
            delay(2600L)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        protocolRegistry.setOnA2dpReadyListener(null)
        protocolRegistry.unregisterAudioRouteCallback()
        audioEngine.release()
        speechPipeline.release()
    }
}
