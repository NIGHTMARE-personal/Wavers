package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.AppTab
import com.example.ui.theme.PillFontFamily
import com.example.ui.theme.WaversMotion
import com.example.ui.theme.WaversTheme
import com.example.ui.theme.pressScale

@Composable
fun FloatingNav(
    activeTab: AppTab,
    onChangeTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = WaversTheme.colors
    val tabs = AppTab.entries
    val activeIndex = tabs.indexOf(activeTab).coerceAtLeast(0)
    val density = LocalDensity.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .shadow(
                    elevation = 20.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.45f),
                    spotColor = Color.Black.copy(alpha = 0.45f),
                )
                .clip(CircleShape)
                .background(colors.glassBg)
                .border(1.dp, colors.glassBorder, CircleShape)
                .padding(6.dp),
        ) {
            val slotWidth = maxWidth / tabs.size
            val slotWidthPx = with(density) { slotWidth.toPx() }
            val indicatorOffsetPx by animateFloatAsState(
                targetValue = slotWidthPx * activeIndex,
                animationSpec = spring(
                    dampingRatio = WaversMotion.NavPillDampingRatio,
                    stiffness = WaversMotion.NAV_PILL_STIFFNESS,
                ),
                label = "nav_active_pill_tx",
            )

            // GPU-only translationX (zero layout/measure passes during slide!)
            Box(
                modifier = Modifier
                    .width(slotWidth)
                    .height(50.dp)
                    .graphicsLayer { translationX = indicatorOffsetPx }
                    .clip(CircleShape)
                    .background(colors.glassSurfaceHover)
                    .border(1.dp, colors.glassBorder, CircleShape),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val isActive = tab == activeTab
                    val interactionSource = remember { MutableInteractionSource() }
                    val icon = when (tab) {
                        AppTab.STUDIO -> Icons.Outlined.Headphones
                        AppTab.TUNER -> Icons.Outlined.Equalizer
                        AppTab.CONTROL -> Icons.Outlined.Tune
                        AppTab.BALANCE -> Icons.Outlined.Balance
                        AppTab.TRANSLATE -> Icons.Outlined.Translate
                    }
                    val contentColor by animateColorAsState(
                        targetValue = if (isActive) colors.glassInk else colors.glassMuted,
                        animationSpec = tween(WaversMotion.DURATION_FAST, easing = WaversMotion.EditorialEasing),
                        label = "nav_color",
                    )
                    val labelText = stringResource(
                        when (tab) {
                            AppTab.STUDIO -> R.string.nav_studio
                            AppTab.TUNER -> R.string.nav_tuner
                            AppTab.CONTROL -> R.string.nav_control
                            AppTab.BALANCE -> R.string.nav_balance
                            AppTab.TRANSLATE -> R.string.nav_translate
                        },
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .pressScale(interactionSource, pressedScale = 0.94f)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(color = colors.glassInk.copy(alpha = 0.14f)),
                                onClick = { onChangeTab(tab) },
                            )
                            .testTag("nav_tab_${tab.route}")
                            .semantics { selected = isActive },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = labelText,
                            tint = contentColor,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = labelText,
                            fontFamily = PillFontFamily,
                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = 9.5.sp,
                            lineHeight = 10.sp,
                            color = contentColor,
                            maxLines = 1,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .size(3.5.dp)
                                .clip(CircleShape)
                                .background(if (isActive) colors.glassGilt else Color.Transparent),
                        )
                    }
                }
            }
        }
    }
}
