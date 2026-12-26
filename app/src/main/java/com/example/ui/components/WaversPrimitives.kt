package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.NightlightRound
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.FormFactor
import com.example.domain.SupportTier
import com.example.domain.ThemeMode
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PillFontFamily
import com.example.ui.theme.WaversMotion
import com.example.ui.theme.WaversTheme
import com.example.ui.theme.pressScale

@Composable
fun MicroLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = WaversTheme.colors.inkSubtle,
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
fun PaperCard(
    modifier: Modifier = Modifier,
    contentPadding: Dp = 18.dp,
    borderColor: Color = WaversTheme.colors.ring,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = WaversTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

@Composable
fun PaperInset(
    modifier: Modifier = Modifier,
    contentPadding: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = WaversTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.ring),
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

@Composable
fun CapabilityBadge(tier: SupportTier, modifier: Modifier = Modifier) {
    val colors = WaversTheme.colors
    val (label, bg, fg, icon) = when (tier) {
        SupportTier.UNIVERSAL -> Quad("Universal DSP", colors.sageSoft, colors.sage, Icons.Outlined.CheckCircle)
        SupportTier.BLE_GENERIC -> Quad("BLE Generic", colors.giltSoft, colors.gilt, Icons.Outlined.Radio)
        SupportTier.VENDOR_GATT -> Quad("Vendor GATT", colors.giltSoft, colors.gilt, Icons.Outlined.Memory)
        SupportTier.UNSUPPORTED -> Quad("No BT Register", colors.accentSoft, colors.accent, Icons.Outlined.Lock)
    }
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(12.dp),
        )
        Text(
            text = label.uppercase(),
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 9.5.sp,
            letterSpacing = 0.9.sp,
            color = fg,
            maxLines = 1,
        )
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

/**
 * Clean minimal earbuds-above-charging-case line icon for the top-bar popup trigger.
 */
@Composable
fun EarbudCaseIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp),
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val stroke = Stroke(width = 1.85f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Left earbud peeking above case
        drawRoundRect(
            color = tint,
            topLeft = Offset(7.2f * sx, 3.8f * sy),
            size = Size(3.6f * sx, 4.4f * sy),
            cornerRadius = CornerRadius(1.8f * sx, 1.8f * sy),
            style = stroke,
        )
        drawLine(
            color = tint,
            start = Offset(10.0f * sx, 7.6f * sy),
            end = Offset(10.0f * sx, 11.4f * sy),
            strokeWidth = 1.75f * sx,
            cap = StrokeCap.Round,
        )

        // Right earbud peeking above case
        drawRoundRect(
            color = tint,
            topLeft = Offset(13.2f * sx, 3.8f * sy),
            size = Size(3.6f * sx, 4.4f * sy),
            cornerRadius = CornerRadius(1.8f * sx, 1.8f * sy),
            style = stroke,
        )
        drawLine(
            color = tint,
            start = Offset(14.0f * sx, 7.6f * sy),
            end = Offset(14.0f * sx, 11.4f * sy),
            strokeWidth = 1.75f * sx,
            cap = StrokeCap.Round,
        )

        // Horizontal charging case pill body
        drawRoundRect(
            color = tint,
            topLeft = Offset(4.2f * sx, 11.6f * sy),
            size = Size(15.6f * sx, 8.2f * sy),
            cornerRadius = CornerRadius(4.1f * sx, 4.1f * sy),
            style = stroke,
        )

        // Center latch / LED bar
        drawLine(
            color = tint,
            start = Offset(9.8f * sx, 15.7f * sy),
            end = Offset(14.2f * sx, 15.7f * sy),
            strokeWidth = 1.65f * sx,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun ThemeToggle(
    themeMode: ThemeMode,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = WaversTheme.colors
    val isPaper = themeMode == ThemeMode.PAPER
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .pressScale(interactionSource, pressedScale = 0.90f)
            .size(34.dp)
            .clip(CircleShape)
            .background(colors.surface)
            .border(1.dp, colors.ringStrong, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onToggle,
            )
            .testTag("theme_toggle_button")
            .semantics {
                contentDescription = if (isPaper) "Switch to obsidian dark theme" else "Switch to warm paper theme"
            },
        contentAlignment = Alignment.Center,
    ) {
        // Clipped horizon circle so exiting icon drops DOWN completely before incoming rises UP.
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .clipToBounds(),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = isPaper,
                transitionSpec = {
                    val enterAnim = slideInVertically(
                        animationSpec = tween(
                            durationMillis = WaversMotion.DURATION_BASE,
                            easing = WaversMotion.EditorialEasing,
                        ),
                    ) { it } + fadeIn(
                        animationSpec = tween(durationMillis = WaversMotion.DURATION_FAST),
                    ) + scaleIn(
                        initialScale = 0.55f,
                        animationSpec = WaversMotion.ThemeSpringFloat,
                    )
                    val exitAnim = slideOutVertically(
                        animationSpec = tween(
                            durationMillis = WaversMotion.DURATION_FAST,
                            easing = WaversMotion.EditorialEasing,
                        ),
                    ) { it } + fadeOut(
                        animationSpec = tween(durationMillis = 120),
                    ) + scaleOut(
                        targetScale = 0.55f,
                        animationSpec = tween(durationMillis = 120),
                    )
                    enterAnim togetherWith exitAnim
                },
                label = "theme_horizon",
            ) { paper ->
                Icon(
                    imageVector = if (paper) Icons.Outlined.WbSunny else Icons.Outlined.NightlightRound,
                    contentDescription = null,
                    tint = colors.gilt,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
fun BatteryRing(
    label: String,
    percent: Int?,
    charging: Boolean = false,
    onGlass: Boolean = false,
    size: Dp = 64.dp,
    delayMs: Int = 0,
    modifier: Modifier = Modifier,
) {
    val colors = WaversTheme.colors
    val targetFraction = if (percent == null) 0f else (percent / 100f).coerceIn(0f, 1f)
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val animatedFraction by animateFloatAsState(
        targetValue = if (started) targetFraction else 0f,
        animationSpec = tween(
            durationMillis = 750,
            delayMillis = delayMs,
            easing = WaversMotion.EditorialEasing,
        ),
        label = "battery_sweep",
    )

    val isLow = percent != null && percent <= 20
    val arcColor = when {
        percent == null -> if (onGlass) colors.glassSubtle else colors.ringStrong
        isLow -> if (onGlass) colors.glassAccent else colors.accent
        charging -> if (onGlass) colors.glassSage else colors.sage
        else -> if (onGlass) colors.glassGilt else colors.gilt
    }
    val trackColor = if (onGlass) colors.glassSurfaceHover else colors.ringStrong
    val textColor = if (onGlass) colors.glassInk else colors.ink
    val labelColor = if (onGlass) colors.glassMuted else colors.inkSubtle
    val desc = if (percent == null) {
        "$label battery unavailable"
    } else {
        "$label battery $percent percent${if (charging) ", charging" else ""}"
    }

    Column(
        modifier = modifier.semantics { contentDescription = desc },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = 3.2.dp.toPx()
                val inset = strokePx / 2f
                val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
                if (percent != null) {
                    drawArc(
                        color = arcColor,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedFraction,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (percent == null) "—" else "$percent%",
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = textColor,
                )
                if (charging) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = if (onGlass) colors.glassSage else colors.sage,
                        modifier = Modifier.size(11.dp),
                    )
                }
            }
        }
        Text(
            text = label,
            fontFamily = PillFontFamily,
            fontSize = 11.sp,
            color = labelColor,
            maxLines = 1,
        )
    }
}

@Composable
fun EarbudArt(
    formFactor: FormFactor,
    onGlass: Boolean = false,
    animated: Boolean = true,
    modifier: Modifier = Modifier
        .width(220.dp)
        .height(148.dp),
) {
    val colors = WaversTheme.colors
    val strokeMain = if (onGlass) colors.glassInk else colors.ink
    val strokeSoft = if (onGlass) colors.glassMuted else colors.inkMuted
    val accent = if (onGlass) colors.glassGilt else colors.gilt
    val fillSurface = if (onGlass) colors.glassSurface else colors.surfaceElevated
    val glowColor = if (onGlass) colors.glassGilt.copy(alpha = 0.22f) else colors.giltSoft

    // Only run infinite levitation animations while actively connected (or inside popup) to save GPU/battery.
    val haloScale: Float
    val haloAlpha: Float
    val floatY: Float
    val headsetFloatY: Float
    val leftBudTilt: Float
    val leftBudY: Float
    val rightBudTilt: Float
    val rightBudY: Float
    if (animated) {
        val infinite = rememberInfiniteTransition(label = "earbud_float")
        val hScale by infinite.animateFloat(
            initialValue = 0.95f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "haloScale",
        )
        val hAlpha by infinite.animateFloat(
            initialValue = 0.65f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "haloAlpha",
        )
        val yAnim by infinite.animateFloat(
            initialValue = 0f,
            targetValue = -7f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "floatY",
        )
        val hsYAnim by infinite.animateFloat(
            initialValue = 0f,
            targetValue = -6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "headsetFloatY",
        )
        val lTilt by infinite.animateFloat(
            initialValue = -4f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "leftBudTilt",
        )
        val lY by infinite.animateFloat(
            initialValue = 0f,
            targetValue = -3f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "leftBudY",
        )
        val rTilt by infinite.animateFloat(
            initialValue = 4f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
                initialStartOffset = StartOffset(200),
            ),
            label = "rightBudTilt",
        )
        val rY by infinite.animateFloat(
            initialValue = 0f,
            targetValue = -3f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
                initialStartOffset = StartOffset(200),
            ),
            label = "rightBudY",
        )
        haloScale = hScale
        haloAlpha = hAlpha
        floatY = yAnim
        headsetFloatY = hsYAnim
        leftBudTilt = lTilt
        leftBudY = lY
        rightBudTilt = rTilt
        rightBudY = rY
    } else {
        haloScale = 1f
        haloAlpha = 0.7f
        floatY = 0f
        headsetFloatY = 0f
        leftBudTilt = 0f
        leftBudY = 0f
        rightBudTilt = 0f
        rightBudY = 0f
    }

    val bandPath = remember { Path() }
    val innerBandPath = remember { Path() }
    val leftBudPath = remember { Path() }
    val rightBudPath = remember { Path() }
    val lidPath = remember { Path() }
    val dashHeadset = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 10f)) }
    val dashLid = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 6f)) }

    Canvas(modifier = modifier) {
        val sx = size.width / 240f
        val sy = size.height / 165f

        // Ambient radial gilt halo pulse behind hardware
        scale(scale = haloScale, pivot = Offset(size.width * 0.5f, size.height * 0.52f)) {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor.copy(alpha = glowColor.alpha * haloAlpha), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.52f),
                    radius = size.width * 0.44f,
                ),
                topLeft = Offset(size.width * 0.06f, size.height * 0.08f),
                size = Size(size.width * 0.88f, size.height * 0.84f),
            )
        }

        if (formFactor == FormFactor.HEADSET) {
            translate(top = headsetFloatY * sy) {
                bandPath.reset()
                bandPath.moveTo(52f * sx, 92f * sy)
                bandPath.cubicTo(52f * sx, 44f * sy, 80f * sx, 20f * sy, 120f * sx, 20f * sy)
                bandPath.cubicTo(160f * sx, 20f * sy, 188f * sx, 44f * sy, 188f * sx, 92f * sy)
                drawPath(bandPath, color = strokeMain, style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round))

                innerBandPath.reset()
                innerBandPath.moveTo(64f * sx, 86f * sy)
                innerBandPath.cubicTo(64f * sx, 50f * sy, 87f * sx, 30f * sy, 120f * sx, 30f * sy)
                innerBandPath.cubicTo(153f * sx, 30f * sy, 176f * sx, 50f * sy, 176f * sx, 86f * sy)
                drawPath(
                    innerBandPath,
                    color = strokeSoft,
                    style = Stroke(width = 1.2.dp.toPx(), pathEffect = dashHeadset),
                )

                // Ear cups
                drawRoundRect(
                    color = fillSurface,
                    topLeft = Offset(38f * sx, 82f * sy),
                    size = Size(30f * sx, 52f * sy),
                    cornerRadius = CornerRadius(15f * sx, 15f * sy),
                )
                drawRoundRect(
                    color = strokeMain,
                    topLeft = Offset(38f * sx, 82f * sy),
                    size = Size(30f * sx, 52f * sy),
                    cornerRadius = CornerRadius(15f * sx, 15f * sy),
                    style = Stroke(width = 2.2.dp.toPx()),
                )
                drawRoundRect(
                    color = fillSurface,
                    topLeft = Offset(172f * sx, 82f * sy),
                    size = Size(30f * sx, 52f * sy),
                    cornerRadius = CornerRadius(15f * sx, 15f * sy),
                )
                drawRoundRect(
                    color = strokeMain,
                    topLeft = Offset(172f * sx, 82f * sy),
                    size = Size(30f * sx, 52f * sy),
                    cornerRadius = CornerRadius(15f * sx, 15f * sy),
                    style = Stroke(width = 2.2.dp.toPx()),
                )
                drawCircle(accent, radius = 4.4f * sx, center = Offset(53f * sx, 108f * sy), style = Stroke(width = 1.8.dp.toPx()))
                drawCircle(accent, radius = 4.4f * sx, center = Offset(187f * sx, 108f * sy), style = Stroke(width = 1.8.dp.toPx()))
            }
            drawOval(
                color = glowColor,
                topLeft = Offset(66f * sx, 146f * sy),
                size = Size(108f * sx, 8f * sy),
            )
            return@Canvas
        }

        // Main levitation transform for earbuds
        translate(top = floatY * sy) {
            // Sculpted Left Earbud (independent sway)
            translate(top = leftBudY * sy) {
                rotate(degrees = leftBudTilt, pivot = Offset(72f * sx, 58f * sy)) {
                    leftBudPath.reset()
                    leftBudPath.moveTo(52f * sx, 44f * sy)
                    leftBudPath.cubicTo(52f * sx, 30f * sy, 64f * sx, 22f * sy, 77f * sx, 24f * sy)
                    leftBudPath.cubicTo(86f * sx, 25f * sy, 93f * sx, 33f * sy, 92f * sx, 43f * sy)
                    leftBudPath.cubicTo(91f * sx, 51f * sy, 86f * sx, 56f * sy, 80f * sx, 57f * sy)
                    leftBudPath.lineTo(78f * sx, 96f * sy)
                    leftBudPath.cubicTo(78f * sx, 100f * sy, 75f * sx, 102f * sy, 72f * sx, 102f * sy)
                    leftBudPath.cubicTo(68f * sx, 102f * sy, 66f * sx, 100f * sy, 66f * sx, 96f * sy)
                    leftBudPath.lineTo(66f * sx, 58f * sy)
                    leftBudPath.cubicTo(58f * sx, 57f * sy, 52f * sx, 52f * sy, 52f * sx, 44f * sy)
                    leftBudPath.close()
                    drawPath(leftBudPath, color = fillSurface)
                    drawPath(
                        leftBudPath,
                        color = strokeMain,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                    drawCircle(accent, radius = 4.2f * sx, center = Offset(62f * sx, 42f * sy), style = Stroke(width = 1.6.dp.toPx()))
                    drawLine(strokeSoft, Offset(72f * sx, 68f * sy), Offset(72f * sx, 85f * sy), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
                }
            }

            // Sculpted Right Earbud (0.2s phase offset)
            translate(top = rightBudY * sy) {
                rotate(degrees = rightBudTilt, pivot = Offset(168f * sx, 58f * sy)) {
                    rightBudPath.reset()
                    rightBudPath.moveTo(188f * sx, 44f * sy)
                    rightBudPath.cubicTo(188f * sx, 30f * sy, 176f * sx, 22f * sy, 163f * sx, 24f * sy)
                    rightBudPath.cubicTo(154f * sx, 25f * sy, 147f * sx, 33f * sy, 148f * sx, 43f * sy)
                    rightBudPath.cubicTo(149f * sx, 51f * sy, 154f * sx, 56f * sy, 160f * sx, 57f * sy)
                    rightBudPath.lineTo(162f * sx, 96f * sy)
                    rightBudPath.cubicTo(162f * sx, 100f * sy, 165f * sx, 102f * sy, 168f * sx, 102f * sy)
                    rightBudPath.cubicTo(172f * sx, 102f * sy, 174f * sx, 100f * sy, 174f * sx, 96f * sy)
                    rightBudPath.lineTo(174f * sx, 58f * sy)
                    rightBudPath.cubicTo(182f * sx, 57f * sy, 188f * sx, 52f * sy, 188f * sx, 44f * sy)
                    rightBudPath.close()
                    drawPath(rightBudPath, color = fillSurface)
                    drawPath(
                        rightBudPath,
                        color = strokeMain,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                    drawCircle(accent, radius = 4.2f * sx, center = Offset(178f * sx, 42f * sy), style = Stroke(width = 1.6.dp.toPx()))
                    drawLine(strokeSoft, Offset(168f * sx, 68f * sy), Offset(168f * sx, 85f * sy), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
                }
            }
        }

        // Open Charging Case
        drawRoundRect(
            color = fillSurface,
            topLeft = Offset(75f * sx, 108f * sy),
            size = Size(90f * sx, 42f * sy),
            cornerRadius = CornerRadius(20f * sx, 20f * sy),
        )
        drawRoundRect(
            color = strokeMain,
            topLeft = Offset(75f * sx, 108f * sy),
            size = Size(90f * sx, 42f * sy),
            cornerRadius = CornerRadius(20f * sx, 20f * sy),
            style = Stroke(width = 2.dp.toPx()),
        )
        lidPath.reset()
        lidPath.moveTo(88f * sx, 108f * sy)
        lidPath.cubicTo(88f * sx, 92f * sy, 98f * sx, 85f * sy, 112f * sx, 85f * sy)
        lidPath.lineTo(128f * sx, 85f * sy)
        lidPath.cubicTo(142f * sx, 85f * sy, 152f * sx, 92f * sy, 152f * sx, 108f * sy)
        drawPath(
            lidPath,
            color = strokeSoft,
            style = Stroke(width = 1.4.dp.toPx(), pathEffect = dashLid),
        )
        drawLine(strokeSoft, Offset(106f * sx, 115f * sy), Offset(134f * sx, 115f * sy), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(accent, radius = 2.8f * sx, center = Offset(120f * sx, 131f * sy))
        drawOval(
            color = glowColor,
            topLeft = Offset(74f * sx, 153f * sy),
            size = Size(92f * sx, 7f * sy),
        )
    }
}
