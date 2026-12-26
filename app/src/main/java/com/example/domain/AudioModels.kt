package com.example.domain

enum class ThemeMode { PAPER, OBSIDIAN }

enum class AppTab(val route: String, val label: String) {
    STUDIO("studio", "Studio"),
    TUNER("tuner", "Tuner"),
    CONTROL("control", "Control"),
    BALANCE("balance", "Balance"),
    TRANSLATE("translate", "Translate"),
}

enum class SupportTier {
    UNIVERSAL,
    BLE_GENERIC,
    VENDOR_GATT,
    UNSUPPORTED,
}

enum class AncMode(val label: String, val desc: String) {
    OFF("Off", "Passive seal only"),
    ANC("ANC", "Active cancellation"),
    ADAPTIVE("Adaptive", "Auto wind & speech"),
    TRANSPARENCY("Ambient", "Pass-through mics"),
}

enum class GestureSlot(val label: String) {
    DOUBLE_TAP("Double Tap"),
    TRIPLE_TAP("Triple Tap"),
    PRESS_HOLD("Press & Hold"),
}

enum class GestureAction(val label: String) {
    PLAY_PAUSE("Play / Pause"),
    NEXT_TRACK("Next Track"),
    PREV_TRACK("Previous Track"),
    CYCLE_ANC("Cycle ANC Mode"),
    LIVE_TRANSLATE("Toggle Live Translate"),
    VOICE_ASSISTANT("Voice Assistant"),
    VOLUME_UP("Volume Up"),
    VOLUME_DOWN("Volume Down"),
    NONE("Disabled"),
}

enum class OutputSource(val label: String) {
    EARBUDS("Earbuds"),
    PHONE_SPEAKER("Phone Speaker"),
}

enum class FormFactor {
    EARBUDS,
    HEADSET,
    OVER_EAR,
}

enum class BatteryMode {
    PER_BUD,
    COMBINED,
    UNAVAILABLE,
}

enum class PresetSource {
    FACTORY,
    AUTOSAVE,
    USER_PACK,
    CUSTOM,
}

enum class CalibrationSource(val label: String) {
    PINK_NOISE("Pink Noise"),
    TONE_1K("1 kHz Tone"),
    VOCAL_SWEEP("Vocal Sweep"),
}

enum class CalibrationStage {
    IDLE,
    MIC_CHECK,
    LEFT_SWEEP,
    RIGHT_SWEEP,
    APPLIED,
    ERROR,
}

enum class TranslateMode(val label: String) {
    EARBUD_LISTEN("Earbud Listen"),
    CONVERSATION("Conversation"),
    AMBIENT("Ambient"),
}

enum class TranslateSpeed {
    FAST,
    QUALITY,
}

enum class MacroKey(val label: String, val rawIndex: Int) {
    CLARITY("Clarity", 0),
    AMBIENCE("Ambience", 1),
    SURROUND("Surround", 3),
    DYNAMIC_BOOST("Dynamic Boost", 4),
    BASS_BOOST("Bass Boost", 5),
}

data class EqBand(
    val frequency: Float,
    val gain: Float,
    val q: Float = 1.0f,
)

data class DspMasterControls(
    val masterGainDb: Float = 0.0f,       // -12..+12 dB
    val volumeLevelingDb: Float = 0.0f,   // 0..10 dB compression/leveling amount
    val filterQ: Float = 1.0f,            // 0.5..4.0 global Q multiplier
)

data class FxMacroEnabled(
    val clarity: Boolean = true,
    val ambience: Boolean = true,
    val surround: Boolean = true,
    val dynamicBoost: Boolean = true,
    val bassBoost: Boolean = true,
) {
    fun isEnabled(key: MacroKey): Boolean = when (key) {
        MacroKey.CLARITY -> clarity
        MacroKey.AMBIENCE -> ambience
        MacroKey.SURROUND -> surround
        MacroKey.DYNAMIC_BOOST -> dynamicBoost
        MacroKey.BASS_BOOST -> bassBoost
    }

    fun toggle(key: MacroKey): FxMacroEnabled = when (key) {
        MacroKey.CLARITY -> copy(clarity = !clarity)
        MacroKey.AMBIENCE -> copy(ambience = !ambience)
        MacroKey.SURROUND -> copy(surround = !surround)
        MacroKey.DYNAMIC_BOOST -> copy(dynamicBoost = !dynamicBoost)
        MacroKey.BASS_BOOST -> copy(bassBoost = !bassBoost)
    }
}

data class FxMacroSet(
    val clarity: Float,
    val ambience: Float,
    val surround: Float,
    val dynamicBoost: Float,
    val bassBoost: Float,
    val enabled: FxMacroEnabled,
    val rawMains: List<Int>,
) {
    fun valueOf(key: MacroKey): Float = when (key) {
        MacroKey.CLARITY -> clarity
        MacroKey.AMBIENCE -> ambience
        MacroKey.SURROUND -> surround
        MacroKey.DYNAMIC_BOOST -> dynamicBoost
        MacroKey.BASS_BOOST -> bassBoost
    }

    fun withValue(key: MacroKey, value: Float): FxMacroSet {
        val clamped = value.coerceIn(0f, 10f)
        val raw = (clamped * 12.7f).toInt().coerceIn(0, 127)
        val updatedMains = rawMains.toMutableList()
        while (updatedMains.size < 6) updatedMains.add(0)
        updatedMains[key.rawIndex] = raw
        return when (key) {
            MacroKey.CLARITY -> copy(clarity = clamped, rawMains = updatedMains)
            MacroKey.AMBIENCE -> copy(ambience = clamped, rawMains = updatedMains)
            MacroKey.SURROUND -> copy(surround = clamped, rawMains = updatedMains)
            MacroKey.DYNAMIC_BOOST -> copy(dynamicBoost = clamped, rawMains = updatedMains)
            MacroKey.BASS_BOOST -> copy(bassBoost = clamped, rawMains = updatedMains)
        }
    }
}

