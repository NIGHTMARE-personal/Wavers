package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.RotateLeft
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.AudioDevice
import com.example.domain.CalibrationSource
import com.example.domain.CalibrationStage
import com.example.domain.CalibrationStepState
import com.example.ui.components.MicroLabel
import com.example.ui.components.PaperCard
import com.example.ui.components.PaperInset
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.EditorialFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PillFontFamily
import com.example.ui.theme.WaversMotion
import com.example.ui.theme.WaversTheme
import com.example.ui.theme.pressScale
import kotlin.math.abs
import kotlin.math.max

@Composable
fun BalanceScreen(
    device: AudioDevice,
    balance: Int,
    source: CalibrationSource,
    calibration: CalibrationStepState,
    onBalanceChange: (Int) -> Unit,
    onSourceChange: (CalibrationSource) -> Unit,
    onRunCalibration: () -> Unit,
    onPlayTestSide: (String) -> Unit,
) {
    val colors = WaversTheme.colors
    val leftDb = calibration.leftDb ?: device.lastMeasuredLeftDb ?: 0f
    val rightDb = calibration.rightDb ?: device.lastMeasuredRightDb ?: 0f
    val delta = leftDb - rightDb
    val running = calibration.stage == CalibrationStage.MIC_CHECK ||
        calibration.stage == CalibrationStage.LEFT_SWEEP ||
        calibration.stage == CalibrationStage.RIGHT_SWEEP

    val stepIndex = when (calibration.stage) {
        CalibrationStage.IDLE, CalibrationStage.ERROR -> -1
        CalibrationStage.MIC_CHECK -> 0
        CalibrationStage.LEFT_SWEEP -> 1
        CalibrationStage.RIGHT_SWEEP -> 2
        CalibrationStage.APPLIED -> 3
    }

    val steps = listOf("01 Mic Check", "02 Left Bud", "03 Right Bud", "04 Applied")

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column {
            MicroLabel(text = stringResource(R.string.balance_eyebrow))
            Text(
                text = stringResource(R.string.balance_title),
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 32.sp,
                lineHeight = 35.sp,
                color = colors.ink,
                modifier = Modifier.padding(top = 4.dp),
            )
            Text(
                text = stringResource(R.string.balance_subtitle),
                fontFamily = EditorialFontFamily,
                fontStyle = FontStyle.Italic,
                fontSize = 13.sp,
                color = colors.inkMuted,
                modifier = Modifier.padding(top = 2.dp),
            )
        }

        // Acoustic Symmetry Hero Card
        PaperCard(contentPadding = 18.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    MicroLabel(text = stringResource(R.string.balance_measured_output))
                    Text(
                        text = when {
                            leftDb == 0f && rightDb == 0f -> stringResource(R.string.balance_no_sweep)
                            abs(delta) < 0.3f -> stringResource(R.string.balance_symmetric)
                            delta > 0f -> "Delta: Right is ${String.format("%.1f", abs(delta))} dB quieter"
                            else -> "Delta: Left is ${String.format("%.1f", abs(delta))} dB quieter"
                        },
                        fontFamily = MonoFontFamily,
                        fontSize = 12.sp,
                        color = colors.inkMuted,
                        modifier = Modifier.padding(top = 3.dp),
                    )
                }
                if (calibration.stage == CalibrationStage.APPLIED) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.sageSoft)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = colors.sage,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = stringResource(R.string.balance_measured_badge),
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            color = colors.sage,
                        )
                    }
                }
            }

            // L/R dB Bars (initial = current value, never resets from 0 on tab switch)
            listOf(
                Triple("Left", leftDb, calibration.stage == CalibrationStage.LEFT_SWEEP),
                Triple("Right", rightDb, calibration.stage == CalibrationStage.RIGHT_SWEEP),
            ).forEach { (label, db, isActive) ->
                val targetFrac = ((db - 40f) / 50f).coerceIn(0.06f, 1f)
                val barFrac by animateFloatAsState(
                    targetValue = if (db <= 0f) 0.06f else targetFrac,
                    animationSpec = WaversMotion.BalanceBarSpringFloat,
                    label = "db_bar_$label",
                )
                val barColor = if (isActive || (db > 0f && db < max(leftDb, rightDb) - 0.5f)) {
                    colors.accent
                } else {
                    colors.gilt
                }

                Column(modifier = Modifier.padding(bottom = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "$label Earbud${if (isActive) " · Measuring…" else ""}",
                            fontFamily = PillFontFamily,
                            fontSize = 11.5.sp,
                            color = colors.ink,
                        )
                        Text(
                            text = if (db <= 0f) "— dB" else "${String.format("%.1f", db)} dB SPL",
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = colors.ink,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceSunken),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(barFrac)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(barColor),
                        )
                    }
                }
            }

            // 4-Step Wizard Capsule Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                steps.forEachIndexed { idx, label ->
                    val done = stepIndex > idx || calibration.stage == CalibrationStage.APPLIED
                    val current = stepIndex == idx && running
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(
                                when {
                                    current -> colors.accentSoft
                                    done -> colors.sageSoft
                                    else -> colors.surface
                                },
                            )
                            .border(1.dp, colors.ring, CircleShape)
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            fontFamily = MonoFontFamily,
                            fontSize = 8.5.sp,
                            lineHeight = 10.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            color = when {
                                current -> colors.accent
                                done -> colors.sage
                                else -> colors.inkMuted
                            },
                        )
                    }
                }
            }

            if (calibration.stage == CalibrationStage.ERROR && !calibration.errorMessage.isNullOrBlank()) {
                PaperInset(
                    contentPadding = 10.dp,
                    modifier = Modifier.padding(bottom = 12.dp),
                ) {
                    Text(
                        text = calibration.errorMessage,
                        fontFamily = PillFontFamily,
                        fontSize = 11.sp,
                        color = colors.accent,
                    )
                }
            }

            if (running) {
                PaperInset(
                    contentPadding = 10.dp,
                    modifier = Modifier.padding(bottom = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.balance_live_mic),
                            fontFamily = PillFontFamily,
                            fontSize = 11.sp,
                            color = colors.inkMuted,
                        )
                        Text(
                            text = "${String.format("%.1f", calibration.liveLevelDb)} dB",
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = colors.accent,
                        )
                    }
                }
            }

            // Primary Calibration Button
            val calInteraction = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .pressScale(calInteraction, pressedScale = 0.98f)
                    .clip(CircleShape)
                    .background(colors.ink)
                    .alpha(if (running) 0.6f else 1f)
                    .clickable(
                        interactionSource = calInteraction,
                        indication = null,
                        enabled = !running,
                        onClick = onRunCalibration,
                    )
                    .testTag("run_calibration_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Mic,
                    contentDescription = null,
                    tint = colors.inkInverse,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = stringResource(if (running) R.string.balance_running_sweep else R.string.balance_run_calibration),
                    fontFamily = PillFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = colors.inkInverse,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    "left" to stringResource(R.string.balance_test_left),
                    "right" to stringResource(R.string.balance_test_right),
                ).forEach { (side, label) ->
                    val sideInteraction = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .pressScale(sideInteraction, pressedScale = 0.96f)
                            .clip(CircleShape)
                            .background(colors.surface)
                            .border(1.dp, colors.ring, CircleShape)
                            .alpha(if (running) 0.5f else 1f)
                            .clickable(
                                interactionSource = sideInteraction,
                                indication = null,
                                enabled = !running,
                                onClick = { onPlayTestSide(side) },
                            )
                            .testTag("test_${side}_channel_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VolumeUp,
                            contentDescription = null,
                            tint = colors.ink,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = label,
                            fontFamily = PillFontFamily,
                            fontSize = 11.sp,
                            color = colors.ink,
                        )
                    }
                }
            }
        }

        // Manual Channel Offset Card
        PaperCard(contentPadding = 18.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    MicroLabel(text = stringResource(R.string.balance_manual_override))
                    Text(
                        text = stringResource(R.string.balance_channel_offset),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 23.sp,
                        color = colors.ink,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (balance == 0) colors.surface else colors.sageSoft)
                        .padding(horizontal = 11.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = when {
                            balance == 0 -> "0% Center"
                            balance > 0 -> "+$balance% R"
                            else -> "$balance% L"
                        },
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        color = if (balance == 0) colors.inkMuted else colors.sage,
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Slider(
                value = balance.toFloat(),
                onValueChange = { onBalanceChange(it.toInt()) },
                valueRange = -100f..100f,
                colors = SliderDefaults.colors(
                    thumbColor = colors.ink,
                    activeTrackColor = colors.gilt,
                    inactiveTrackColor = colors.surfaceSunken,
                ),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("100% L", fontFamily = MonoFontFamily, fontSize = 10.sp, color = colors.inkSubtle)
                Text("0%", fontFamily = MonoFontFamily, fontSize = 10.sp, color = colors.inkSubtle)
                Text("100% R", fontFamily = MonoFontFamily, fontSize = 10.sp, color = colors.inkSubtle)
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = colors.ring, thickness = 1.dp)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = device.calibrationNote,
                    fontFamily = EditorialFontFamily,
                    fontStyle = FontStyle.Italic,
                    fontSize = 12.sp,
                    color = colors.inkMuted,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onBalanceChange(0) }
                        .testTag("center_balance_button")
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.RotateLeft,
                        contentDescription = "Reset balance to center",
                        tint = colors.inkSubtle,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = stringResource(R.string.balance_center),
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                        color = colors.inkSubtle,
                    )
                }
            }
        }

        // Acoustic Test Source Switcher
        PaperCard(contentPadding = 16.dp) {
            MicroLabel(text = stringResource(R.string.balance_test_source), modifier = Modifier.padding(bottom = 10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(colors.surface)
                    .border(1.dp, colors.ring, CircleShape)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                CalibrationSource.entries.forEach { src ->
                    val active = src == source
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(CircleShape)
                            .background(if (active) colors.ink else colors.surface)
                            .clickable { onSourceChange(src) }
                            .testTag("cal_source_${src.name.lowercase()}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = src.label,
                            fontFamily = PillFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.5.sp,
                            color = if (active) colors.inkInverse else colors.inkMuted,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
