package com.example.audio

import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.FxSoundPresets
import com.example.data.WaversDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private const val ACTION_BATTERY_LEVEL_CHANGED = "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
private const val EXTRA_BATTERY_LEVEL = "android.bluetooth.device.extra.BATTERY_LEVEL"

/**
 * System-level BroadcastReceiver that detects real Bluetooth headset/earbud connections,
 * disconnections, and battery updates — both inside AND outside the app.
 */
class BluetoothConnectionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val btDevice = extractDevice(intent) ?: return
        val registry = BluetoothProtocolRegistry(context)

        when (action) {
            BluetoothDevice.ACTION_ACL_CONNECTED -> {
                if (!registry.hasConnectPermission() || !registry.isAudioDevice(btDevice)) return
                // Ignore transient ACL/case-lid wakeups unless the audio route is actually connected.
                if (registry.isDeviceAudioConnected(btDevice)) {
                    handleConnected(context, registry, btDevice)
                }
            }

            BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED,
            BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED -> {
                val state = intent.getIntExtra(BluetoothProfile.EXTRA_STATE, BluetoothProfile.STATE_DISCONNECTED)
                if (state == BluetoothProfile.STATE_CONNECTED) {
                    if (!registry.hasConnectPermission() || !registry.isAudioDevice(btDevice)) return
                    handleConnected(context, registry, btDevice)
                } else if (state == BluetoothProfile.STATE_DISCONNECTED) {
                    val addr = safeAddress(btDevice)
                    BluetoothEventBus.emit(BluetoothHardwareEvent.Disconnected(addr))
                    BluetoothPopupOverlayController.dismiss(context)
                }
            }

            BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                val addr = safeAddress(btDevice)
                BluetoothEventBus.emit(BluetoothHardwareEvent.Disconnected(addr))
                BluetoothPopupOverlayController.dismiss(context)
            }

            ACTION_BATTERY_LEVEL_CHANGED -> {
                val level = intent.getIntExtra(EXTRA_BATTERY_LEVEL, -1)
                if (level in 0..100) {
                    BluetoothEventBus.emit(
                        BluetoothHardwareEvent.BatteryUpdated(safeAddress(btDevice), level),
                    )
                }
            }
        }
    }

    private fun handleConnected(
        context: Context,
        registry: BluetoothProtocolRegistry,
        btDevice: BluetoothDevice,
    ) {
        val (name, battery, formFactor) = registry.readDeviceSnapshot(btDevice)
        val addr = safeAddress(btDevice)
        BluetoothEventBus.emit(BluetoothHardwareEvent.Connected(addr, name, battery))

        // Look up the device's saved preset name from Room off the main thread
        val pendingResult = goAsync()
        val deviceId = if (addr != null) "bt-${addr.replace(":", "").lowercase()}" else ""
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val presetName = try {
                    if (deviceId.isNotEmpty()) {
                        val saved = WaversDatabase.getInstance(context).deviceProfileDao().getProfile(deviceId)
                        FxSoundPresets.byId(saved?.activePresetId ?: "factory-general").name
                    } else {
                        FxSoundPresets.ALL.first().name
                    }
                } catch (_: Exception) {
                    FxSoundPresets.ALL.first().name
                }

                // Show floating overlay outside the app if not currently in foreground
                if (!WaversAppState.isForeground) {
                    BluetoothPopupOverlayController.showConnectedPopup(
                        context = context,
                        deviceName = name,
                        batteryPercent = battery,
                        presetName = presetName,
                        formFactor = formFactor,
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun extractDevice(intent: Intent): BluetoothDevice? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }

    private fun safeAddress(device: BluetoothDevice): String? = try {
        device.address
    } catch (_: SecurityException) {
        null
    }
}

/**
 * Tracks whether Wavers is currently visible in the foreground so real Bluetooth connections
 * trigger the in-app Compose popup when open, and the system overlay card when outside the app.
 */
object WaversAppState {
    @Volatile
    var isForeground: Boolean = false
}
