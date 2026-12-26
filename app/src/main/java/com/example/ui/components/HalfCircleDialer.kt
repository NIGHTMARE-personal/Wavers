package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.TranslateLanguage
import com.example.ui.theme.PillFontFamily
import com.example.ui.theme.WaversMotion
import com.example.ui.theme.WaversTheme
import com.example.ui.theme.pressScale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HalfCircleDialer(
    languages: List<TranslateLanguage>,
    sourceLangCode: String,
    targetLangCode: String,
    onChangeSource: (String) -> Unit,
    onChangeTarget: (String) -> Unit,
    onSwap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = WaversTheme.colors
    var swapRotationTarget by remember { mutableFloatStateOf(0f) }
    val swapRotation by animateFloatAsState(
        targetValue = swapRotationTarget,
        animationSpec = tween(
            durationMillis = WaversMotion.DURATION_BASE,
            easing = WaversMotion.EditorialEasing,
        ),
        label = "swap_rotation",
    )
    val swapInteraction = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(226.dp)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RotaryHalfArc(
            side = "left",
            caption = "From",
            languages = languages,
            selectedCode = sourceLangCode,
            onSelect = onChangeSource,
        )

        Box(
            modifier = Modifier
                .padding(top = 14.dp)
                .minimumInteractiveComponentSize()
                .pressScale(swapInteraction, pressedScale = 0.90f)
                .size(36.dp)
                .clip(CircleShape)
                .border(1.dp, colors.ringStrong, CircleShape)
                .clickable(
                    interactionSource = swapInteraction,
                    indication = null,
                    onClick = {
                        swapRotationTarget += 180f
                        onSwap()
                    },
                )
                .testTag("swap_languages_button")
                .semantics { contentDescription = "Swap source and target languages" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.SwapHoriz,
                contentDescription = null,
                tint = colors.gilt,
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer { rotationZ = swapRotation },
            )
        }

        RotaryHalfArc(
            side = "right",
            caption = "To",
            languages = languages,
            selectedCode = targetLangCode,
            onSelect = onChangeTarget,
        )
    }
}

