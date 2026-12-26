package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.RotateLeft
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FxSoundPresets
import com.example.domain.DspMasterControls
import com.example.domain.EqBand
import com.example.domain.FxMacroSet
import com.example.domain.FxPreset
import com.example.domain.MacroKey
import com.example.domain.OutputSource
import com.example.domain.PresetSource
import com.example.ui.components.EqCurveChart
import com.example.ui.components.MicroLabel
import com.example.ui.components.PaperCard
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PillFontFamily
import com.example.ui.theme.WaversTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun TunerScreen(
    activePreset: FxPreset,
    bands: List<EqBand>,
    macros: FxMacroSet,
    master: DspMasterControls,
    balance: Int,
    isAuditioning: Boolean,
    outputSource: OutputSource,
    onOpenPresets: () -> Unit,
    onBandChange: (Int, Float) -> Unit,
    onBandQChange: (Int, Float) -> Unit,
    onMasterGainChange: (Float) -> Unit,
    onVolumeLevelingChange: (Float) -> Unit,
    onFilterQChange: (Float) -> Unit,
    onBalanceChange: (Int) -> Unit,
    onMacroChange: (MacroKey, Float) -> Unit,
    onMacroToggle: (MacroKey) -> Unit,
    onResetFlat: () -> Unit,
    onSaveCustomPreset: (String) -> Unit,
    onRenameCustomPreset: (String, String) -> Unit,
    onDeleteCustomPreset: (String) -> Unit,
    onToggleAudition: () -> Unit,
    onOpenSystemEq: () -> Unit,
) {
    val colors = WaversTheme.colors
    var activeBandIdx by remember { mutableStateOf<Int?>(null) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var presetNameInput by remember { mutableStateOf("") }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = colors.surfaceElevated,
            titleContentColor = colors.ink,
            textContentColor = colors.inkMuted,
            title = { Text(stringResource(R.string.preset_save_title), fontFamily = DisplayFontFamily, fontSize = 24.sp) },
            text = {
                OutlinedTextField(
                    value = presetNameInput,
                    onValueChange = { presetNameInput = it.take(28) },
                    label = { Text(stringResource(R.string.preset_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("save_preset_name_input"),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSaveCustomPreset(presetNameInput.ifBlank { "My Custom" })
                        presetNameInput = ""
                        showSaveDialog = false
                    },
                    modifier = Modifier.testTag("confirm_save_preset_button"),
                ) {
                    Text(stringResource(R.string.action_save), color = colors.gilt, fontFamily = PillFontFamily, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = colors.inkMuted, fontFamily = PillFontFamily)
                }
            },
        )
    }

    if (showRenameDialog && activePreset.source == PresetSource.CUSTOM) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = colors.surfaceElevated,
            titleContentColor = colors.ink,
            textContentColor = colors.inkMuted,
            title = { Text(stringResource(R.string.preset_rename_title), fontFamily = DisplayFontFamily, fontSize = 24.sp) },
            text = {
                OutlinedTextField(
                    value = presetNameInput,
                    onValueChange = { presetNameInput = it.take(28) },
                    label = { Text(stringResource(R.string.preset_new_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("rename_preset_input"),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (presetNameInput.isNotBlank()) {
                            onRenameCustomPreset(activePreset.id, presetNameInput)
                        }
                        showRenameDialog = false
                    },
                    modifier = Modifier.testTag("confirm_rename_preset_button"),
                ) {
                    Text(stringResource(R.string.action_rename), color = colors.gilt, fontFamily = PillFontFamily, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = colors.inkMuted, fontFamily = PillFontFamily)
                }
            },
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Minimal Tuner Lab Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.tuner_title),
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 36.sp,
                lineHeight = 38.sp,
                color = colors.ink,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.surface)
                        .border(1.dp, colors.ring, CircleShape)
                        .clickable(onClick = onOpenSystemEq)
                        .testTag("open_system_eq_button")
                        .semantics { contentDescription = "Open system equalizer panel" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Equalizer,
                        contentDescription = null,
                        tint = colors.ink,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Row(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(CircleShape)
                        .background(if (isAuditioning) colors.accent else colors.ink)
                        .clickable(onClick = onToggleAudition)
                        .testTag("tuner_audition_button")
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = if (isAuditioning) Icons.Outlined.Stop else Icons.Outlined.VolumeUp,
                        contentDescription = if (isAuditioning) "Stop audition" else "Play audition chord",
                        tint = colors.inkInverse,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = stringResource(if (isAuditioning) R.string.tuner_stop else R.string.tuner_audition),
                        fontFamily = PillFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.5.sp,
                        color = colors.inkInverse,
                    )
                }
            }
        }

        // Outlined Presets Trigger + Save Custom + Flat Reset
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .height(42.dp)
                    .clip(CircleShape)
                    .background(Color.Transparent)
                    .border(1.dp, colors.ringStrong, CircleShape)
                    .clickable(onClick = onOpenPresets)
                    .testTag("open_presets_button")
                    .padding(horizontal = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.GridView,
                    contentDescription = null,
                    tint = colors.gilt,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = stringResource(R.string.tuner_presets),
                    fontFamily = PillFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.5.sp,
                    color = colors.ink,
                )
            }

            Row(
                modifier = Modifier
                    .height(42.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .border(1.dp, colors.ring, CircleShape)
                    .clickable {
                        presetNameInput = ""
                        showSaveDialog = true
                    }
                    .testTag("save_custom_preset_button")
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.BookmarkAdd,
                    contentDescription = stringResource(R.string.preset_save_title),
                    tint = colors.gilt,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = stringResource(R.string.tuner_save),
                    fontFamily = PillFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.5.sp,
                    color = colors.ink,
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            Row(
                modifier = Modifier
                    .height(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onResetFlat)
                    .testTag("reset_eq_flat_button")
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.RotateLeft,
                    contentDescription = stringResource(R.string.tuner_flat),
                    tint = colors.inkSubtle,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = stringResource(R.string.tuner_flat),
                    fontFamily = MonoFontFamily,
                    fontSize = 10.sp,
                    letterSpacing = 1.sp,
                    color = colors.inkSubtle,
                )
            }
        }

        // Active Preset Label + Inline Rename/Delete for Custom Presets
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "${activePreset.name} · ${outputSource.label}",
                fontFamily = MonoFontFamily,
                fontSize = 11.sp,
                color = colors.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (activePreset.source == PresetSource.CUSTOM) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(colors.surface)
                            .border(1.dp, colors.ring, CircleShape)
                            .clickable {
                                presetNameInput = activePreset.name
                                showRenameDialog = true
                            }
                            .testTag("rename_active_preset_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Rename custom preset",
                            tint = colors.inkMuted,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(colors.surface)
                            .border(1.dp, colors.ring, CircleShape)
                            .clickable { onDeleteCustomPreset(activePreset.id) }
                            .testTag("delete_active_preset_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete custom preset",
                            tint = colors.accent,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }

        // Live Response Curve + 10-Band Vertical Sliders + Rotary Q Knobs
        PaperCard(contentPadding = 16.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MicroLabel(text = stringResource(R.string.tuner_parametric_eq))
                Text(
                    text = "±12 dB",
                    fontFamily = MonoFontFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.gilt,
                )
            }

            EqCurveChart(bands = bands, highlightIndex = activeBandIdx)

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = colors.ring, thickness = 1.dp)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                bands.forEachIndexed { idx, band ->
                    val isCut = band.gain <= -3f
                    val thumbColor = when {
                        isCut -> colors.accent
                        band.gain > 0f -> colors.gilt
                        else -> colors.ink
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = if (band.gain > 0f) "+${band.gain.roundToInt()}" else "${band.gain.roundToInt()}",
                            fontFamily = MonoFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isCut) colors.accent else colors.inkMuted,
                        )
                        Box(
                            modifier = Modifier
                                .height(126.dp)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Slider(
                                value = band.gain,
                                onValueChange = {
                                    activeBandIdx = idx
                                    onBandChange(idx, it)
                                },
                                onValueChangeFinished = { activeBandIdx = null },
                                valueRange = -12f..12f,
                                colors = SliderDefaults.colors(
                                    thumbColor = thumbColor,
                                    activeTrackColor = thumbColor.copy(alpha = 0.65f),
                                    inactiveTrackColor = colors.gridLine,
                                ),
                                modifier = Modifier
                                    .graphicsLayer {
                                        rotationZ = 270f
                                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                                    }
                                    .layout { measurable, constraints ->
                                        val placeable = measurable.measure(
                                            Constraints(
                                                minWidth = constraints.minHeight,
                                                maxWidth = constraints.maxHeight,
                                                minHeight = constraints.minWidth,
                                                maxHeight = constraints.maxWidth,
                                            ),
                                        )
                                        layout(placeable.height, placeable.width) {
                                            placeable.place(
                                                -placeable.width / 2 + placeable.height / 2,
                                                -placeable.height / 2 + placeable.width / 2,
                                            )
                                        }
                                    }
                                    .width(118.dp),
                            )
                        }
                        Text(
                            text = FxSoundPresets.formatFrequency(band.frequency),
                            fontFamily = MonoFontFamily,
                            fontSize = 8.5.sp,
                            color = colors.inkSubtle,
                            maxLines = 1,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        // Rotary Q-Factor Dial per band (drag vertically to adjust Q 0.4..4.0)
                        RotaryQKnob(
                            q = band.q,
                            onChange = { onBandQChange(idx, it) },
                            accentColor = thumbColor,
                        )
                    }
                }
            }
        }

        // Master Gain, Volume Leveling, Filter Q, Balance (matching screenshot controls)
        PaperCard(contentPadding = 18.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    MicroLabel(text = stringResource(R.string.tuner_preamp_dynamics))
                    Text(
                        text = stringResource(R.string.tuner_master_stage),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 23.sp,
                        color = colors.ink,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.tuner_live_dsp),
                    fontFamily = MonoFontFamily,
                    fontSize = 10.sp,
                    color = colors.sage,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MasterSliderRow(
                    label = stringResource(R.string.tuner_master_gain),
                    valueText = if (master.masterGainDb > 0f) {
                        "+${String.format("%.1f", master.masterGainDb)} dB"
                    } else {
                        "${String.format("%.1f", master.masterGainDb)} dB"
                    },
                    value = master.masterGainDb,
                    range = -12f..12f,
                    onValueChange = onMasterGainChange,
                )
                MasterSliderRow(
                    label = stringResource(R.string.tuner_volume_leveling),
                    valueText = "${String.format("%.1f", master.volumeLevelingDb)} dB",
                    value = master.volumeLevelingDb,
                    range = 0f..10f,
                    onValueChange = onVolumeLevelingChange,
                )
                MasterSliderRow(
                    label = stringResource(R.string.tuner_filter_q),
                    valueText = "${String.format("%.1f", master.filterQ)}x",
                    value = master.filterQ,
                    range = 0.5f..4.0f,
                    onValueChange = onFilterQChange,
                )
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.tuner_balance),
                            fontFamily = PillFontFamily,
                            fontSize = 12.sp,
                            color = colors.ink,
                        )
                        Text(
                            text = when {
                                balance == 0 -> "0 dB"
                                balance > 0 -> "+$balance% R"
                                else -> "$balance% L"
                            },
                            fontFamily = MonoFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.ink,
                        )
                    }
                    Slider(
                        value = balance.toFloat(),
                        onValueChange = { onBalanceChange(it.roundToInt()) },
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
                        Text(stringResource(R.string.tuner_left), fontFamily = MonoFontFamily, fontSize = 9.5.sp, color = colors.inkSubtle)
                        Text(stringResource(R.string.tuner_right), fontFamily = MonoFontFamily, fontSize = 9.5.sp, color = colors.inkSubtle)
                    }
                }
            }
        }

        // 5 Core FxSound Harmonic Shaping Macros (General: 4 / 0 / 2 / 5 / 5)
        PaperCard(contentPadding = 18.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    MicroLabel(text = stringResource(R.string.tuner_engine_macros))
                    Text(
                        text = stringResource(R.string.tuner_harmonic_shaping),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 23.sp,
                        color = colors.ink,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Text(
                    text = "0 — 10",
                    fontFamily = MonoFontFamily,
                    fontSize = 10.5.sp,
                    color = colors.inkSubtle,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MacroKey.entries.forEach { key ->
                    val enabled = macros.enabled.isEnabled(key)
                    val value = macros.valueOf(key)

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onMacroToggle(key) }
                                    .testTag("macro_toggle_${key.name.lowercase()}")
                                    .padding(vertical = 4.dp, horizontal = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (enabled) colors.gilt else colors.ringStrong),
                                )
                                Text(
                                    text = if (key == MacroKey.SURROUND) stringResource(R.string.tuner_surround_sound) else key.label,
                                    fontFamily = PillFontFamily,
                                    fontSize = 12.sp,
                                    color = if (enabled) colors.ink else colors.inkSubtle,
                                )
                            }
                            Text(
                                text = String.format("%.1f", value),
                                fontFamily = MonoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (enabled) colors.ink else colors.inkSubtle,
                            )
                        }
                        Slider(
                            value = value,
                            onValueChange = { onMacroChange(key, it) },
                            valueRange = 0f..10f,
                            enabled = enabled,
                            colors = SliderDefaults.colors(
                                thumbColor = colors.ink,
                                activeTrackColor = colors.gilt,
                                inactiveTrackColor = colors.surfaceSunken,
                                disabledThumbColor = colors.ringStrong,
                                disabledActiveTrackColor = colors.ringStrong,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MasterSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    val colors = WaversTheme.colors
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                fontFamily = PillFontFamily,
                fontSize = 12.sp,
                color = colors.ink,
            )
            Text(
                text = valueText,
                fontFamily = MonoFontFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.ink,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = colors.ink,
                activeTrackColor = colors.gilt,
                inactiveTrackColor = colors.surfaceSunken,
            ),
        )
    }
}

