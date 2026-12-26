package com.example.audio

import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.MainActivity
import com.example.data.FxSoundPresets
import com.example.data.WaversDatabase
import com.example.domain.FormFactor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Real Android Quick Settings Tile sitting next to Wi-Fi, Bluetooth, and Mobile Data.
 * Tapping this tile instantly shows the Wavers Obsidian Glass Bluetooth popup over any app
 * (or opens Wavers if overlay permission hasn't been granted yet).
 */
class WaversPopupTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            val registry = BluetoothProtocolRegistry(applicationContext)
            val connected = if (registry.hasConnectPermission()) {
                registry.discoverPairedAudioDevices().firstOrNull { it.isConnected }
            } else {
                null
            }
            label = "Wavers"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = connected?.name ?: "Open Popup"
            }
            state = if (connected != null) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val ctx = applicationContext
        val registry = BluetoothProtocolRegistry(ctx)
        val connected = if (registry.hasConnectPermission()) {
            registry.discoverPairedAudioDevices().firstOrNull { it.isConnected }
        } else {
            null
        }

        if (BluetoothPopupOverlayController.canDrawOverlays(ctx)) {
            CoroutineScope(Dispatchers.IO).launch {
                val presetName = try {
                    if (connected != null) {
                        val saved = WaversDatabase.getInstance(ctx).deviceProfileDao().getProfile(connected.id)
                        FxSoundPresets.byId(saved?.activePresetId ?: "factory-general").name
                    } else {
                        FxSoundPresets.ALL.first().name
                    }
                } catch (_: Exception) {
                    FxSoundPresets.ALL.first().name
                }
                BluetoothPopupOverlayController.showConnectedPopup(
                    context = ctx,
                    deviceName = connected?.name ?: "Phone Speaker",
                    batteryPercent = connected?.battery?.left,
                    presetName = presetName,
                    formFactor = connected?.formFactor ?: FormFactor.EARBUDS,
                    forceShow = true,
                )
            }
        } else {
            val launch = Intent(ctx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_OPEN_POPUP, true)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val pi = android.app.PendingIntent.getActivity(
                    ctx,
                    901,
                    launch,
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
                )
                startActivityAndCollapse(pi)
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(launch)
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_POPUP = "wavers_extra_open_popup"
    }
}