@Composable
private fun RotaryHalfArc(
    side: String,
    caption: String,
    languages: List<TranslateLanguage>,
    selectedCode: String,
    onSelect: (String) -> Unit,
) {
    val colors = WaversTheme.colors
    val isLeft = side == "left"
    val dialW = 144.dp
    val dialH = 200.dp
    val centerY = 100.dp
    val radius = 84.dp
    val textRadius = 60.dp
    val stepDeg = 30.0
    val count = languages.size
    val selectedIndex = languages.indexOfFirst { it.code == selectedCode }.coerceAtLeast(0)
    val latestSelectedIndex by rememberUpdatedState(selectedIndex)
    val latestOnSelect by rememberUpdatedState(onSelect)

    val stepPx = with(LocalDensity.current) { 24.dp.toPx() }
    var dragAccum by remember { mutableFloatStateOf(0f) }

    // Single Animatable drives the entire arc rotation smoothly (1 animator instead of 36).
    val wheelPos = remember { Animatable(selectedIndex.toFloat()) }
    LaunchedEffect(selectedIndex, count) {
        if (count == 0) return@LaunchedEffect
        val current = wheelPos.value
        val curMod = ((current % count) + count) % count
        var delta = selectedIndex - curMod
        if (delta > count / 2f) delta -= count
        if (delta < -count / 2f) delta += count
        wheelPos.animateTo(current + delta, animationSpec = WaversMotion.DialerSpringFloat)
    }

    val arcPath = remember { Path() }
    val ticks = remember { listOf(-60, -45, -30, -15, 0, 15, 30, 45, 60) }

    Column(
        modifier = Modifier
            .width(dialW)
            .height(220.dp),
        horizontalAlignment = if (isLeft) Alignment.Start else Alignment.End,
    ) {
        MicroLabel(
            text = caption,
            modifier = Modifier.padding(
                start = if (isLeft) 8.dp else 0.dp,
                end = if (isLeft) 0.dp else 8.dp,
                bottom = 6.dp,
            ),
        )

        Box(
            modifier = Modifier
                .width(dialW)
                .height(dialH)
                .clipToBounds()
                .pointerInput(count, stepPx) {
                    detectVerticalDragGestures(
                        onDragStart = { dragAccum = 0f },
                        onDragEnd = { dragAccum = 0f },
                        onDragCancel = { dragAccum = 0f },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            dragAccum += dragAmount
                            while (abs(dragAccum) >= stepPx) {
                                val step = if (dragAccum > 0f) -1 else 1
                                val next = (latestSelectedIndex + step + count) % count
                                latestOnSelect(languages[next].code)
                                dragAccum -= (if (dragAccum > 0f) stepPx else -stepPx)
                            }
                        },
                    )
                },
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val rPx = radius.toPx()
                val cyPx = centerY.toPx()
                val cxPx = if (isLeft) 8.dp.toPx() else size.width - 8.dp.toPx()
                val rect = Rect(cxPx - rPx, cyPx - rPx, cxPx + rPx, cyPx + rPx)
                arcPath.reset()
                arcPath.arcTo(
                    rect = rect,
                    startAngleDegrees = if (isLeft) -90f else 90f,
                    sweepAngleDegrees = if (isLeft) 180f else -180f,
                    forceMoveTo = true,
                )
                drawPath(arcPath, color = colors.ringStrong, style = Stroke(width = 1.dp.toPx()))

                val dir = if (isLeft) 1f else -1f
                ticks.forEach { deg ->
                    val rad = deg * PI / 180.0
                    val r1 = when {
                        deg == 0 -> rPx - 8.dp.toPx()
                        deg % 30 == 0 -> rPx - 5.dp.toPx()
                        else -> rPx - 3.dp.toPx()
                    }
                    drawLine(
                        color = if (deg == 0) colors.gilt else colors.ringStrong,
                        start = Offset(
                            cxPx + dir * (cos(rad) * r1).toFloat(),
                            cyPx + (sin(rad) * r1).toFloat(),
                        ),
                        end = Offset(
                            cxPx + dir * (cos(rad) * rPx).toFloat(),
                            cyPx + (sin(rad) * rPx).toFloat(),
                        ),
                        strokeWidth = if (deg == 0) 2.dp.toPx() else 1.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
                drawCircle(
                    color = colors.gilt,
                    radius = 3.2.dp.toPx(),
                    center = Offset(cxPx + dir * rPx, cyPx),
                )
            }

            val currentPos = wheelPos.value
            languages.forEachIndexed { idx, lang ->
                var slot = idx - currentPos
                val half = count / 2f
                while (slot > half) slot -= count
                while (slot < -half) slot += count
                val absSlot = abs(slot)
                if (absSlot > 2.65f) return@forEachIndexed

                val isSelected = absSlot < 0.35f
                val angleDeg = slot * stepDeg
                val rad = angleDeg * PI / 180.0
                val dir = if (isLeft) 1.0 else -1.0
                val cxDp = if (isLeft) 8.0 else 136.0
                val rDp = textRadius.value + (1f - absSlot.coerceIn(0f, 1f)) * 4.0
                val anchorX = cxDp + dir * cos(rad) * rDp
                val anchorY = centerY.value + sin(rad) * rDp
                val labelWidth = 64.0
                val xDp = if (isLeft) anchorX - labelWidth else anchorX

                val smoothAlpha = when {
                    absSlot <= 1f -> 1f - absSlot * 0.38f
                    absSlot <= 2f -> 0.62f - (absSlot - 1f) * 0.34f
                    else -> (0.28f * (1f - ((absSlot - 2f) / 0.65f))).coerceAtLeast(0f)
                }
                val smoothScale = when {
                    absSlot <= 1f -> 1.04f - absSlot * 0.14f
                    else -> (0.90f - (absSlot - 1f) * 0.10f).coerceAtLeast(0.76f)
                }

                Box(
                    modifier = Modifier
                        .offset(x = xDp.dp, y = (anchorY - 14.0).dp)
                        .width(labelWidth.dp)
                        .height(28.dp)
                        .graphicsLayer {
                            rotationZ = (if (isLeft) angleDeg * 0.28 else -angleDeg * 0.28).toFloat()
                            scaleX = smoothScale
                            scaleY = smoothScale
                            alpha = smoothAlpha
                            transformOrigin = TransformOrigin(
                                pivotFractionX = if (isLeft) 1f else 0f,
                                pivotFractionY = 0.5f,
                            )
                        }
                        .clickable { onSelect(lang.code) },
                    contentAlignment = if (isLeft) Alignment.CenterEnd else Alignment.CenterStart,
                ) {
                    Text(
                        text = lang.label,
                        fontFamily = PillFontFamily,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = if (isSelected) 12.sp else 11.sp,
                        color = if (isSelected) colors.ink else colors.inkMuted,
                        textAlign = if (isLeft) TextAlign.End else TextAlign.Start,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
