package com.example.audio

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.FormFactor

private const val OVERLAY_PREFS = "wavers_overlay_prefs"
private const val KEY_AUTO_POPUP = "auto_popup_outside_app"
private const val KEY_PINNED_NOTIF = "pinned_popup_notification"
private const val CHANNEL_ID = "wavers_bt_connect"
private const val PINNED_CHANNEL_ID = "wavers_pinned_shortcut"
private const val NOTIFICATION_ID = 4108
private const val PINNED_NOTIFICATION_ID = 4109

/**
 * Displays the Obsidian Dark Glassmorphism connection popup OUTSIDE the app via
 * WindowManager (TYPE_APPLICATION_OVERLAY) whenever any earbuds/headset connects.
 *
 * - Falls back cleanly to a high-priority heads-up notification when "Display over other apps"
 *   permission is not granted yet.
 * - Never fires on cold app launch; triggered solely by real hardware Bluetooth broadcasts.
 */
object BluetoothPopupOverlayController {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeView: View? = null
    private var dismissRunnable: Runnable? = null

    fun isAutoPopupEnabled(context: Context): Boolean =
        context.getSharedPreferences(OVERLAY_PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_AUTO_POPUP, true)

    fun setAutoPopupEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(OVERLAY_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_POPUP, enabled)
            .apply()
    }

    fun canDrawOverlays(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)

    fun isPinnedNotificationEnabled(context: Context): Boolean =
        context.getSharedPreferences(OVERLAY_PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_PINNED_NOTIF, false)

    fun setPinnedNotificationEnabled(
        context: Context,
        enabled: Boolean,
        deviceName: String,
        presetName: String,
    ) {
        val appCtx = context.applicationContext
        appCtx.getSharedPreferences(OVERLAY_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PINNED_NOTIF, enabled)
            .apply()
        if (enabled) {
            showPinnedShortcutNotification(appCtx, deviceName, presetName)
        } else {
            val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(PINNED_NOTIFICATION_ID)
        }
    }

    fun showConnectedPopup(
        context: Context,
        deviceName: String,
        batteryPercent: Int?,
        presetName: String,
        formFactor: FormFactor,
        forceShow: Boolean = false,
    ) {
        val appCtx = context.applicationContext
        if (!forceShow && !isAutoPopupEnabled(appCtx)) return

        if (canDrawOverlays(appCtx)) {
            mainHandler.post {
                showSystemOverlayCard(appCtx, deviceName, batteryPercent, presetName, formFactor)
            }
        } else {
            showConnectionNotification(appCtx, deviceName, batteryPercent, presetName)
        }
    }

    fun dismiss(context: Context) {
        val appCtx = context.applicationContext
        mainHandler.post {
            dismissRunnable?.let { mainHandler.removeCallbacks(it) }
            dismissRunnable = null
            val view = activeView ?: return@post
            activeView = null
            try {
                val wm = appCtx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                wm.removeView(view)
            } catch (_: Exception) {
            }
        }
    }

    private fun showSystemOverlayCard(
        context: Context,
        deviceName: String,
        batteryPercent: Int?,
        presetName: String,
        formFactor: FormFactor,
    ) {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        // Replace any currently showing popup
        dismissImmediate(wm)

        val density = context.resources.displayMetrics.density
        fun dp(v: Int): Int = (v * density).toInt()

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(22), dp(16), dp(22), dp(18))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(28).toFloat()
                setColor(Color.parseColor("#E60F0E0D"))
                setStroke(dp(1), Color.parseColor("#47FFFFFF"))
            }
            elevation = dp(18).toFloat()
        }

        // Top handle pill
        val handle = View(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(4).toFloat()
                setColor(Color.parseColor("#47FFFFFF"))
            }
        }
        card.addView(
            handle,
            LinearLayout.LayoutParams(dp(38), dp(4)).apply {
                bottomMargin = dp(14)
            },
        )

        // Status row
        val statusText = TextView(context).apply {
            text = "●  BLUETOOTH CONNECTED"
            setTextColor(Color.parseColor("#86BA9C"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            typeface = Typeface.MONOSPACE
            letterSpacing = 0.16f
        }
        card.addView(statusText)

        // Device name
        val titleView = TextView(context).apply {
            text = deviceName
            setTextColor(Color.parseColor("#F7F3EC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f)
            typeface = Typeface.SERIF
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, dp(2))
        }
        card.addView(titleView)

        // Honest hardware telemetry subtitle
        val formLabel = if (formFactor == FormFactor.HEADSET) "Headset" else "Earbuds"
        val batLabel = if (batteryPercent != null) "$batteryPercent% battery" else "Battery N/A"
        val subView = TextView(context).apply {
            text = "$formLabel  ·  $batLabel  ·  $presetName"
            setTextColor(Color.parseColor("#ADF7F3EC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            gravity = Gravity.CENTER
            setPadding(0, dp(2), 0, dp(16))
        }
        card.addView(subView)

        // Action row
        val actions = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        val openBtn = TextView(context).apply {
            text = "Open Studio"
            setTextColor(Color.parseColor("#181512"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(22), dp(12), dp(22), dp(12))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(999).toFloat()
                setColor(Color.parseColor("#F7F3EC"))
            }
            setOnClickListener {
                dismiss(context)
                val launch = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
                context.startActivity(launch)
            }
        }

        val dismissBtn = TextView(context).apply {
            text = "Dismiss"
            setTextColor(Color.parseColor("#F7F3EC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(12), dp(20), dp(12))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(999).toFloat()
                setColor(Color.parseColor("#1FFFFFFF"))
                setStroke(dp(1), Color.parseColor("#33FFFFFF"))
            }
            setOnClickListener { dismiss(context) }
        }

        actions.addView(
            openBtn,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(8)
            },
        )
        actions.addView(
            dismissBtn,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT),
        )
        card.addView(
            actions,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT),
        )

        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            context.resources.displayMetrics.widthPixels - dp(32),
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = dp(42)
        }

        try {
            card.alpha = 0f
            card.translationY = dp(120).toFloat()
            card.scaleX = 0.92f
            card.scaleY = 0.92f
            wm.addView(card, params)
            activeView = card

            card.animate()
                .alpha(1f)
                .translationY(0f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(380L)
                .setInterpolator(OvershootInterpolator(1.05f))
                .start()

            val autoHide = Runnable {
                card.animate()
                    .alpha(0f)
                    .translationY(dp(90).toFloat())
                    .scaleX(0.94f)
                    .scaleY(0.94f)
                    .setDuration(240L)
                    .withEndAction { dismiss(context) }
                    .start()
            }
            dismissRunnable = autoHide
            mainHandler.postDelayed(autoHide, 5800L)
        } catch (_: Exception) {
            showConnectionNotification(context, deviceName, batteryPercent, presetName)
        }
    }

    private fun dismissImmediate(wm: WindowManager) {
        dismissRunnable?.let { mainHandler.removeCallbacks(it) }
        dismissRunnable = null
        activeView?.let {
            try {
                wm.removeView(it)
            } catch (_: Exception) {
            }
        }
        activeView = null
    }

    private fun showConnectionNotification(
        context: Context,
        deviceName: String,
        batteryPercent: Int?,
        presetName: String,
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Bluetooth Headset Popups",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Alerts when earbuds or headphones connect"
            }
            nm.createNotificationChannel(channel)
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val batPart = if (batteryPercent != null) "$batteryPercent% battery · " else ""
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("$deviceName connected")
            .setContentText("${batPart}Tap to tune with $presetName")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        try {
            nm.notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted on Android 13+
        }
    }

    private fun showPinnedShortcutNotification(
        context: Context,
        deviceName: String,
        presetName: String,
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                PINNED_CHANNEL_ID,
                "Wavers Always-On Shortcut",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Persistent shortcut to open your Wavers popup and presets"
            }
            nm.createNotificationChannel(channel)
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(WaversPopupTileService.EXTRA_OPEN_POPUP, true)
        }
        val pi = PendingIntent.getActivity(
            context,
            4109,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, PINNED_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Wavers · $deviceName")
            .setContentText("Preset: $presetName · Tap to open popup")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pi)
            .build()

        try {
            nm.notify(PINNED_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted on Android 13+
        }
    }
}