data class FxPreset(
    val id: String,
    val name: String,
    val source: PresetSource,
    val sourceFile: String,
    val description: String,
    val duplicateGroup: String? = null,
    val macros: FxMacroSet,
    val bands: List<EqBand>,
    val master: DspMasterControls? = null,
)

data class BatteryTelemetry(
    val left: Int?,
    val right: Int?,
    val casePercent: Int?,
    val chargingLeft: Boolean = false,
    val chargingRight: Boolean = false,
    val chargingCase: Boolean = false,
    val mode: BatteryMode = BatteryMode.PER_BUD,
)

data class DeviceCapabilities(
    val eqDsp: SupportTier = SupportTier.UNIVERSAL,
    val balanceDsp: SupportTier = SupportTier.UNIVERSAL,
    val liveTranslate: SupportTier = SupportTier.UNIVERSAL,
    val battery: SupportTier,
    val ancControl: SupportTier,
    val gestureRemap: SupportTier,
    val protocolNote: String,
)

data class GestureSideMap(
    val doubleTap: GestureAction = GestureAction.PLAY_PAUSE,
    val tripleTap: GestureAction = GestureAction.NONE,
    val pressHold: GestureAction = GestureAction.VOICE_ASSISTANT,
) {
    fun actionFor(slot: GestureSlot): GestureAction = when (slot) {
        GestureSlot.DOUBLE_TAP -> doubleTap
        GestureSlot.TRIPLE_TAP -> tripleTap
        GestureSlot.PRESS_HOLD -> pressHold
    }

    fun withAction(slot: GestureSlot, action: GestureAction): GestureSideMap = when (slot) {
        GestureSlot.DOUBLE_TAP -> copy(doubleTap = action)
        GestureSlot.TRIPLE_TAP -> copy(tripleTap = action)
        GestureSlot.PRESS_HOLD -> copy(pressHold = action)
    }
}

data class GestureMap(
    val left: GestureSideMap,
    val right: GestureSideMap,
)

data class AudioDevice(
    val id: String,
    val name: String,
    val vendorLabel: String,
    val formFactor: FormFactor,
    val codec: String,
    val sampleRateHz: Int?,
    val latencyMs: Int?,
    val defaultPresetId: String,
    val battery: BatteryTelemetry,
    val capabilities: DeviceCapabilities,
    val ancSupportedModes: List<AncMode>,
    val ancMode: AncMode,
    val ancDepth: Int,
    val gestures: GestureMap,
    val savedBalance: Int,
    val lastMeasuredLeftDb: Float?,
    val lastMeasuredRightDb: Float?,
    val calibrationNote: String,
    val isConnected: Boolean = false,
    val isRealBluetooth: Boolean = false,
    val bluetoothAddress: String? = null,
)

data class CalibrationStepState(
    val stage: CalibrationStage = CalibrationStage.IDLE,
    val usingRealMic: Boolean = false,
    val ambientDb: Float? = null,
    val leftDb: Float? = null,
    val rightDb: Float? = null,
    val deltaDb: Float? = null,
    val recommendedBalance: Int = 0,
    val liveLevelDb: Float = 46f,
    val errorMessage: String? = null,
)

data class TranslateLanguage(
    val code: String,
    val label: String,
    val bcp47: String,
)

data class TranslateLine(
    val id: String,
    val timestamp: String,
    val speaker: String, // "remote" or "you"
    val sourceLang: String,
    val sourceText: String,
    val translatedLang: String,
    val translatedText: String,
)

data class BridgeResult(
    val ok: Boolean,
    val reason: String? = null,
)

data class TranslationResult(
    val sourceText: String,
    val detectedSourceLang: String,
    val translatedText: String,
    val latencyMs: Long,
)

/**
 * Extensible vendor BLE GATT / RFCOMM adapter registry contract.
 * Generic A2DP devices return BridgeResult(ok = false, reason = ...) so the UI
 * stays strictly truthful and locked instead of pretending writes succeeded.
 */
interface ProtocolAdapter {
    val id: String
    val displayName: String
    val serviceUuidPrefix: String?
    fun matches(device: AudioDevice): Boolean
    suspend fun setAncMode(device: AudioDevice, mode: AncMode, depth: Int): BridgeResult
    suspend fun setGestureMapping(
        device: AudioDevice,
        side: String,
        slot: GestureSlot,
        action: GestureAction,
    ): BridgeResult
}

interface AudioHardwareBridge {
    suspend fun applyEqProfile(
        deviceId: String,
        bands: List<EqBand>,
        macros: FxMacroSet,
        master: DspMasterControls,
    )
    suspend fun applyBalance(deviceId: String, balancePercent: Int)
    suspend fun setOutputSource(source: OutputSource): BridgeResult
    suspend fun setAncMode(device: AudioDevice, mode: AncMode, depth: Int): BridgeResult
    suspend fun setGestureMapping(
        device: AudioDevice,
        side: String,
        slot: GestureSlot,
        action: GestureAction,
    ): BridgeResult
    suspend fun translateUtterance(
        sourceLang: TranslateLanguage,
        targetLang: TranslateLanguage,
        mode: TranslateMode,
        transcript: String,
        speed: TranslateSpeed = TranslateSpeed.FAST,
    ): TranslationResult
}
