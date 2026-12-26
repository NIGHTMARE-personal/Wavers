package com.example.audio

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R

private const val MEDIA_PREFS = "wavers_media_notif_prefs"
private const val KEY_MEDIA_NOTIF_ENABLED = "media_notification_enabled"
private const val KEY_HEARING_ALERTS_ENABLED = "hearing_alerts_enabled"
private const val KEY_HEARING_LIMIT_MIN = "hearing_limit_minutes"
private const val MEDIA_CHANNEL_ID = "wavers_media_controller"
private const val HEARING_CHANNEL_ID = "wavers_hearing_alerts"
private const val MEDIA_NOTIFICATION_ID = 4110
private const val HEARING_NOTIFICATION_ID = 4111

/**
 * Notification-shade universal media controller & safe-listening alert manager.
 * Uses standard NotificationCompat actions so zero extra androidx.media dependency is needed.
 */
object WaversMediaNotificationController {
    const val ACTION_PREV = "com.example.wavers.ACTION_MEDIA_PREV"
    const val ACTION_PLAY_PAUSE = "com.example.wavers.ACTION_MEDIA_PLAY_PAUSE"
    const val ACTION_NEXT = "com.example.wavers.ACTION_MEDIA_NEXT"
    const val ACTION_CYCLE_PRESET = "com.example.wavers.ACTION_CYCLE_PRESET"

    private var lastHearingAlertMs: Long = 0L

    fun isMediaNotificationEnabled(context: Context): Boolean =
        context.getSharedPreferences(MEDIA_PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_MEDIA_NOTIF_ENABLED, false)

    fun setMediaNotificationEnabled(
        context: Context,
        enabled: Boolean,
        playback: MediaPlaybackState,
        presetName: String,
    ) {
        val appCtx = context.applicationContext
        appCtx.getSharedPreferences(MEDIA_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_MEDIA_NOTIF_ENABLED, enabled)
            .apply()
        if (enabled) {
            showOrUpdate(appCtx, playback, presetName)
        } else {
            val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(MEDIA_NOTIFICATION_ID)
        }
    }

    fun isHearingAlertsEnabled(context: Context): Boolean =
        context.getSharedPreferences(MEDIA_PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_HEARING_ALERTS_ENABLED, true)

    fun setHearingAlertsEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(MEDIA_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_HEARING_ALERTS_ENABLED, enabled)
            .apply()
    }

    fun getHearingLimitMinutes(context: Context): Int =
        context.getSharedPreferences(MEDIA_PREFS, Context.MODE_PRIVATE)
            .getInt(KEY_HEARING_LIMIT_MIN, 60)

    fun setHearingLimitMinutes(context: Context, minutes: Int) {
        context.getSharedPreferences(MEDIA_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_HEARING_LIMIT_MIN, minutes.coerceIn(15, 240))
            .apply()
    }

    fun showOrUpdate(
        context: Context,
        playback: MediaPlaybackState,
        presetName: String,
    ) {
        val appCtx = context.applicationContext
        if (!isMediaNotificationEnabled(appCtx)) return

        val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                MEDIA_CHANNEL_ID,
                "Wavers Media Controller",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Notification-shade playback and preset controls"
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }

        val openIntent = Intent(appCtx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentPi = PendingIntent.getActivity(
            appCtx,
            4110,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        fun actionIntent(action: String, code: Int): PendingIntent {
            val intent = Intent(appCtx, WaversMediaActionReceiver::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                appCtx,
                code,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        val title = when {
            playback.title.isNotBlank() -> playback.title
            playback.isPlaying -> "Playing Audio"
            else -> "Wavers Controller"
        }
        val subtitle = when {
            playback.artist.isNotBlank() -> playback.artist
            else -> "Preset: $presetName"
        }

        val builder = NotificationCompat.Builder(appCtx, MEDIA_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setSubText(presetName)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentPi)
            .addAction(android.R.drawable.ic_media_previous, "Prev", actionIntent(ACTION_PREV, 101))
            .addAction(
                if (playback.isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (playback.isPlaying) "Pause" else "Play",
                actionIntent(ACTION_PLAY_PAUSE, 102),
            )
            .addAction(android.R.drawable.ic_media_next, "Next", actionIntent(ACTION_NEXT, 103))
            .addAction(android.R.drawable.ic_menu_sort_by_size, "Preset", actionIntent(ACTION_CYCLE_PRESET, 104))

        playback.albumArt?.let { builder.setLargeIcon(it) }

        try {
            nm.notify(MEDIA_NOTIFICATION_ID, builder.build())
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted on Android 13+
        }
    }

    fun showHearingAlertIfNeeded(context: Context, message: String) {
        val appCtx = context.applicationContext
        if (!isHearingAlertsEnabled(appCtx)) return
        val now = System.currentTimeMillis()
        // Throttle system notifications to at most once every 15 minutes
        if (now - lastHearingAlertMs < 15 * 60 * 1000L) return
        lastHearingAlertMs = now

        val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                HEARING_CHANNEL_ID,
                "Hearing Protection Alerts",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Alerts for high headset volume or long listening sessions"
            }
            nm.createNotificationChannel(channel)
        }

        val openIntent = Intent(appCtx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pi = PendingIntent.getActivity(
            appCtx,
            4111,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(appCtx, HEARING_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Safe Listening Check")
            .setContentText(message)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pi)
            .build()

        try {
            nm.notify(HEARING_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
        }
    }
}

class WaversMediaActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            WaversMediaNotificationController.ACTION_PREV -> UniversalMediaController.skipPrevious(context)
            WaversMediaNotificationController.ACTION_PLAY_PAUSE -> UniversalMediaController.togglePlayPause(context)
            WaversMediaNotificationController.ACTION_NEXT -> UniversalMediaController.skipNext(context)
            WaversMediaNotificationController.ACTION_CYCLE_PRESET -> {
                WaversControlEventBus.emit(WaversControlEvent.CyclePreset)
            }
        }
    }
}
