package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.EditorialFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PillFontFamily
import com.example.ui.theme.SansFontFamily
import com.example.ui.theme.WaversTheme

data class SetupPermissionStatus(
    val bluetoothGranted: Boolean,
    val notificationsGranted: Boolean,
    val mediaListenerGranted: Boolean,
    val overlayGranted: Boolean,
    val micGranted: Boolean,
    val batteryUnrestricted: Boolean,
)

/**
 * One-time optional onboarding checklist with prominent Play-policy disclosures before each
 * Android permission or special-access screen. Persisted so it only auto-opens once.
 */
@Composable
fun FirstRunSetupDialog(
    open: Boolean,
    status: SetupPermissionStatus,
    onRequestBluetooth: () -> Unit,
    onRequestNotifications: () -> Unit,
    onOpenMediaListener: () -> Unit,
    onOpenOverlay: () -> Unit,
    onRequestMic: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onComplete: () -> Unit,
) {
    val colors = WaversTheme.colors
    if (open) {
        BackHandler(onBack = onComplete)
    }

    AnimatedVisibility(
        visible = open,
        enter = fadeIn() + scaleIn(initialScale = 0.96f),
        exit = fadeOut() + scaleOut(targetScale = 0.96f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.paper)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(top = 20.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column {
                    MicroLabel(text = stringResource(R.string.setup_eyebrow))
                    Text(
                        text = stringResource(R.string.setup_title),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 36.sp,
                        lineHeight = 38.sp,
                        color = colors.ink,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Text(
                        text = stringResource(R.string.setup_subtitle),
                        fontFamily = EditorialFontFamily,
                        fontStyle = FontStyle.Italic,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = colors.inkMuted,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }

                PaperCard(contentPadding = 14.dp) {
                    SetupRow(
                        icon = Icons.Outlined.Bluetooth,
                        title = stringResource(R.string.setup_bt_title),
                        description = stringResource(R.string.setup_bt_desc),
                        granted = status.bluetoothGranted,
                        onAction = onRequestBluetooth,
                        testTag = "setup_bt_action",
                    )
                    HorizontalDivider(color = colors.ring, thickness = 1.dp, modifier = Modifier.padding(vertical = 10.dp))
                    SetupRow(
                        icon = Icons.Outlined.Notifications,
                        title = stringResource(R.string.setup_notif_title),
                        description = stringResource(R.string.setup_notif_desc),
                        granted = status.notificationsGranted,
                        onAction = onRequestNotifications,
                        testTag = "setup_notif_action",
                    )
                    HorizontalDivider(color = colors.ring, thickness = 1.dp, modifier = Modifier.padding(vertical = 10.dp))
                    SetupRow(
                        icon = Icons.Outlined.MusicNote,
                        title = stringResource(R.string.setup_media_title),
                        description = stringResource(R.string.setup_media_desc),
                        granted = status.mediaListenerGranted,
                        onAction = onOpenMediaListener,
                        testTag = "setup_media_action",
                    )
                    HorizontalDivider(color = colors.ring, thickness = 1.dp, modifier = Modifier.padding(vertical = 10.dp))
                    SetupRow(
                        icon = Icons.Outlined.Layers,
                        title = stringResource(R.string.setup_overlay_title),
                        description = stringResource(R.string.setup_overlay_desc),
                        granted = status.overlayGranted,
                        onAction = onOpenOverlay,
                        testTag = "setup_overlay_action",
                    )
                    HorizontalDivider(color = colors.ring, thickness = 1.dp, modifier = Modifier.padding(vertical = 10.dp))
                    SetupRow(
                        icon = Icons.Outlined.Mic,
                        title = stringResource(R.string.setup_mic_title),
                        description = stringResource(R.string.setup_mic_desc),
                        granted = status.micGranted,
                        onAction = onRequestMic,
                        testTag = "setup_mic_action",
                    )
                    HorizontalDivider(color = colors.ring, thickness = 1.dp, modifier = Modifier.padding(vertical = 10.dp))
                    SetupRow(
                        icon = Icons.Outlined.BatterySaver,
                        title = stringResource(R.string.setup_battery_title),
                        description = stringResource(R.string.setup_battery_desc),
                        granted = status.batteryUnrestricted,
                        onAction = onOpenBatterySettings,
                        testTag = "setup_battery_action",
                    )
                }
            }

            HorizontalDivider(color = colors.ring, thickness = 1.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .border(1.dp, colors.ringStrong, CircleShape)
                        .clickable(onClick = onComplete)
                        .testTag("setup_skip_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.action_skip),
                        fontFamily = PillFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = colors.inkMuted,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(colors.ink)
                        .clickable(onClick = onComplete)
                        .testTag("setup_finish_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.setup_finish),
                        fontFamily = PillFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = colors.inkInverse,
                    )
                }
            }
        }
    }
}

@Composable
private fun SetupRow(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    onAction: () -> Unit,
    testTag: String,
) {
    val colors = WaversTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (granted) colors.sageSoft else colors.surface),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (granted) Icons.Outlined.CheckCircle else icon,
                contentDescription = null,
                tint = if (granted) colors.sage else colors.gilt,
                modifier = Modifier.size(17.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    fontFamily = PillFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                    color = colors.ink,
                )
                if (granted) {
                    Text(
                        text = stringResource(R.string.setup_status_ready),
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp,
                        color = colors.sage,
                    )
                }
            }
            Text(
                text = description,
                fontFamily = SansFontFamily,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = colors.inkMuted,
                modifier = Modifier.padding(top = 3.dp),
            )
            if (!granted) {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(CircleShape)
                        .background(colors.ink)
                        .clickable(onClick = onAction)
                        .testTag(testTag)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.action_allow),
                        fontFamily = PillFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        color = colors.inkInverse,
                    )
                }
            }
        }
    }
}
