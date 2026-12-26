package com.example.data

import com.example.domain.AncMode
import com.example.domain.AudioDevice
import com.example.domain.BatteryMode
import com.example.domain.BatteryTelemetry
import com.example.domain.DeviceCapabilities
import com.example.domain.FormFactor
import com.example.domain.GestureMap
import com.example.domain.GestureSideMap
import com.example.domain.SupportTier
import com.example.domain.TranslateLanguage

/**
 * Static reference catalog containing only real supported translation languages and the
 * honest local fallback descriptor used when no Bluetooth headset is currently connected.
 * Zero fake earbuds, fabricated battery percentages, or seed transcripts live here.
 */
object DeviceCatalog {
    fun phoneAudioDevice(sampleRateHz: Int?, bufferLatencyMs: Int?): AudioDevice = AudioDevice(
        id = "system-phone-audio",
        name = "Phone Speaker",
        vendorLabel = "Built-in Android Audio Output",
        formFactor = FormFactor.HEADSET,
        codec = "PCM",
        sampleRateHz = sampleRateHz,
        latencyMs = bufferLatencyMs,
        defaultPresetId = "factory-general",
        isConnected = false,
        isRealBluetooth = false,
        battery = BatteryTelemetry(
            left = null,
            right = null,
            casePercent = null,
            mode = BatteryMode.UNAVAILABLE,
        ),
        capabilities = DeviceCapabilities(
            battery = SupportTier.UNSUPPORTED,
            ancControl = SupportTier.UNSUPPORTED,
            gestureRemap = SupportTier.UNSUPPORTED,
            protocolNote = "No Bluetooth earbuds connected. Pair or connect any headset in Android Bluetooth settings to tune it directly; universal EQ, balance, and Live Translate remain ready.",
        ),
        ancSupportedModes = listOf(AncMode.OFF),
        ancMode = AncMode.OFF,
        ancDepth = 0,
        gestures = GestureMap(left = GestureSideMap(), right = GestureSideMap()),
        savedBalance = 0,
        lastMeasuredLeftDb = null,
        lastMeasuredRightDb = null,
        calibrationNote = "No calibration sweep logged yet — connect earbuds and run phone mic calibration.",
    )

    val TRANSLATE_LANGUAGES: List<TranslateLanguage> = listOf(
        TranslateLanguage("en", "English", "en-US"),
        TranslateLanguage("hi", "Hindi", "hi-IN"),
        TranslateLanguage("ja", "Japanese", "ja-JP"),
        TranslateLanguage("es", "Spanish", "es-ES"),
        TranslateLanguage("fr", "French", "fr-FR"),
        TranslateLanguage("de", "German", "de-DE"),
        TranslateLanguage("ko", "Korean", "ko-KR"),
    )

    fun languageByCode(code: String): TranslateLanguage =
        TRANSLATE_LANGUAGES.firstOrNull { it.code == code } ?: TRANSLATE_LANGUAGES.first()
}
