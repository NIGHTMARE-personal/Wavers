package com.example.audio

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

sealed class BluetoothHardwareEvent {
    data class Connected(val address: String?, val name: String, val batteryPercent: Int?) : BluetoothHardwareEvent()
    data class Disconnected(val address: String?) : BluetoothHardwareEvent()
    data class BatteryUpdated(val address: String?, val batteryPercent: Int) : BluetoothHardwareEvent()
}

/**
 * Process-wide event bus linking system BroadcastReceiver callbacks directly to
 * WaversViewModel so the app reacts instantly to real Bluetooth connect/disconnect/battery events.
 */
object BluetoothEventBus {
    private val _events = MutableSharedFlow<BluetoothHardwareEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<BluetoothHardwareEvent> = _events.asSharedFlow()

    fun emit(event: BluetoothHardwareEvent) {
        _events.tryEmit(event)
    }
}

sealed class WaversControlEvent {
    data object CyclePreset : WaversControlEvent()
}

object WaversControlEventBus {
    private val _events = MutableSharedFlow<WaversControlEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<WaversControlEvent> = _events.asSharedFlow()

    fun emit(event: WaversControlEvent) {
        _events.tryEmit(event)
    }
}
