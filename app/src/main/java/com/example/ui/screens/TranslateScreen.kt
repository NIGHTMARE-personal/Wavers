package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DeviceCatalog
import com.example.domain.AudioDevice
import com.example.domain.OutputSource
import com.example.domain.TranslateLine
import com.example.domain.TranslateMode
import com.example.domain.TranslateSpeed
import com.example.ui.components.HalfCircleDialer
import com.example.ui.components.MicroLabel
import com.example.ui.components.PaperCard
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.EditorialFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PillFontFamily
import com.example.ui.theme.SansFontFamily
import com.example.ui.theme.WaversMotion
import com.example.ui.theme.WaversTheme
import com.example.ui.theme.pressScale

private val WAVE_HEIGHTS = listOf(10f, 22f, 16f, 30f, 18f, 28f, 12f, 26f, 20f, 32f, 14f, 24f, 18f, 12f)

@Composable
fun TranslateScreen(
    device: AudioDevice,
    outputSource: OutputSource,
    sourceLangCode: String,
    targetLangCode: String,
    mode: TranslateMode,
    speed: TranslateSpeed,
    isListening: Boolean,
    isTranslating: Boolean,
    partialTranscript: String,
    errorMessage: String?,
    transcript: List<TranslateLine>,
    onChangeSourceLang: (String) -> Unit,
    onChangeTargetLang: (String) -> Unit,
    onSwapLanguages: () -> Unit,
    onChangeMode: (TranslateMode) -> Unit,
    onChangeSpeed: (TranslateSpeed) -> Unit,
    onToggleListen: () -> Unit,
    onSubmitText: (String) -> Unit,
    onSpeakLine: (TranslateLine) -> Unit,
    onClearTranscript: () -> Unit,
    onDismissError: () -> Unit,
    isVisible: Boolean = true,
) {
    val colors = WaversTheme.colors
    var typedPhrase by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column {
            Text(
                text = stringResource(R.string.translate_title),
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 34.sp,
                lineHeight = 36.sp,
                color = colors.ink,
            )
            Text(
                text = stringResource(
                    if (outputSource == OutputSource.EARBUDS) R.string.translate_subtitle_earbuds else R.string.translate_subtitle_speaker,
                ),
                fontFamily = EditorialFontFamily,
                fontStyle = FontStyle.Italic,
                fontSize = 13.sp,
                color = colors.inkMuted,
                modifier = Modifier.padding(top = 2.dp),
            )
        }

        // Open-Canvas Split Half-Circle Rotary Language Dialers
        HalfCircleDialer(
            languages = DeviceCatalog.TRANSLATE_LANGUAGES,
            sourceLangCode = sourceLangCode,
            targetLangCode = targetLangCode,
            onChangeSource = onChangeSourceLang,
            onChangeTarget = onChangeTargetLang,
            onSwap = onSwapLanguages,
        )

        // Mode Switcher Capsules
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(colors.surface)
                .border(1.dp, colors.ring, CircleShape)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TranslateMode.entries.forEach { m ->
                val active = m == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .height(40.dp)
                        .clip(CircleShape)
                        .background(if (active) colors.ink else Color.Transparent)
                        .clickable { onChangeMode(m) }
                        .testTag("translate_mode_${m.name.lowercase()}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = m.label,
                        fontFamily = PillFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.5.sp,
                        color = if (active) colors.inkInverse else colors.inkMuted,
                        maxLines = 1,
                    )
                }
            }
        }

        // Fast / Quality Engine Toggle
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                MicroLabel(text = stringResource(R.string.translate_speed_label))
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.surface)
                        .border(1.dp, colors.ring, CircleShape)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    TranslateSpeed.entries.forEach { option ->
                        val active = option == speed
                        val label = stringResource(
                            if (option == TranslateSpeed.FAST) R.string.translate_speed_fast else R.string.translate_speed_quality,
                        )
                        val icon = if (option == TranslateSpeed.FAST) Icons.Outlined.Bolt else Icons.Outlined.AutoAwesome
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(36.dp)
                                .clip(CircleShape)
                                .background(if (active) colors.ink else Color.Transparent)
                                .clickable { onChangeSpeed(option) }
                                .testTag("translate_speed_${option.name.lowercase()}")
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (active) colors.inkInverse else colors.inkMuted,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = label,
                                    fontFamily = PillFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.sp,
                                    color = if (active) colors.inkInverse else colors.inkMuted,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
            Text(
                text = stringResource(
                    if (speed == TranslateSpeed.FAST) R.string.translate_speed_fast_desc else R.string.translate_speed_quality_desc,
                ),
                fontFamily = EditorialFontFamily,
                fontStyle = FontStyle.Italic,
                fontSize = 11.5.sp,
                color = colors.inkSubtle,
            )
        }

        // Live Waveform & Mic Trigger Card
        PaperCard(contentPadding = 16.dp) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isListening || isTranslating) colors.accent else colors.sage),
                    )
                    Icon(
                        imageVector = if (outputSource == OutputSource.EARBUDS) {
                            Icons.Outlined.Headphones
                        } else {
                            Icons.Outlined.Smartphone
                        },
                        contentDescription = null,
                        tint = colors.gilt,
                        modifier = Modifier.size(14.dp),
                    )
                    val statusWord = stringResource(
                        when {
                            isListening -> R.string.translate_state_listening
                            isTranslating -> R.string.translate_state_translating
                            else -> R.string.translate_state_standby
                        },
                    )
                    MicroLabel(
                        text = "${if (outputSource == OutputSource.EARBUDS) device.name else stringResource(R.string.output_phone_speaker)} · $statusWord",
                    )
                }

                // Live Waveform Bars (only animates infinitely while active & tab visible)
                val activeWave = isVisible && (isListening || isTranslating)
                val waveTransition = if (activeWave) rememberInfiniteTransition(label = "wave") else null
                Row(
                    modifier = Modifier
                        .height(38.dp)
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    WAVE_HEIGHTS.forEachIndexed { i, maxH ->
                        val targetBarDp = if (waveTransition != null) {
                            val anim by waveTransition.animateFloat(
                                initialValue = 6f,
                                targetValue = 6f,
                                animationSpec = infiniteRepeatable(
                                    animation = keyframes {
                                        durationMillis = 1050 + (i % 4) * 140
                                        6f at 0 using FastOutSlowInEasing
                                        (maxH * 0.85f) at ((1050 + (i % 4) * 140) * 0.25f).toInt() using FastOutSlowInEasing
                                        8f at ((1050 + (i % 4) * 140) * 0.50f).toInt() using FastOutSlowInEasing
                                        maxOf(8f, maxH * 0.65f) at ((1050 + (i % 4) * 140) * 0.75f).toInt() using FastOutSlowInEasing
                                        6f at (1050 + (i % 4) * 140)
                                    },
                                    repeatMode = RepeatMode.Restart,
                                    initialStartOffset = StartOffset(i * 50),
                                ),
                                label = "bar_$i",
                            )
                            anim.dp
                        } else {
                            5.dp
                        }
                        val barH by animateDpAsState(
                            targetValue = targetBarDp,
                            animationSpec = if (activeWave) tween(60) else tween(300, easing = WaversMotion.EditorialEasing),
                            label = "bar_h_$i",
                        )
                        Box(
                            modifier = Modifier
                                .width(3.5.dp)
                                .height(barH)
                                .clip(CircleShape)
                                .background(if (activeWave) colors.accent else colors.gilt),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Central Mic Button with expanding concentric listening ring (68dp)
                val micInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier.size(72.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isListening && isVisible) {
                        val micPulse = rememberInfiniteTransition(label = "mic_pulse")
                        val ringScale by micPulse.animateFloat(
                            initialValue = 0.95f,
                            targetValue = 1.24f,
                            animationSpec = infiniteRepeatable(
                                tween(1400, easing = LinearOutSlowInEasing),
                                RepeatMode.Restart,
                            ),
                            label = "micRingScale",
                        )
                        val ringAlpha by micPulse.animateFloat(
                            initialValue = 0.7f,
                            targetValue = 0f,
                            animationSpec = infiniteRepeatable(
                                tween(1400, easing = LinearOutSlowInEasing),
                                RepeatMode.Restart,
                            ),
                            label = "micRingAlpha",
                        )
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .graphicsLayer {
                                    scaleX = ringScale
                                    scaleY = ringScale
                                    alpha = ringAlpha
                                }
                                .border(1.dp, colors.accent, CircleShape),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .pressScale(micInteraction, pressedScale = 0.93f)
                            .shadow(10.dp, CircleShape, spotColor = colors.ink.copy(alpha = 0.28f))
                            .clip(CircleShape)
                            .background(if (isListening) colors.accent else colors.ink)
                            .clickable(
                                interactionSource = micInteraction,
                                indication = null,
                                enabled = !isTranslating,
                                onClick = onToggleListen,
                            )
                            .testTag("translate_mic_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            isTranslating -> CircularProgressIndicator(
                                color = colors.inkInverse,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(22.dp),
                            )
                            isListening -> Icon(
                                imageVector = Icons.Outlined.Stop,
                                contentDescription = "Stop listening",
                                tint = colors.inkInverse,
                                modifier = Modifier.size(22.dp),
                            )
                            else -> Icon(
                                imageVector = Icons.Outlined.Mic,
                                contentDescription = "Start live translation",
                                tint = colors.inkInverse,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }

                Text(
                    text = when {
                        partialTranscript.isNotBlank() -> "“$partialTranscript”"
                        isListening -> stringResource(R.string.translate_hint_listening)
                        isTranslating -> stringResource(
                            if (speed == TranslateSpeed.FAST) R.string.translate_hint_translating_fast else R.string.translate_hint_translating_quality,
                        )
                        else -> stringResource(R.string.translate_hint_tap)
                    },
                    fontFamily = PillFontFamily,
                    fontSize = 11.sp,
                    color = colors.inkMuted,
                    modifier = Modifier.padding(top = 8.dp),
                )

                // Direct Phrase Input for Quiet Rooms / Emulators
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = typedPhrase,
                        onValueChange = { typedPhrase = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.translate_input_placeholder),
                                fontFamily = SansFontFamily,
                                fontSize = 12.sp,
                                color = colors.inkSubtle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        singleLine = true,
                        shape = CircleShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.gilt,
                            unfocusedBorderColor = colors.ringStrong,
                            focusedTextColor = colors.ink,
                            unfocusedTextColor = colors.ink,
                            cursorColor = colors.gilt,
                            focusedContainerColor = colors.surface,
                            unfocusedContainerColor = colors.surface,
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (typedPhrase.isNotBlank() && !isTranslating) {
                                    onSubmitText(typedPhrase)
                                    typedPhrase = ""
                                }
                            },
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("translate_text_input"),
                    )

                    IconButton(
                        onClick = {
                            if (typedPhrase.isNotBlank() && !isTranslating) {
                                onSubmitText(typedPhrase)
                                typedPhrase = ""
                            }
                        },
                        enabled = typedPhrase.isNotBlank() && !isTranslating,
                        modifier = Modifier.testTag("translate_send_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (typedPhrase.isNotBlank() && !isTranslating) colors.ink else colors.surfaceSunken,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Send,
                                contentDescription = "Send text to translate",
                                tint = if (typedPhrase.isNotBlank() && !isTranslating) colors.inkInverse else colors.inkSubtle,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }

        // Transparent Gemini Error Banner (no silent mocks)
        if (!errorMessage.isNullOrBlank()) {
            PaperCard(
                contentPadding = 12.dp,
                borderColor = colors.accent.copy(alpha = 0.55f),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = errorMessage,
                            fontFamily = SansFontFamily,
                            fontSize = 12.sp,
                            color = colors.ink,
                        )
                    }
                    IconButton(onClick = onDismissError) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Dismiss error",
                            tint = colors.inkMuted,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        // Minimalist Hairline Transcript Stream
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MicroLabel(text = stringResource(R.string.translate_transcript_fmt, transcript.size))
                if (transcript.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.translate_clear),
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                        color = colors.inkSubtle,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onClearTranscript)
                            .testTag("clear_transcript_button")
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            if (transcript.isEmpty()) {
                Text(
                    text = stringResource(R.string.translate_empty),
                    fontFamily = EditorialFontFamily,
                    fontStyle = FontStyle.Italic,
                    fontSize = 12.5.sp,
                    color = colors.inkSubtle,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }

            transcript.forEachIndexed { idx, line ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSpeakLine(line) }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = line.translatedText,
                            fontFamily = EditorialFontFamily,
                            fontSize = 14.5.sp,
                            lineHeight = 20.sp,
                            color = colors.ink,
                        )
                        Text(
                            text = line.sourceText,
                            fontFamily = SansFontFamily,
                            fontSize = 11.5.sp,
                            color = colors.inkSubtle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = line.timestamp,
                            fontFamily = MonoFontFamily,
                            fontSize = 10.sp,
                            color = if (line.speaker == "remote") colors.gilt else colors.sage,
                        )
                        Icon(
                            imageVector = Icons.Outlined.VolumeUp,
                            contentDescription = "Speak translation",
                            tint = colors.inkSubtle,
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .size(13.dp),
                        )
                    }
                }
                if (idx < transcript.lastIndex) {
                    HorizontalDivider(color = colors.ring, thickness = 1.dp)
                }
            }
        }
    }
}
