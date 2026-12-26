package com.example.audio

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.KeyEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MediaPlaybackState(
    val title: String = "",
    val artist: String = "",
    val sourceApp: String = "",
    val albumArt: Bitmap? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val hasActiveSession: Boolean = false,
    val hasListenerAccess: Boolean = false,
) {
    val progress: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

/**
 * Real system-wide media controller that works across ALL apps and browser websites.
 * - Uses MediaSessionManager + NotificationListenerService (when granted) for real live
 *   track title, artist, album art, duration, and live progress ring.
 * - Always supports real Play/Pause, Previous, and Next via MediaController.transportControls
 *   with automatic fallback to AudioManager.dispatchMediaKeyEvent() (zero permission needed).
 */
object UniversalMediaController {

    private val _state = MutableStateFlow(MediaPlaybackState())
    val state: StateFlow<MediaPlaybackState> = _state.asStateFlow()

    private val handler = Handler(Looper.getMainLooper())
    private var activeController: MediaController? = null
    private var sessionManager: MediaSessionManager? = null
    private var listenerComponent: ComponentName? = null
    private var appContext: Context? = null

    private val sessionsChangedListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        bindBestController(controllers.orEmpty())
    }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(playbackState: PlaybackState?) {
            syncFromActiveController()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            syncFromActiveController()
        }

        override fun onSessionDestroyed() {
            refresh(appContext ?: return)
        }
    }

    private val appLabelCache = HashMap<String, String>(8)
    private var lastArtSourceId: Int = 0
    private var lastArtCacheKey: String = ""
    private var cachedSmallArt: Bitmap? = null

    private const val TICK_INTERVAL_MS = 1000L
    private const val MAX_ART_PX = 144

    private val progressTicker = object : Runnable {
        override fun run() {
            if (!WaversAppState.isForeground) return
            val ctrl = activeController
            val pb = ctrl?.playbackState
            if (ctrl != null && pb != null && pb.state == PlaybackState.STATE_PLAYING) {
                val delta = SystemClock.elapsedRealtime() - pb.lastPositionUpdateTime
                val estimated = (pb.position + (delta * pb.playbackSpeed).toLong()).coerceAtLeast(0L)
                val dur = _state.value.durationMs
                val nextPos = if (dur > 0L) estimated.coerceAtMost(dur) else estimated
                val cur = _state.value
                if (nextPos != cur.positionMs || !cur.isPlaying) {
                    _state.value = cur.copy(
                        positionMs = nextPos,
                        isPlaying = true,
                    )
                }
                handler.postDelayed(this, TICK_INTERVAL_MS)
            }
        }
    }

    /** Stops the 1 Hz UI progress ticker immediately when the app leaves the foreground. */
    fun pauseTicker() {
        handler.removeCallbacks(progressTicker)
    }

    /** Releases cached album art bitmap when the OS reports low memory. */
    fun trimMemory() {
        handler.removeCallbacks(progressTicker)
        cachedSmallArt = null
        lastArtSourceId = 0
        lastArtCacheKey = ""
        if (_state.value.albumArt != null) {
            _state.value = _state.value.copy(albumArt = null)
        }
    }

    fun hasNotificationListenerAccess(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners",
        ) ?: return false
        val expected = ComponentName(context, WaversMediaListenerService::class.java).flattenToString()
        return enabled.contains(expected) || enabled.contains(context.packageName)
    }

    fun refresh(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        val hasAccess = hasNotificationListenerAccess(ctx)
        if (!hasAccess) {
            detachActiveController()
            val audioManager = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            _state.value = MediaPlaybackState(
                isPlaying = audioManager.isMusicActive,
                hasListenerAccess = false,
                hasActiveSession = false,
            )
            return
        }

        try {
            val mgr = ctx.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            val comp = ComponentName(ctx, WaversMediaListenerService::class.java)
            if (sessionManager == null || listenerComponent != comp) {
                try {
                    sessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
                } catch (_: Exception) {
                }
                sessionManager = mgr
                listenerComponent = comp
                mgr.addOnActiveSessionsChangedListener(sessionsChangedListener, comp, handler)
            }
            val sessions = mgr.getActiveSessions(comp)
            bindBestController(sessions)
        } catch (_: SecurityException) {
            detachActiveController()
            _state.value = MediaPlaybackState(hasListenerAccess = false, hasActiveSession = false)
        } catch (_: Exception) {
            _state.value = _state.value.copy(hasListenerAccess = hasAccess)
        }
    }

    private fun bindBestController(controllers: List<MediaController>) {
        // Prioritize actively playing session, then most recent session with metadata
        val best = controllers.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers.firstOrNull {
            !it.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).isNullOrBlank()
        } ?: controllers.firstOrNull()

        if (best?.sessionToken != activeController?.sessionToken) {
            detachActiveController()
            activeController = best
            best?.registerCallback(controllerCallback, handler)
        }
        syncFromActiveController()
    }

    private fun detachActiveController() {
        handler.removeCallbacks(progressTicker)
        try {
            activeController?.unregisterCallback(controllerCallback)
        } catch (_: Exception) {
        }
        activeController = null
    }

    private fun downsampleArt(raw: Bitmap?, cacheKey: String): Bitmap? {
        if (raw == null || raw.isRecycled) {
            cachedSmallArt = null
            lastArtSourceId = 0
            lastArtCacheKey = ""
            return null
        }
        val genId = raw.generationId
        if (cacheKey == lastArtCacheKey && genId == lastArtSourceId && cachedSmallArt?.isRecycled == false) {
            return cachedSmallArt
        }
        val w = raw.width
        val h = raw.height
        val scaled = if (w <= MAX_ART_PX && h <= MAX_ART_PX) {
            raw
        } else {
            val ratio = minOf(MAX_ART_PX.toFloat() / w, MAX_ART_PX.toFloat() / h)
            val tw = (w * ratio).toInt().coerceAtLeast(1)
            val th = (h * ratio).toInt().coerceAtLeast(1)
            try {
                Bitmap.createScaledBitmap(raw, tw, th, true)
            } catch (_: OutOfMemoryError) {
                null
            }
        }
        cachedSmallArt = scaled
        lastArtSourceId = genId
        lastArtCacheKey = cacheKey
        return scaled
    }

    private fun resolveAppLabel(ctx: Context, packageName: String): String {
        appLabelCache[packageName]?.let { return it }
        val label = try {
            val pm = ctx.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
        } catch (_: Exception) {
            packageName
        }
        if (appLabelCache.size < 32) {
            appLabelCache[packageName] = label
        }
        return label
    }

    private fun syncFromActiveController() {
        val ctx = appContext ?: return
        val ctrl = activeController
        if (ctrl == null) {
            val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            _state.value = MediaPlaybackState(
                isPlaying = am.isMusicActive,
                hasListenerAccess = hasNotificationListenerAccess(ctx),
                hasActiveSession = false,
            )
            handler.removeCallbacks(progressTicker)
            return
        }

        val meta = ctrl.metadata
        val pb = ctrl.playbackState
        val isPlaying = pb?.state == PlaybackState.STATE_PLAYING
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: ""
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: ""
        val rawArt = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val art = downsampleArt(rawArt, "${ctrl.packageName}|$title|$artist")
        val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        val pos = if (pb != null) {
            if (isPlaying) {
                val delta = SystemClock.elapsedRealtime() - pb.lastPositionUpdateTime
                (pb.position + (delta * pb.playbackSpeed).toLong()).coerceAtLeast(0L)
            } else {
                pb.position.coerceAtLeast(0L)
            }
        } else {
            0L
        }

        val appLabel = resolveAppLabel(ctx, ctrl.packageName)

        _state.value = MediaPlaybackState(
            title = title,
            artist = artist.ifBlank { appLabel },
            sourceApp = appLabel,
            albumArt = art,
            isPlaying = isPlaying,
            positionMs = if (duration > 0L) pos.coerceAtMost(duration) else pos,
            durationMs = duration,
            hasActiveSession = true,
            hasListenerAccess = true,
        )

        handler.removeCallbacks(progressTicker)
        if (isPlaying && WaversAppState.isForeground) {
            handler.postDelayed(progressTicker, TICK_INTERVAL_MS)
        }
    }

    fun togglePlayPause(context: Context) {
        val ctrl = activeController
        if (ctrl != null) {
            val pb = ctrl.playbackState
            if (pb?.state == PlaybackState.STATE_PLAYING) {
                ctrl.transportControls.pause()
            } else {
                ctrl.transportControls.play()
            }
            return
        }
        sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        handler.postDelayed({
            _state.value = _state.value.copy(isPlaying = am.isMusicActive)
        }, 250L)
    }

    fun skipNext(context: Context) {
        val ctrl = activeController
        if (ctrl != null) {
            ctrl.transportControls.skipToNext()
            return
        }
        sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
    }

    fun skipPrevious(context: Context) {
        val ctrl = activeController
        if (ctrl != null) {
            ctrl.transportControls.skipToPrevious()
            return
        }
        sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    }

    private fun sendMediaKey(context: Context, keyCode: Int) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val eventTime = SystemClock.uptimeMillis()
        audioManager.dispatchMediaKeyEvent(KeyEvent(eventTime, eventTime, KeyEvent.ACTION_DOWN, keyCode, 0))
        audioManager.dispatchMediaKeyEvent(KeyEvent(eventTime, eventTime, KeyEvent.ACTION_UP, keyCode, 0))
    }
}
