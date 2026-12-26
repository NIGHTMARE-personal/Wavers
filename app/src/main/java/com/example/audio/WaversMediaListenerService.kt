package com.example.audio

import android.service.notification.NotificationListenerService

/**
 * Enables MediaSessionManager.getActiveSessions() so Wavers can display the real live track
 * title, artist, album art, and playback progress from any music/video app or browser tab.
 * Note: Wavers never reads or stores personal notification text.
 */
class WaversMediaListenerService : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        UniversalMediaController.refresh(this)
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        UniversalMediaController.refresh(this)
    }
}
