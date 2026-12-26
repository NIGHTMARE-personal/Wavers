package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.FxPreset
import com.example.domain.OutputSource
import com.example.domain.PresetSource
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.EditorialFontFamily
import com.example.ui.theme.PillFontFamily
import com.example.ui.theme.WaversMotion
import com.example.ui.theme.WaversTheme
import com.example.ui.theme.pressScale
import kotlinx.coroutines.delay

@Composable
fun PresetsOverlay(
    open: Boolean,
    presets: List<FxPreset>,
    activePresetId: String,
    outputSource: OutputSource,
    onSelectPreset: (FxPreset) -> Unit,
    onRenamePreset: (String, String) -> Unit,
    onDeletePreset: (String) -> Unit,
    onChangeOutputSource: (OutputSource) -> Unit,
    onClose: () -> Unit,
) {
    val colors = WaversTheme.colors
    var renamingPreset by remember { mutableStateOf<FxPreset?>(null) }
    var renameText by remember { mutableStateOf("") }

    if (open) {
        BackHandler(onBack = onClose)
    }

    renamingPreset?.let { target ->
        AlertDialog(
            onDismissRequest = { renamingPreset = null },
            containerColor = colors.surfaceElevated,
            titleContentColor = colors.ink,
            textContentColor = colors.inkMuted,
            title = { Text(stringResource(R.string.preset_rename_title), fontFamily = DisplayFontFamily, fontSize = 24.sp) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it.take(28) },
                    label = { Text(stringResource(R.string.preset_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("overlay_rename_input"),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (renameText.isNotBlank()) {
                            onRenamePreset(target.id, renameText)
                        }
                        renamingPreset = null
                    },
                ) {
                    Text(stringResource(R.string.action_save), color = colors.gilt, fontFamily = PillFontFamily, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingPreset = null }) {
                    Text(stringResource(R.string.action_cancel), color = colors.inkMuted, fontFamily = PillFontFamily)
                }
            },
        )
    }

    AnimatedVisibility(
        visible = open,
        enter = fadeIn(tween(200, easing = WaversMotion.EditorialEasing)) + scaleIn(
            initialScale = 0.86f,
            animationSpec = WaversMotion.PresetsSpringFloat,
        ),
        exit = fadeOut(tween(180, easing = WaversMotion.EditorialEasing)) + scaleOut(
            targetScale = 0.92f,
            animationSpec = tween(180, easing = WaversMotion.EditorialEasing),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.paper)
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Minimal Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.presets_title),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 38.sp,
                        lineHeight = 40.sp,
                        color = colors.ink,
                    )
                    Text(
                        text = stringResource(R.string.presets_subtitle),
                        fontFamily = EditorialFontFamily,
                        fontStyle = FontStyle.Italic,
                        fontSize = 14.sp,
                        color = colors.inkMuted,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                val closeInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = onClose,
                    interactionSource = closeInteraction,
                    modifier = Modifier
                        .pressScale(closeInteraction, pressedScale = 0.90f)
                        .testTag("close_presets_overlay"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.Transparent)
                            .border(1.dp, colors.ringStrong, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close presets",
                            tint = colors.ink,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Transparent Outline-Only Preset Grid (Custom + Built-in presets with staggered entrance)
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(presets, key = { _, p -> p.id }) { idx, preset ->
                    val isActive = preset.id == activePresetId
                    val isCustom = preset.source == PresetSource.CUSTOM
                    val pillInteraction = remember { MutableInteractionSource() }
                    var appeared by remember { mutableStateOf(false) }
                    LaunchedEffect(open) {
                        if (open) {
                            appeared = false
                            delay((idx * 14L).coerceAtMost(220L))
                            appeared = true
                        }
                    }
                    val pillAlpha by animateFloatAsState(
                        targetValue = if (appeared) 1f else 0f,
                        animationSpec = tween(160, easing = WaversMotion.EditorialEasing),
                        label = "preset_alpha_${preset.id}",
                    )
                    val pillScale by animateFloatAsState(
                        targetValue = if (appeared) 1f else 0.92f,
                        animationSpec = WaversMotion.PresetPillSpringFloat,
                        label = "preset_scale_${preset.id}",
                    )
                    Row(
                        modifier = Modifier
                            .height(48.dp)
                            .graphicsLayer {
                                alpha = pillAlpha
                                scaleX = pillScale
                                scaleY = pillScale
                            }
                            .pressScale(pillInteraction, pressedScale = 0.97f)
                            .clip(CircleShape)
                            .background(Color.Transparent)
                            .border(
                                width = if (isActive) 1.5.dp else 1.dp,
                                color = if (isActive) colors.gilt else colors.ringStrong,
                                shape = CircleShape,
                            )
                            .clickable(
                                interactionSource = pillInteraction,
                                indication = null,
                                onClick = {
                                    onSelectPreset(preset)
                                    onClose()
                                },
                            )
                            .testTag("preset_pill_${preset.id}")
                            .padding(start = 12.dp, end = if (isCustom) 6.dp else 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = if (isCustom) Arrangement.SpaceBetween else Arrangement.Center,
                    ) {
                        Text(
                            text = preset.name,
                            fontFamily = PillFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = if (isActive) colors.gilt else colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = if (isCustom) Modifier.weight(1f) else Modifier,
                        )
                        if (isCustom) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            renameText = preset.name
                                            renamingPreset = preset
                                        }
                                        .testTag("rename_preset_${preset.id}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Rename ${preset.name}",
                                        tint = colors.inkMuted,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .clickable { onDeletePreset(preset.id) }
                                        .testTag("delete_preset_${preset.id}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete ${preset.name}",
                                        tint = colors.accent,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.ring, thickness = 1.dp)

            // Bottom-Center Transparent Outline Output Source Switcher
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MicroLabel(text = stringResource(R.string.presets_output_source))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutputSourcePill(
                        label = stringResource(R.string.output_earbuds),
                        icon = Icons.Outlined.Headphones,
                        selected = outputSource == OutputSource.EARBUDS,
                        onClick = { onChangeOutputSource(OutputSource.EARBUDS) },
                        testTag = "output_earbuds_button",
                    )
                    OutputSourcePill(
                        label = stringResource(R.string.output_phone_speaker),
                        icon = Icons.Outlined.Smartphone,
                        selected = outputSource == OutputSource.PHONE_SPEAKER,
                        onClick = { onChangeOutputSource(OutputSource.PHONE_SPEAKER) },
                        testTag = "output_speaker_button",
                    )
                }
            }
        }
    }
}

@Composable
private fun OutputSourcePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val colors = WaversTheme.colors
    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(Color.Transparent)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) colors.gilt else colors.ringStrong,
                shape = CircleShape,
            )
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) colors.gilt else colors.inkMuted,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontFamily = PillFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            color = if (selected) colors.gilt else colors.inkMuted,
        )
    }
}
