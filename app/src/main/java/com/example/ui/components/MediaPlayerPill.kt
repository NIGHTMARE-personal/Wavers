package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.MediaPlaybackState
import com.example.ui.theme.PillFontFamily
import com.example.ui.theme.SansFontFamily
import com.example.ui.theme.WaversTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Sleek pill-shaped universal media player controller matching the user's reference screenshot:
 * - Left: circular playback progress ring wrapping live album art (or music icon)
 * - Center: real live track title & artist/app subtitle (works for all apps & websites)
 * - Right: Previous, rotating shallow-scalloped Play/Pause badge, and Next controls
 */
@Composable
fun MediaPlayerPill(
    playback: MediaPlaybackState,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onRequestTrackSync: () -> Unit,
    onGlass: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = WaversTheme.colors
    val containerBg = if (onGlass) colors.glassSurface else colors.surfaceElevated
    val containerBorder = if (onGlass) colors.glassBorder else colors.ringStrong
    val titleColor = if (onGlass) colors.glassInk else colors.ink
    val subColor = if (onGlass) colors.glassMuted else colors.inkMuted
    val ringAccent = if (onGlass) colors.glassGilt else colors.gilt
    val ringTrack = if (onGlass) colors.glassSurfaceHover else colors.ringStrong
    val badgeBg = if (onGlass) colors.glassGilt else colors.ink
    val badgeIcon = if (onGlass) colors.glassCtaInk else colors.inkInverse
    val controlIcon = if (onGlass) colors.glassInk else colors.ink

    val titleText = when {
        playback.title.isNotBlank() -> playback.title
        playback.isPlaying -> stringResource(R.string.media_playing_audio)
        playback.hasListenerAccess -> stringResource(R.string.media_nothing_playing)
        else -> stringResource(R.string.media_controls_ready)
    }
    val subtitleText = when {
        playback.artist.isNotBlank() -> playback.artist
        playback.hasListenerAccess -> stringResource(R.string.media_play_any_source)
        else -> stringResource(R.string.media_tap_sync_title)
    }

    val artBitmap = remember(playback.albumArt) {
        playback.albumArt?.asImageBitmap()
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(CircleShape)
            .background(containerBg)
            .border(1.dp, containerBorder, CircleShape)
            .padding(start = 10.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Circular Album Art + Live Progress Ring
        Box(
            modifier = Modifier.size(48.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 2.8.dp.toPx()
                val inset = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(
                    color = ringTrack,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
                val sweep = when {
                    playback.durationMs > 0L -> 360f * playback.progress
                    playback.isPlaying -> 110f
                    else -> 0f
                }
                if (sweep > 0f) {
                    drawArc(
                        color = ringAccent,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (onGlass) colors.glassBgDeep else colors.surface),
                contentAlignment = Alignment.Center,
            ) {
                if (artBitmap != null) {
                    Image(
                        bitmap = artBitmap,
                        contentDescription = stringResource(R.string.cd_album_art),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = ringAccent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        // Track Title + Subtitle (tappable to enable Notification Listener metadata sync when off)
        Column(
            modifier = Modifier
                .weight(1f)
                .clickable(enabled = !playback.hasListenerAccess, onClick = onRequestTrackSync),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = titleText,
                fontFamily = PillFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitleText,
                fontFamily = SansFontFamily,
                fontSize = 11.5.sp,
                color = subColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Transport Controls: Previous, Rotating Scalloped Play/Pause, Next
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            val prevCd = stringResource(R.string.cd_previous_track)
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onPrevious)
                    .testTag("media_prev_button")
                    .semantics { contentDescription = prevCd },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = null,
                    tint = controlIcon,
                    modifier = Modifier.size(21.dp),
                )
            }

            ScallopedPlayPauseButton(
                isPlaying = playback.isPlaying,
                badgeColor = badgeBg,
                iconColor = badgeIcon,
                onClick = onPlayPause,
            )

            val nextCd = stringResource(R.string.cd_next_track)
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onNext)
                    .testTag("media_next_button")
                    .semantics { contentDescription = nextCd },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = null,
                    tint = controlIcon,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
    }
}

@Composable
private fun ScallopedPlayPauseButton(
    isPlaying: Boolean,
    badgeColor: Color,
    iconColor: Color,
    onClick: () -> Unit,
) {
    // Rotate smoothly only while playing, holding the exact angle cleanly when paused.
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            val start = rotation.value % 360f
            rotation.snapTo(start)
            rotation.animateTo(
                targetValue = start + 360f,
                animationSpec = tween(durationMillis = 11000, easing = LinearEasing),
            )
        }
    }

    val playPauseCd = stringResource(if (isPlaying) R.string.cd_pause_playback else R.string.cd_play_playback)
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("media_play_pause_button")
            .semantics { contentDescription = playPauseCd },
        contentAlignment = Alignment.Center,
    ) {
        // Rotating shallow, smooth rounded cookie/scallop badge (path cached once, rotated on GPU)
        Box(
            modifier = Modifier
                .size(44.dp)
                .graphicsLayer { rotationZ = rotation.value }
                .drawWithCache {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val baseR = size.minDimension * 0.455f
                    val lobeAmp = size.minDimension * 0.036f
                    val lobes = 10
                    val steps = 120
                    val path = Path()
                    for (i in 0..steps) {
                        val angle = (i.toFloat() / steps) * (2.0 * PI)
                        val r = baseR + lobeAmp * cos(lobes * angle).toFloat()
                        val x = cx + (r * cos(angle)).toFloat()
                        val y = cy + (r * sin(angle)).toFloat()
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    path.close()
                    onDrawBehind {
                        drawPath(path = path, color = badgeColor)
                    }
                },
        )

        // Stationary upright glyph inside the spinning scalloped badge
        if (isPlaying) {
            Canvas(modifier = Modifier.size(16.dp)) {
                val strokeWidth = 1.8.dp.toPx()
                val barW = size.width * 0.28f
                val barH = size.height * 0.78f
                val topY = (size.height - barH) / 2f
                val gap = size.width * 0.24f
                val leftX = (size.width - (barW * 2f + gap)) / 2f
                val rightX = leftX + barW + gap
                val corner = CornerRadius(1.2.dp.toPx(), 1.2.dp.toPx())
                drawRoundRect(
                    color = iconColor,
                    topLeft = Offset(leftX, topY),
                    size = Size(barW, barH),
                    cornerRadius = corner,
                    style = Stroke(width = strokeWidth),
                )
                drawRoundRect(
                    color = iconColor,
                    topLeft = Offset(rightX, topY),
                    size = Size(barW, barH),
                    cornerRadius = corner,
                    style = Stroke(width = strokeWidth),
                )
            }
        } else {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