@Composable
private fun RotaryQKnob(
    q: Float,
    onChange: (Float) -> Unit,
    accentColor: Color,
) {
    val colors = WaversTheme.colors
    val norm = ((q - 0.4f) / 3.6f).coerceIn(0f, 1f)
    val startAngle = 135f
    val maxSweep = 270f

    Box(
        modifier = Modifier
            .size(28.dp)
            .semantics { contentDescription = "Filter Q ${String.format("%.1f", q)}" }
            .pointerInput(q) {
                var current = q
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    current = (current - dragAmount.y * 0.025f).coerceIn(0.4f, 4.0f)
                    onChange(current)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(26.dp)) {
            val stroke = 2.6.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = colors.ringStrong,
                startAngle = startAngle,
                sweepAngle = maxSweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawArc(
                color = accentColor,
                startAngle = startAngle,
                sweepAngle = maxSweep * norm,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            val rad = ((startAngle + maxSweep * norm) * PI / 180.0).toFloat()
            val r = (size.width - stroke) / 2f
            val cx = size.width / 2f + cos(rad) * r
            val cy = size.height / 2f + sin(rad) * r
            drawCircle(color = colors.surfaceElevated, radius = 3.2.dp.toPx(), center = Offset(cx, cy))
            drawCircle(color = accentColor, radius = 3.2.dp.toPx(), center = Offset(cx, cy), style = Stroke(width = 1.4.dp.toPx()))
        }
    }
}
