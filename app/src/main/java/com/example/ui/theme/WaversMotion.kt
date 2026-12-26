package com.example.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.sqrt

/**
 * Shared editorial motion tokens and spring specs matching Wavers' 60fps tactile choreography.
 * Android's system animator duration scale automatically scales Compose animations for reduced motion.
 */
object WaversMotion {
    const val DURATION_FAST = 140
    const val DURATION_BASE = 240
    const val DURATION_SLOW = 420

    val EditorialEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    private fun tunedSpring(stiffness: Float, damping: Float, mass: Float = 1f): SpringSpec<Float> =
        spring(
            dampingRatio = (damping / (2f * sqrt(stiffness * mass))).coerceIn(0.4f, 1f),
            stiffness = stiffness,
        )

    // Popup obsidian glass card: stiffness 320, damping 28, mass 0.85
    val PopupSpringFloat: SpringSpec<Float> = tunedSpring(320f, 28f, 0.85f)

    // Theme toggle horizon drop/rise: stiffness 360, damping 22, mass 0.7
    val ThemeSpringFloat: SpringSpec<Float> = tunedSpring(360f, 22f, 0.7f)

    // Presets overlay zoom: stiffness 310, damping 28, mass 0.85
    val PresetsSpringFloat: SpringSpec<Float> = tunedSpring(310f, 28f, 0.85f)

    // Presets staggered pill pop: stiffness 340, damping 26
    val PresetPillSpringFloat: SpringSpec<Float> = tunedSpring(340f, 26f)

    // 10-band EQ spline curve morph: stiffness 220, damping 28
    val EqCurveSpringFloat: SpringSpec<Float> = tunedSpring(220f, 28f)

    // EQ node radius: stiffness 280, damping 26
    val EqNodeSpringFloat: SpringSpec<Float> = tunedSpring(280f, 26f)

    // Floating nav sliding active pill: stiffness 380, damping 32
    val NavPillDampingRatio: Float = (32f / (2f * sqrt(380f))).coerceIn(0.4f, 1f)
    const val NAV_PILL_STIFFNESS: Float = 380f

    // Half-circle rotary language dialer: stiffness 320, damping 28
    val DialerSpringFloat: SpringSpec<Float> = tunedSpring(320f, 28f)

    // Auto balancer dB bars: stiffness 200, damping 24
    val BalanceBarSpringFloat: SpringSpec<Float> = tunedSpring(200f, 24f)

    // Press feedback curve
    val PressTween = tween<Float>(durationMillis = DURATION_FAST, easing = EditorialEasing)
}

@Composable
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.95f,
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = WaversMotion.PressTween,
        label = "press_scale",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
