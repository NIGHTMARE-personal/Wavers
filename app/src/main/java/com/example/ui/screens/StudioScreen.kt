package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.BluetoothSearching
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Hearing
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.SettingsBluetooth
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import kotlin.math.roundToInt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.MediaPlaybackState
import com.example.domain.AppTab
import com.example.domain.AudioDevice
import com.example.domain.BatteryMode
import com.example.domain.EqBand
import com.example.domain.FxPreset
import com.example.domain.SupportTier
import com.example.ui.components.BatteryRing
import com.example.ui.components.CapabilityBadge
import com.example.ui.components.EarbudArt
import com.example.ui.components.EqCurveChart
import com.example.ui.components.MediaPlayerPill
import com.example.ui.components.MicroLabel
import com.example.ui.components.PaperCard
import com.example.ui.components.PaperInset
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.EditorialFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PillFontFamily
import com.example.ui.theme.SansFontFamily
import com.example.ui.theme.WaversTheme
import com.example.ui.theme.pressScale

@Composable
fun StudioScreen(
    device: AudioDevice,
    devices: List<AudioDevice>,
    activePreset: FxPreset,
    bands: List<EqBand>,
    playback: MediaPlaybackState,
    hasBluetoothPermission: Boolean,
    isBluetoothEnabled: Boolean,
    autoPopupOutsideApp: Boolean,
    pinnedNotificationEnabled: Boolean,
    mediaNotificationEnabled: Boolean,
    canDrawOverlays: Boolean,
    detectedOutputs: List<String>,
    currentVolumePercent: Int,
    autoRestoreVolume: Boolean,
    hearingAlertsEnabled: Boolean,
    safeDurationLimitMin: Int,
    listeningMinutes: Int,
    hearingWarningMessage: String?,
    onSelectDevice: (String) -> Unit,
    onScanBluetooth: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onToggleAutoPopup: (Boolean) -> Unit,
    onTogglePinnedNotification: (Boolean) -> Unit,
    onToggleMediaNotification: (Boolean) -> Unit,
    onSetVolume: (Int) -> Unit,
    onToggleAutoRestoreVolume: (Boolean) -> Unit,
    onToggleHearingAlerts: (Boolean) -> Unit,
    onSetSafeDurationLimit: (Int) -> Unit,
    onDismissHearingWarning: () -> Unit,
    onAddQuickSettingsTile: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onPlayPause: () -> Unit,
    onPreviousTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onRequestTrackSync: () -> Unit,
    onTriggerPopup: () -> Unit,
    onNavigate: (AppTab) -> Unit,
    isVisible: Boolean = true,
) {
    val colors = WaversTheme.colors
    val isBtLive = device.isRealBluetooth && device.isConnected
    val balanceLabel = when {
        device.savedBalance == 0 -> stringResource(R.string.studio_balance_centered)
        device.savedBalance > 0 -> stringResource(R.string.studio_balance_right_fmt, device.savedBalance)
        else -> stringResource(R.string.studio_balance_left_fmt, device.savedBalance)
    }

    val specLine = remember(device.codec, device.sampleRateHz, device.latencyMs) {
        buildString {
            append(device.codec)
            device.sampleRateHz?.let { append(" · ${String.format("%.1f", it / 1000f)} kHz") }
            device.latencyMs?.let { append(" · ~${it}ms buf") }
        }
    }

    val capRows = remember(device.battery.mode, device.capabilities) {
        listOf(
            CapRow("10-Band EQ, Q & Macros", "Real app audio DSP engine", device.capabilities.eqDsp),
            CapRow("L/R Auto Balancer", "Phone mic SPL + stereo gain", device.capabilities.balanceDsp),
            CapRow("Live Translate", "Gemini + mic to active route", device.capabilities.liveTranslate),
            CapRow(
                "Battery Telemetry",
                when (device.battery.mode) {
                    BatteryMode.PER_BUD -> "Left, right & case rings"
                    BatteryMode.COMBINED -> "OS-reported Bluetooth level"
                    BatteryMode.UNAVAILABLE -> "Not exposed by output device"
                },
                device.capabilities.battery,
            ),
            CapRow(
                "Noise Cancellation",
                if (device.capabilities.ancControl == SupportTier.VENDOR_GATT) {
                    "Vendor BLE GATT unlocked"
                } else {
                    "Requires vendor BLE GATT"
                },
                device.capabilities.ancControl,
            ),
            CapRow(
                "Touch & Hold Remap",
                if (device.capabilities.gestureRemap == SupportTier.VENDOR_GATT) {
                    "Independent L/R registers"
                } else {
                    "Requires vendor BLE GATT"
                },
                device.capabilities.gestureRemap,
            ),
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Real Paired & Active Devices Strip
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MicroLabel(text = stringResource(R.string.studio_audio_devices))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.surface)
                            .border(1.dp, colors.ring, CircleShape)
                            .clickable(onClick = onOpenBluetoothSettings)
                            .testTag("open_bt_settings_button")
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SettingsBluetooth,
                            contentDescription = stringResource(R.string.studio_pair),
                            tint = colors.inkMuted,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = stringResource(R.string.studio_pair),
                            fontFamily = MonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkMuted,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.surface)
                            .border(1.dp, colors.ring, CircleShape)
                            .clickable(onClick = onScanBluetooth)
                            .testTag("scan_bluetooth_button")
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BluetoothSearching,
                            contentDescription = stringResource(R.string.cd_scan_bluetooth),
                            tint = colors.gilt,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = stringResource(R.string.studio_scan_fmt, devices.count { it.isRealBluetooth }),
                            fontFamily = MonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkMuted,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                devices.forEach { d ->
                    val active = d.id == device.id
                    Row(
                        modifier = Modifier
                            .height(42.dp)
                            .clip(CircleShape)
                            .background(if (active) colors.ink else colors.surfaceElevated)
                            .border(
                                width = 1.dp,
                                color = if (active) colors.ink else colors.ring,
                                shape = CircleShape,
                            )
                            .clickable { onSelectDevice(d.id) }
                            .testTag("device_chip_${d.id}")
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = if (d.isRealBluetooth) Icons.Outlined.Bluetooth else Icons.Outlined.Smartphone,
                            contentDescription = null,
                            tint = when {
                                active && d.isConnected -> colors.glassSage
                                active -> colors.inkInverse
                                d.isConnected -> colors.sage
                                else -> colors.inkMuted
                            },
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = d.name,
                            fontFamily = PillFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                            color = if (active) colors.inkInverse else colors.inkMuted,
                            maxLines = 1,
                        )
                    }
                }
            }

            if (!hasBluetoothPermission || !isBluetoothEnabled) {
                PaperInset(contentPadding = 10.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(
                                if (!hasBluetoothPermission) R.string.studio_bt_perm_prompt else R.string.studio_bt_off_prompt,
                            ),
                            fontFamily = SansFontFamily,
                            fontSize = 11.5.sp,
                            color = colors.inkMuted,
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.ink)
                                .clickable(
                                    onClick = if (!hasBluetoothPermission) onScanBluetooth else onOpenBluetoothSettings,
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = stringResource(if (!hasBluetoothPermission) R.string.action_allow else R.string.action_enable),
                                fontFamily = PillFontFamily,
                                fontSize = 10.5.sp,
                                color = colors.inkInverse,
                            )
                        }
                    }
                }
            }
        }

        // Hero Real Connected Device Card
        PaperCard(contentPadding = 20.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isBtLive) colors.sage else colors.ringStrong),
                        )
                        MicroLabel(text = specLine)
                    }
                    Text(
                        text = device.name,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 31.sp,
                        lineHeight = 34.sp,
                        color = colors.ink,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    Text(
                        text = when {
                            isBtLive -> device.vendorLabel
                            device.isRealBluetooth -> stringResource(R.string.studio_state_disconnected)
                            else -> stringResource(R.string.studio_state_phone_output)
                        },
                        fontFamily = EditorialFontFamily,
                        fontStyle = FontStyle.Italic,
                        fontSize = 13.sp,
                        color = colors.inkMuted,
                        modifier = Modifier.padding(top = 3.dp),
                    )
                }

                val popupInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .pressScale(popupInteraction, pressedScale = 0.90f)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.giltSoft)
                        .border(1.dp, colors.gilt.copy(alpha = 0.28f), CircleShape)
                        .clickable(
                            interactionSource = popupInteraction,
                            indication = null,
                            onClick = onTriggerPopup,
                        )
                        .testTag("studio_popup_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Headphones,
                        contentDescription = stringResource(R.string.cd_open_pairing_popup),
                        tint = colors.gilt,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                EarbudArt(formFactor = device.formFactor, onGlass = false, animated = isBtLive && isVisible)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (device.battery.mode == BatteryMode.PER_BUD) {
                    BatteryRing(stringResource(R.string.popup_battery_left), device.battery.left, device.battery.chargingLeft, size = 62.dp, delayMs = 0)
                    BatteryRing(stringResource(R.string.popup_battery_right), device.battery.right, device.battery.chargingRight, size = 62.dp, delayMs = 80)
                    BatteryRing(stringResource(R.string.popup_battery_case), device.battery.casePercent, device.battery.chargingCase, size = 62.dp, delayMs = 160)
                } else {
                    BatteryRing(
                        label = stringResource(
                            if (device.battery.mode == BatteryMode.COMBINED) R.string.popup_battery_headset else R.string.studio_battery_na,
                        ),
                        percent = device.battery.left,
                        charging = device.battery.chargingLeft,
                        size = 66.dp,
                        delayMs = 0,
                    )
                }
            }
        }

        // Universal Media Player Controller (works across all apps & websites)
        MediaPlayerPill(
            playback = playback,
            onPlayPause = onPlayPause,
            onPrevious = onPreviousTrack,
            onNext = onNextTrack,
            onRequestTrackSync = onRequestTrackSync,
            onGlass = false,
        )

        // Volume Memory & Hearing Protection Card (real STREAM_MUSIC + session timer)
        PaperCard(contentPadding = 16.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VolumeUp,
                        contentDescription = null,
                        tint = colors.gilt,
                        modifier = Modifier.size(15.dp),
                    )
                    MicroLabel(text = stringResource(R.string.studio_volume_safe_listening))
                }
                Text(
                    text = "$currentVolumePercent% · ${listeningMinutes}m",
                    fontFamily = MonoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (currentVolumePercent >= 85 && hearingAlertsEnabled) colors.accent else colors.inkMuted,
                )
            }

            if (hearingWarningMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                PaperInset(contentPadding = 10.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Hearing,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = hearingWarningMessage,
                                fontFamily = SansFontFamily,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                color = colors.ink,
                            )
                        }
                        Text(
                            text = "OK",
                            fontFamily = PillFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            color = colors.accent,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onDismissHearingWarning)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Slider(
                value = currentVolumePercent.toFloat(),
                onValueChange = { onSetVolume(it.roundToInt()) },
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(
                    thumbColor = if (currentVolumePercent >= 85 && hearingAlertsEnabled) colors.accent else colors.ink,
                    activeTrackColor = if (currentVolumePercent >= 85 && hearingAlertsEnabled) colors.accent else colors.gilt,
                    inactiveTrackColor = colors.surfaceSunken,
                ),
                modifier = Modifier.testTag("studio_volume_slider"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = stringResource(R.string.studio_auto_restore_volume),
                        fontFamily = PillFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = colors.ink,
                    )
                    Text(
                        text = stringResource(R.string.studio_auto_restore_desc),
                        fontFamily = SansFontFamily,
                        fontSize = 11.sp,
                        color = colors.inkMuted,
                    )
                }
                Switch(
                    checked = autoRestoreVolume,
                    onCheckedChange = onToggleAutoRestoreVolume,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.inkInverse,
                        checkedTrackColor = colors.gilt,
                        uncheckedThumbColor = colors.inkMuted,
                        uncheckedTrackColor = colors.surfaceSunken,
                    ),
                    modifier = Modifier.testTag("auto_restore_volume_switch"),
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = colors.ring, thickness = 1.dp)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = stringResource(R.string.studio_hearing_alerts),
                        fontFamily = PillFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = colors.ink,
                    )
                    Text(
                        text = stringResource(R.string.studio_hearing_alerts_desc),
                        fontFamily = SansFontFamily,
                        fontSize = 11.sp,
                        color = colors.inkMuted,
                    )
                }
                Switch(
                    checked = hearingAlertsEnabled,
                    onCheckedChange = onToggleHearingAlerts,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.inkInverse,
                        checkedTrackColor = colors.gilt,
                        uncheckedThumbColor = colors.inkMuted,
                        uncheckedTrackColor = colors.surfaceSunken,
                    ),
                    modifier = Modifier.testTag("hearing_alerts_switch"),
                )
            }

            if (hearingAlertsEnabled) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.studio_break_limit),
                        fontFamily = MonoFontFamily,
                        fontSize = 10.5.sp,
                        color = colors.inkSubtle,
                    )
                    listOf(30, 60, 90).forEach { mins ->
                        val selected = safeDurationLimitMin == mins
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) colors.ink else colors.surface)
                                .border(1.dp, if (selected) colors.ink else colors.ringStrong, CircleShape)
                                .clickable { onSetSafeDurationLimit(mins) }
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = "${mins}m",
                                fontFamily = MonoFontFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) colors.inkInverse else colors.inkMuted,
                            )
                        }
                    }
                }
            }
        }

        // System-Wide Outside-App Auto Popup, Pinned Notification & Quick Settings Tile Card
        PaperCard(contentPadding = 16.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Layers,
                            contentDescription = null,
                            tint = colors.gilt,
                            modifier = Modifier.size(14.dp),
                        )
                        MicroLabel(text = stringResource(R.string.studio_auto_popup_title))
                    }
                    Text(
                        text = stringResource(
                            if (canDrawOverlays) R.string.studio_auto_popup_on_desc else R.string.studio_auto_popup_off_desc,
                        ),
                        fontFamily = SansFontFamily,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        color = colors.inkMuted,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                Switch(
                    checked = autoPopupOutsideApp,
                    onCheckedChange = onToggleAutoPopup,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.inkInverse,
                        checkedTrackColor = colors.gilt,
                        uncheckedThumbColor = colors.inkMuted,
                        uncheckedTrackColor = colors.surfaceSunken,
                    ),
                    modifier = Modifier.testTag("auto_popup_switch"),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = colors.ring, thickness = 1.dp)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = stringResource(R.string.studio_always_on_shortcut),
                        fontFamily = PillFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = colors.ink,
                    )
                    Text(
                        text = stringResource(R.string.studio_always_on_shortcut_desc),
                        fontFamily = SansFontFamily,
                        fontSize = 11.sp,
                        color = colors.inkMuted,
                    )
                }
                Switch(
                    checked = pinnedNotificationEnabled,
                    onCheckedChange = onTogglePinnedNotification,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.inkInverse,
                        checkedTrackColor = colors.gilt,
                        uncheckedThumbColor = colors.inkMuted,
                        uncheckedTrackColor = colors.surfaceSunken,
                    ),
                    modifier = Modifier.testTag("pinned_notification_switch"),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = colors.ring, thickness = 1.dp)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = stringResource(R.string.studio_notif_controller),
                        fontFamily = PillFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = colors.ink,
                    )
                    Text(
                        text = stringResource(R.string.studio_notif_controller_desc),
                        fontFamily = SansFontFamily,
                        fontSize = 11.sp,
                        color = colors.inkMuted,
                    )
                }
                Switch(
                    checked = mediaNotificationEnabled,
                    onCheckedChange = onToggleMediaNotification,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.inkInverse,
                        checkedTrackColor = colors.gilt,
                        uncheckedThumbColor = colors.inkMuted,
                        uncheckedTrackColor = colors.surfaceSunken,
                    ),
                    modifier = Modifier.testTag("media_notification_switch"),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(CircleShape)
                        .background(colors.surface)
                        .border(1.dp, colors.ringStrong, CircleShape)
                        .clickable(onClick = onAddQuickSettingsTile)
                        .testTag("add_qs_tile_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.studio_add_qs_tile),
                        fontFamily = PillFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        color = colors.ink,
                        maxLines = 1,
                    )
                }
                if (!canDrawOverlays && autoPopupOutsideApp) {
                    Box(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(CircleShape)
                            .background(colors.ink)
                            .clickable(onClick = onRequestOverlayPermission)
                            .testTag("grant_overlay_button")
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.studio_grant_overlay),
                            fontFamily = PillFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            color = colors.inkInverse,
                        )
                    }
                }
            }
        }

        // Active Profile Sparkline Card
        PaperCard(
            contentPadding = 16.dp,
            modifier = Modifier
                .clickable { onNavigate(AppTab.TUNER) }
                .testTag("studio_active_preset_card"),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    MicroLabel(text = stringResource(R.string.studio_active_profile))
                    Text(
                        text = activePreset.name,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 23.sp,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    Text(
                        text = balanceLabel,
                        fontFamily = MonoFontFamily,
                        fontSize = 11.sp,
                        color = colors.inkMuted,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    EqCurveChart(bands = bands, compact = true)
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = stringResource(R.string.nav_tuner),
                        tint = colors.inkSubtle,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        // Real Hardware Capability Matrix
        PaperCard(contentPadding = 18.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    MicroLabel(text = stringResource(R.string.studio_live_status))
                    Text(
                        text = stringResource(R.string.studio_hw_capabilities),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 23.sp,
                        color = colors.ink,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.Headphones,
                    contentDescription = null,
                    tint = colors.gilt,
                    modifier = Modifier.size(18.dp),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            capRows.forEachIndexed { idx, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = row.label,
                            fontFamily = SansFontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = row.detail,
                            fontFamily = SansFontFamily,
                            fontSize = 11.5.sp,
                            color = colors.inkSubtle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    CapabilityBadge(tier = row.tier)
                }
                if (idx < capRows.lastIndex) {
                    HorizontalDivider(color = colors.ring, thickness = 1.dp)
                }
            }

            if (detectedOutputs.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                PaperInset(contentPadding = 10.dp) {
                    MicroLabel(text = stringResource(R.string.studio_active_routes), modifier = Modifier.padding(bottom = 4.dp))
                    Text(
                        text = detectedOutputs.joinToString("  ·  "),
                        fontFamily = MonoFontFamily,
                        fontSize = 10.5.sp,
                        color = colors.inkMuted,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            PaperInset(contentPadding = 12.dp) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = colors.gilt,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(14.dp),
                    )
                    Text(
                        text = device.capabilities.protocolNote,
                        fontFamily = EditorialFontFamily,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = colors.inkMuted,
                    )
                }
            }
        }
    }
}

private data class CapRow(val label: String, val detail: String, val tier: SupportTier)
