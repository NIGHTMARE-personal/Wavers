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
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.diagnostics.CrashLogEntry
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.EditorialFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PillFontFamily
import com.example.ui.theme.SansFontFamily
import com.example.ui.theme.WaversTheme

/**
 * In-app Settings, About & Help, Privacy Policy & Data Safety, and On-Device Crash Diagnostics.
 * Accessed exclusively by tapping the Wavers logo/wordmark in the header (no extra icon added).
 */
@Composable
fun SettingsSheet(
    open: Boolean,
    status: SetupPermissionStatus,
    crashLogs: List<CrashLogEntry>,
    onClose: () -> Unit,
    onOpenFirstRunSetup: () -> Unit,
    onOpenPrivacyUrl: () -> Unit,
    onShareDiagnostics: () -> Unit,
    onCopyDiagnostics: () -> Unit,
    onClearCrashLogs: () -> Unit,
    onResetAllData: () -> Unit,
) {
    val colors = WaversTheme.colors
    var expandedCrashFile by remember { mutableStateOf<String?>(null) }
    var confirmResetOpen by remember { mutableStateOf(false) }

    if (open) {
        BackHandler(onBack = onClose)
    }

    if (confirmResetOpen) {
        AlertDialog(
            onDismissRequest = { confirmResetOpen = false },
            containerColor = colors.surfaceElevated,
            titleContentColor = colors.ink,
            textContentColor = colors.inkMuted,
            title = {
                Text(
                    text = stringResource(R.string.settings_reset_confirm_title),
                    fontFamily = DisplayFontFamily,
                    fontSize = 24.sp,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.settings_reset_confirm_body),
                    fontFamily = SansFontFamily,
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmResetOpen = false
                        onResetAllData()
                    },
                    modifier = Modifier.testTag("confirm_reset_data_button"),
                ) {
                    Text(
                        text = stringResource(R.string.settings_reset_confirm_btn),
                        color = colors.accent,
                        fontFamily = PillFontFamily,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmResetOpen = false }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = colors.inkMuted,
                        fontFamily = PillFontFamily,
                    )
                }
            },
        )
    }

    AnimatedVisibility(
        visible = open,
        enter = fadeIn() + scaleIn(initialScale = 0.94f),
        exit = fadeOut() + scaleOut(targetScale = 0.96f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.paper)
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    MicroLabel(text = stringResource(R.string.settings_eyebrow))
                    Text(
                        text = stringResource(R.string.settings_title),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 34.sp,
                        lineHeight = 36.sp,
                        color = colors.ink,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    Text(
                        text = stringResource(R.string.settings_subtitle),
                        fontFamily = EditorialFontFamily,
                        fontStyle = FontStyle.Italic,
                        fontSize = 12.5.sp,
                        color = colors.inkMuted,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_settings_sheet"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .border(1.dp, colors.ringStrong, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = colors.ink,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            HorizontalDivider(color = colors.ring, thickness = 1.dp)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Permissions & Setup Summary
                PaperCard(contentPadding = 16.dp) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Security,
                            contentDescription = null,
                            tint = colors.gilt,
                            modifier = Modifier.size(15.dp),
                        )
                        MicroLabel(text = stringResource(R.string.settings_section_permissions))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    val items = listOf(
                        stringResource(R.string.setup_bt_title) to status.bluetoothGranted,
                        stringResource(R.string.setup_notif_title) to status.notificationsGranted,
                        stringResource(R.string.setup_media_title) to status.mediaListenerGranted,
                        stringResource(R.string.setup_overlay_title) to status.overlayGranted,
                        stringResource(R.string.setup_mic_title) to status.micGranted,
                        stringResource(R.string.setup_battery_title) to status.batteryUnrestricted,
                    )
                    items.forEachIndexed { idx, (label, ok) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = label,
                                fontFamily = SansFontFamily,
                                fontSize = 12.5.sp,
                                color = colors.ink,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (ok) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = colors.sage,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                                Text(
                                    text = if (ok) stringResource(R.string.setup_status_ready) else stringResource(R.string.setup_status_optional),
                                    fontFamily = MonoFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (ok) colors.sage else colors.inkSubtle,
                                )
                            }
                        }
                        if (idx < items.lastIndex) {
                            HorizontalDivider(color = colors.ring, thickness = 1.dp)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(CircleShape)
                            .background(colors.ink)
                            .clickable(onClick = onOpenFirstRunSetup)
                            .testTag("settings_open_setup_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.settings_replay_setup),
                            fontFamily = PillFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = colors.inkInverse,
                        )
                    }
                }

                // Privacy & Data Safety Disclosure
                PaperCard(contentPadding = 16.dp) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PrivacyTip,
                            contentDescription = null,
                            tint = colors.gilt,
                            modifier = Modifier.size(15.dp),
                        )
                        MicroLabel(text = stringResource(R.string.settings_section_privacy))
                    }
                    Text(
                        text = stringResource(R.string.settings_privacy_body),
                        fontFamily = SansFontFamily,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = colors.inkMuted,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(CircleShape)
                            .border(1.dp, colors.ringStrong, CircleShape)
                            .clickable(onClick = onOpenPrivacyUrl)
                            .testTag("settings_privacy_url_button")
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.settings_open_privacy_url),
                            fontFamily = PillFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                            color = colors.ink,
                        )
                    }
                }

                // Honest Feature Guide & Limits
                PaperCard(contentPadding = 16.dp) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = colors.gilt,
                            modifier = Modifier.size(15.dp),
                        )
                        MicroLabel(text = stringResource(R.string.settings_section_help))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.settings_help_live_translate),
                        fontFamily = SansFontFamily,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = colors.inkMuted,
                    )
                    HorizontalDivider(color = colors.ring, thickness = 1.dp, modifier = Modifier.padding(vertical = 8.dp))
                    Text(
                        text = stringResource(R.string.settings_help_eq),
                        fontFamily = SansFontFamily,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = colors.inkMuted,
                    )
                    HorizontalDivider(color = colors.ring, thickness = 1.dp, modifier = Modifier.padding(vertical = 8.dp))
                    Text(
                        text = stringResource(R.string.settings_help_anc),
                        fontFamily = SansFontFamily,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = colors.inkMuted,
                    )
                }

                // On-Device Crash Reports & Diagnostics
                PaperCard(contentPadding = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.BugReport,
                                contentDescription = null,
                                tint = colors.gilt,
                                modifier = Modifier.size(15.dp),
                            )
                            MicroLabel(text = stringResource(R.string.settings_section_crashes))
                        }
                        if (crashLogs.isNotEmpty()) {
                            Text(
                                text = "${crashLogs.size}",
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                color = colors.accent,
                            )
                        }
                    }

                    Text(
                        text = if (crashLogs.isEmpty()) {
                            stringResource(R.string.settings_crashes_empty)
                        } else {
                            stringResource(R.string.settings_crashes_count_fmt, crashLogs.size)
                        },
                        fontFamily = SansFontFamily,
                        fontSize = 12.sp,
                        color = colors.inkMuted,
                        modifier = Modifier.padding(top = 6.dp),
                    )

                    crashLogs.forEach { entry ->
                        Spacer(modifier = Modifier.height(8.dp))
                        val isExpanded = expandedCrashFile == entry.fileName
                        PaperInset(
                            contentPadding = 10.dp,
                            modifier = Modifier.clickable {
                                expandedCrashFile = if (isExpanded) null else entry.fileName
                            },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = entry.summary,
                                    fontFamily = MonoFontFamily,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                )
                                Text(
                                    text = entry.timestampLabel,
                                    fontFamily = MonoFontFamily,
                                    fontSize = 9.5.sp,
                                    color = colors.inkSubtle,
                                )
                            }
                            if (isExpanded) {
                                Text(
                                    text = entry.content.take(1200),
                                    fontFamily = MonoFontFamily,
                                    fontSize = 9.5.sp,
                                    lineHeight = 13.sp,
                                    color = colors.inkMuted,
                                    modifier = Modifier.padding(top = 6.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(CircleShape)
                                .background(colors.surface)
                                .border(1.dp, colors.ringStrong, CircleShape)
                                .clickable(onClick = onShareDiagnostics)
                                .testTag("settings_share_diagnostics_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, tint = colors.ink, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.size(5.dp))
                            Text(
                                text = stringResource(R.string.settings_share_diagnostics),
                                fontFamily = PillFontFamily,
                                fontSize = 11.sp,
                                color = colors.ink,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .height(40.dp)
                                .clip(CircleShape)
                                .background(colors.surface)
                                .border(1.dp, colors.ringStrong, CircleShape)
                                .clickable(onClick = onCopyDiagnostics)
                                .testTag("settings_copy_diagnostics_button")
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, tint = colors.ink, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(
                                text = stringResource(R.string.action_copy),
                                fontFamily = PillFontFamily,
                                fontSize = 11.sp,
                                color = colors.ink,
                            )
                        }
                        if (crashLogs.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(colors.surface)
                                    .border(1.dp, colors.ringStrong, CircleShape)
                                    .clickable(onClick = onClearCrashLogs)
                                    .testTag("settings_clear_logs_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(R.string.settings_clear_logs),
                                    tint = colors.accent,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                // App Info & Reset
                PaperCard(contentPadding = 16.dp) {
                    MicroLabel(text = stringResource(R.string.settings_section_app))
                    Text(
                        text = stringResource(
                            R.string.settings_version_fmt,
                            BuildConfig.VERSION_NAME,
                            BuildConfig.VERSION_CODE,
                        ),
                        fontFamily = MonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ink,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(CircleShape)
                            .border(1.dp, colors.accent.copy(alpha = 0.55f), CircleShape)
                            .clickable { confirmResetOpen = true }
                            .testTag("settings_reset_all_button")
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.settings_reset_all),
                            fontFamily = PillFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                            color = colors.accent,
                        )
                    }
                }
            }
        }
    }
}
