package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Hearing
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.SettingsBluetooth
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.AncMode
import com.example.domain.AudioDevice
import com.example.domain.GestureAction
import com.example.domain.GestureSlot
import com.example.domain.SupportTier
import com.example.ui.components.CapabilityBadge
import com.example.ui.components.MicroLabel
import com.example.ui.components.PaperCard
import com.example.ui.components.PaperInset
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.EditorialFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PillFontFamily
import com.example.ui.theme.SansFontFamily
import com.example.ui.theme.WaversTheme

@Composable
fun ControlScreen(
    device: AudioDevice,
    autoPopupOutsideApp: Boolean,
    canDrawOverlays: Boolean,
    onSelectAnc: (AncMode) -> Unit,
    onAncDepthChange: (Int) -> Unit,
    onGestureChange: (String, GestureSlot, GestureAction) -> Unit,
    onToggleAutoPopup: (Boolean) -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
) {
    val colors = WaversTheme.colors
    val ancLocked = device.capabilities.ancControl != SupportTier.VENDOR_GATT
    val gestureLocked = device.capabilities.gestureRemap != SupportTier.VENDOR_GATT

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column {
            MicroLabel(text = stringResource(R.string.control_eyebrow_fmt, device.name))
            Text(
                text = stringResource(R.string.control_title),
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 32.sp,
                lineHeight = 35.sp,
                color = colors.ink,
                modifier = Modifier.padding(top = 4.dp),
            )
            Text(
                text = stringResource(R.string.control_subtitle),
                fontFamily = EditorialFontFamily,
                fontStyle = FontStyle.Italic,
                fontSize = 13.sp,
                color = colors.inkMuted,
                modifier = Modifier.padding(top = 2.dp),
            )
        }

        // Real Android System Controls (Always Workable)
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
                            if (canDrawOverlays) R.string.control_overlay_active else R.string.control_overlay_prompt,
                        ),
                        fontFamily = SansFontFamily,
                        fontSize = 11.5.sp,
                        color = colors.inkMuted,
                        modifier = Modifier.padding(top = 3.dp),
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
                )
            }
            if (!canDrawOverlays && autoPopupOutsideApp) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.ink)
                        .clickable(onClick = onRequestOverlayPermission)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.control_allow_overlay),
                        fontFamily = PillFontFamily,
                        fontSize = 11.sp,
                        color = colors.inkInverse,
                    )
                }
            }
        }

        if (ancLocked || gestureLocked) {
            PaperCard(
                contentPadding = 16.dp,
                borderColor = colors.accent.copy(alpha = 0.45f),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(R.string.control_readonly_fmt, device.name),
                                fontFamily = PillFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = colors.ink,
                            )
                        }
                        Text(
                            text = stringResource(R.string.control_readonly_desc),
                            fontFamily = SansFontFamily,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = colors.inkMuted,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(CircleShape)
                            .background(colors.surface)
                            .border(1.dp, colors.ringStrong, CircleShape)
                            .clickable(onClick = onOpenBluetoothSettings)
                            .testTag("control_bt_settings_button")
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SettingsBluetooth,
                            contentDescription = "Open Bluetooth settings",
                            tint = colors.ink,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        // Noise Cancellation Card
        PaperCard(
            contentPadding = 18.dp,
            modifier = Modifier.alpha(if (ancLocked) 0.78f else 1f),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    MicroLabel(text = stringResource(R.string.control_acoustic_isolation))
                    Text(
                        text = stringResource(R.string.control_anc_title),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 23.sp,
                        color = colors.ink,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                CapabilityBadge(tier = device.capabilities.ancControl)
            }

            Spacer(modifier = Modifier.height(14.dp))

            val rows = AncMode.entries.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        pair.forEach { mode ->
                            val supported = device.ancSupportedModes.contains(mode)
                            val active = device.ancMode == mode
                            val icon = when (mode) {
                                AncMode.OFF -> Icons.Outlined.Tune
                                AncMode.ANC -> Icons.Outlined.Shield
                                AncMode.ADAPTIVE -> Icons.Outlined.Air
                                AncMode.TRANSPARENCY -> Icons.Outlined.Hearing
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (active) colors.ink else colors.surface)
                                    .border(
                                        width = 1.dp,
                                        color = if (active) colors.ink else colors.ring,
                                        shape = RoundedCornerShape(16.dp),
                                    )
                                    .alpha(if (ancLocked || !supported) 0.55f else 1f)
                                    .clickable(enabled = !ancLocked && supported) { onSelectAnc(mode) }
                                    .testTag("anc_mode_${mode.name.lowercase()}")
                                    .padding(14.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (active) colors.gilt else colors.inkMuted,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    if (active) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(colors.sage),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = mode.label,
                                    fontFamily = PillFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.5.sp,
                                    color = if (active) colors.inkInverse else colors.ink,
                                )
                                Text(
                                    text = mode.desc,
                                    fontFamily = SansFontFamily,
                                    fontSize = 11.sp,
                                    color = if (active) colors.inkInverse.copy(alpha = 0.72f) else colors.inkSubtle,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.control_anc_depth),
                    fontFamily = PillFontFamily,
                    fontSize = 11.5.sp,
                    color = colors.inkMuted,
                )
                Text(
                    text = if (device.ancMode == AncMode.OFF) "0%" else "${device.ancDepth}%",
                    fontFamily = MonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink,
                )
            }
            Slider(
                value = if (device.ancMode == AncMode.OFF) 0f else device.ancDepth.toFloat(),
                onValueChange = { onAncDepthChange(it.toInt()) },
                valueRange = 0f..100f,
                enabled = !ancLocked && device.ancMode != AncMode.OFF,
                colors = SliderDefaults.colors(
                    thumbColor = colors.ink,
                    activeTrackColor = colors.gilt,
                    inactiveTrackColor = colors.surfaceSunken,
                ),
            )
        }

        // Touch Gesture Remapping Card
        PaperCard(
            contentPadding = 18.dp,
            modifier = Modifier.alpha(if (gestureLocked) 0.78f else 1f),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    MicroLabel(text = stringResource(R.string.control_capacitive))
                    Text(
                        text = stringResource(R.string.control_touch_gestures),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 23.sp,
                        color = colors.ink,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.Fingerprint,
                    contentDescription = null,
                    tint = colors.gilt,
                    modifier = Modifier.size(18.dp),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf("left", "right").forEach { side ->
                    val sideMap = if (side == "left") device.gestures.left else device.gestures.right
                    PaperInset(contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            MicroLabel(text = stringResource(if (side == "left") R.string.control_left_earbud else R.string.control_right_earbud))
                            Text(
                                text = stringResource(if (gestureLocked) R.string.control_readonly else R.string.control_writable),
                                fontFamily = MonoFontFamily,
                                fontSize = 10.sp,
                                color = colors.inkSubtle,
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            GestureSlot.entries.forEach { slot ->
                                val currentAction = sideMap.actionFor(slot)
                                var expanded by remember(side, slot) { mutableStateOf(false) }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = slot.label,
                                        fontFamily = SansFontFamily,
                                        fontSize = 13.sp,
                                        color = colors.ink,
                                    )
                                    Box {
                                        Row(
                                            modifier = Modifier
                                                .height(40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(colors.surfaceElevated)
                                                .border(1.dp, colors.ring, RoundedCornerShape(10.dp))
                                                .clickable(enabled = !gestureLocked) { expanded = true }
                                                .testTag("gesture_${side}_${slot.name.lowercase()}")
                                                .padding(horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = currentAction.label,
                                                fontFamily = PillFontFamily,
                                                fontSize = 11.sp,
                                                color = if (gestureLocked) colors.inkMuted else colors.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = expanded,
                                            onDismissRequest = { expanded = false },
                                            modifier = Modifier.background(colors.surfaceElevated),
                                        ) {
                                            GestureAction.entries.forEach { opt ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = opt.label,
                                                            fontFamily = PillFontFamily,
                                                            fontSize = 12.sp,
                                                            color = colors.ink,
                                                        )
                                                    },
                                                    onClick = {
                                                        expanded = false
                                                        onGestureChange(side, slot, opt)
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
