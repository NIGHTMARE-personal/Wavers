package com.example.audio

import com.example.domain.AncMode
import com.example.domain.AudioDevice
import com.example.domain.AudioHardwareBridge
import com.example.domain.BridgeResult
import com.example.domain.DspMasterControls
import com.example.domain.EqBand
import com.example.domain.FxMacroSet
import com.example.domain.GestureAction
import com.example.domain.GestureSlot
import com.example.domain.OutputSource
import com.example.domain.TranslateLanguage
import com.example.domain.TranslateMode
import com.example.domain.TranslateSpeed
import com.example.domain.TranslationResult

/**
 * Primary integration boundary uniting Android audio DSP, Bluetooth protocol adapters,
 * output routing, and Firebase AI Logic Gemini Live Translate.
 */
class AndroidAudioBridge(
    val engine: AndroidAudioEngine,
    val protocolRegistry: BluetoothProtocolRegistry,
    val geminiTranslate: GeminiTranslateService,
) : AudioHardwareBridge {

    override suspend fun applyEqProfile(
        deviceId: String,
        bands: List<EqBand>,
        macros: FxMacroSet,
        master: DspMasterControls,
    ) {
        engine.updateEq(bands, macros, master)
    }

    override suspend fun applyBalance(deviceId: String, balancePercent: Int) {
        engine.updateBalance(balancePercent)
    }

    override suspend fun setOutputSource(source: OutputSource): BridgeResult =
        engine.setOutputSource(source)

    override suspend fun setAncMode(
        device: AudioDevice,
        mode: AncMode,
        depth: Int,
    ): BridgeResult {
        val adapter = protocolRegistry.findAdapter(device)
            ?: return BridgeResult(
                ok = false,
                reason = "This Bluetooth headset does not expose vendor ANC registers.",
            )
        return adapter.setAncMode(device, mode, depth)
    }

    override suspend fun setGestureMapping(
        device: AudioDevice,
        side: String,
        slot: GestureSlot,
        action: GestureAction,
    ): BridgeResult {
        val adapter = protocolRegistry.findAdapter(device)
            ?: return BridgeResult(
                ok = false,
                reason = "Hardware touch-remap requires vendor BLE GATT support.",
            )
        return adapter.setGestureMapping(device, side, slot, action)
    }

    override suspend fun translateUtterance(
        sourceLang: TranslateLanguage,
        targetLang: TranslateLanguage,
        mode: TranslateMode,
        transcript: String,
        speed: TranslateSpeed,
    ): TranslationResult = geminiTranslate.translate(sourceLang, targetLang, mode, transcript, speed)
}
