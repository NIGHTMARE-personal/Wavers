package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BluetoothConnected
import androidx.compose.material.icons.outlined.BluetoothDisabled
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalDensity
import com.example.audio.MediaPlaybackState
import com.example.domain.AudioDevice
import com.example.domain.BatteryMode
import com.example.domain.FxPreset
import com.example.domain.SupportTier
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PillFontFamily
import com.example.ui.theme.WaversMotion
import com.example.ui.theme.WaversTheme
import com.example.ui.theme.pressScale
import kotlin.math.roundToInt
import kotlin.math.sqrt

@Composable
fun ConnectionPopup(
    open: Boolean,
    device: AudioDevice,
    activePreset: FxPreset,
    presets: List<FxPreset>,
    playback: MediaPlaybackState,
    onSelectPreset: (FxPreset) -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onRequestTrackSync: () -> Unit,
    onClose: () -> Unit,
    onOpenControl: () -> Unit,
) {
    val colors = WaversTheme.colors
    val density = LocalDensity.current
    var showPresetPicker by remember { mutableStateOf(false) }
    val enterOffsetPx = with(density) { 88.dp.toPx().roundToInt() }
    val exitOffsetPx = with(density) { 64.dp.toPx().roundToInt() }
    val popupDamping = remember { (28f / (2f * sqrt(320f * 0.85f))).coerceIn(0.4f, 1f) }
    val popupOffsetSpring = remember {
        spring<IntOffset>(dampingRatio = popupDamping, stiffness = 320f)
    }

    AnimatedVisibility(
        visible = open,
        enter = fadeIn(tween(220, easing = WaversMotion.EditorialEasing)),
        exit = fadeOut(tween(220, easing = WaversMotion.EditorialEasing)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.backdrop)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        showPresetPicker = false
                        onClose()
                    },
                )
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            AnimatedVisibility(
                visible = open,
                enter = slideInVertically(
                    animationSpec = popupOffsetSpring,
                    initialOffsetY = { enterOffsetPx },
                ) + scaleIn(
                    initialScale = 0.92f,
                    animationSpec = WaversMotion.PopupSpringFloat,
                ) + fadeIn(tween(200, easing = WaversMotion.EditorialEasing)),
                exit = slideOutVertically(
                    animationSpec = tween(200, easing = WaversMotion.EditorialEasing),
                    targetOffsetY = { exitOffsetPx },
                ) + scaleOut(
                    targetScale = 0.95f,
                    animationSpec = tween(200, easing = WaversMotion.EditorialEasing),
                ) + fadeOut(tween(180, easing = WaversMotion.EditorialEasing)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(28.dp, RoundedCornerShape(32.dp), spotColor = Color.Black.copy(alpha = 0.6f))
                        .clip(RoundedCornerShape(32.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(colors.glassBgDeep, colors.glassBg),
                            ),
                        )
                        .border(1.dp, colors.glassBorderStrong, RoundedCornerShape(32.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Top grab handle + close
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .width(40.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(colors.glassBorderStrong),
                        )
                        IconButton(
                            onClick = {
                                showPresetPicker = false
                                onClose()
                            },
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .testTag("close_pairing_popup"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(colors.glassSurface),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Close pairing dialog",
                                    tint = colors.glassMuted,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    // Honest Bluetooth / Output status row (only pulse green when truly connected!)
                    val isBtConnected = device.isRealBluetooth && device.isConnected
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (isBtConnected) {
                            val pulse = rememberInfiniteTransition(label = "bt_pulse")
                            val pulseScale by pulse.animateFloat(
                                initialValue = 1f,
                                targetValue = 2.2f,
                                animationSpec = infiniteRepeatable(
                                    tween(900, easing = FastOutSlowInEasing),
                                    RepeatMode.Reverse,
                                ),
                                label = "pulseScale",
                            )
                            val pulseAlpha by pulse.animateFloat(
                                initialValue = 0.9f,
                                targetValue = 0f,
                                animationSpec = infiniteRepeatable(
                                    tween(900, easing = FastOutSlowInEasing),
                                    RepeatMode.Reverse,
                                ),
                                label = "pulseAlpha",
                            )
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(16.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .scale(pulseScale)
                                        .clip(CircleShape)
                                        .background(colors.glassSage.copy(alpha = pulseAlpha)),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(colors.glassSage),
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(colors.glassMuted.copy(alpha = 0.55f)),
                            )
                        }
                        Icon(
                            imageVector = when {
                                isBtConnected -> Icons.Outlined.BluetoothConnected
                                device.isRealBluetooth -> Icons.Outlined.BluetoothDisabled
                                else -> Icons.Outlined.Smartphone
                            },
                            contentDescription = null,
                            tint = if (isBtConnected) colors.glassSage else colors.glassMuted,
                            modifier = Modifier.size(14.dp),
                        )
                        val statusLabel = when {
                            isBtConnected -> stringResource(R.string.popup_status_connected)
                            device.isRealBluetooth -> stringResource(R.string.popup_status_disconnected)
                            else -> stringResource(R.string.popup_status_phone_only)
                        }
                        Text(
                            text = buildString {
                                append(statusLabel)
                                append(" · ")
                                append(device.codec)
                                device.latencyMs?.let { append(" · ~${it}MS") }
                            },
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            letterSpacing = 2.0.sp,
                            color = colors.glassMuted,
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = device.name,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 30.sp,
                        lineHeight = 32.sp,
                        color = colors.glassInk,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    EarbudArt(
                        formFactor = device.formFactor,
                        onGlass = true,
                        animated = true,
                        modifier = Modifier
                            .width(188.dp)
                            .height(120.dp),
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (device.battery.mode == BatteryMode.COMBINED || device.battery.mode == BatteryMode.UNAVAILABLE) {
                            BatteryRing(
                                label = stringResource(R.string.popup_battery_headset),
                                percent = device.battery.left,
                                charging = device.battery.chargingLeft,
                                onGlass = true,
                                size = 58.dp,
                                delayMs = 80,
                            )
                        } else {
                            BatteryRing(stringResource(R.string.popup_battery_left), device.battery.left, device.battery.chargingLeft, onGlass = true, size = 56.dp, delayMs = 80)
                            BatteryRing(stringResource(R.string.popup_battery_right), device.battery.right, device.battery.chargingRight, onGlass = true, size = 56.dp, delayMs = 160)
                            BatteryRing(stringResource(R.string.popup_battery_case), device.battery.casePercent, device.battery.chargingCase, onGlass = true, size = 56.dp, delayMs = 240)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Universal Media Player Pill inside the Popup
                    MediaPlayerPill(
                        playback = playback,
                        onPlayPause = onPlayPause,
                        onPrevious = onPrevious,
                        onNext = onNext,
                        onRequestTrackSync = onRequestTrackSync,
                        onGlass = true,
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Clickable Preset Pill (no "FxSound" label!) — opens inline preset picker
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.glassSurface)
                            .border(
                                width = 1.dp,
                                color = if (showPresetPicker) colors.glassGilt else colors.glassBorder,
                                shape = CircleShape,
                            )
                            .clickable { showPresetPicker = !showPresetPicker }
                            .testTag("popup_preset_picker_toggle")
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(colors.glassGilt),
                        )
                        Text(
                            text = activePreset.name,
                            fontFamily = PillFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = colors.glassInk,
                        )
                        Icon(
                            imageVector = if (showPresetPicker) {
                                Icons.Outlined.KeyboardArrowUp
                            } else {
                                Icons.Outlined.KeyboardArrowDown
                            },
                            contentDescription = "Switch preset",
                            tint = colors.glassMuted,
                            modifier = Modifier.size(16.dp),
                        )
                    }

                    // Expandable Inline Preset Switcher directly inside the popup
                    AnimatedVisibility(
                        visible = showPresetPicker,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            presets.forEach { preset ->
                                val selected = preset.id == activePreset.id
                                Box(
                                    modifier = Modifier
                                        .height(38.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) colors.glassGilt else colors.glassSurface)
                                        .border(
                                            width = 1.dp,
                                            color = if (selected) colors.glassGilt else colors.glassBorder,
                                            shape = CircleShape,
                                        )
                                        .clickable {
                                            onSelectPreset(preset)
                                            showPresetPicker = false
                                        }
                                        .testTag("popup_preset_${preset.id}")
                                        .padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = preset.name,
                                        fontFamily = PillFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 11.5.sp,
                                        color = if (selected) colors.glassCtaInk else colors.glassInk,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Dual Action Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val openStudioInteraction = remember { MutableInteractionSource() }
                        val openControlInteraction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .pressScale(openStudioInteraction, pressedScale = 0.95f)
                                .clip(CircleShape)
                                .background(colors.glassCtaBg)
                                .clickable(
                                    interactionSource = openStudioInteraction,
                                    indication = null,
                                    onClick = {
                                        showPresetPicker = false
                                        onClose()
                                    },
                                )
                                .testTag("popup_open_studio"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.popup_open_studio),
                                fontFamily = PillFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = colors.glassCtaInk,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .pressScale(openControlInteraction, pressedScale = 0.95f)
                                .clip(CircleShape)
                                .background(colors.glassSurface)
                                .border(1.dp, colors.glassBorder, CircleShape)
                                .clickable(
                                    interactionSource = openControlInteraction,
                                    indication = null,
                                    onClick = {
                                        showPresetPicker = false
                                        onClose()
                                        onOpenControl()
                                    },
                                )
                                .testTag("popup_open_control"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = null,
                                tint = colors.glassInk,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(
                                    if (device.capabilities.ancControl == SupportTier.VENDOR_GATT) {
                                        R.string.popup_quick_anc
                                    } else {
                                        R.string.popup_controls
                                    },
                                ),
                                fontFamily = PillFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                color = colors.glassInk,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }
}
