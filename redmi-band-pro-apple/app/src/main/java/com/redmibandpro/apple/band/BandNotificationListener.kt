package com.redmibandpro.apple.band

import android.app.Notification
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.content.ComponentName
import android.content.Context
import com.redmibandpro.apple.BandApp
import club.touchtech.openmemeband.protocol.features.Alerts
import club.touchtech.openmemeband.protocol.features.BandNotification
import club.touchtech.openmemeband.protocol.features.Music
import club.touchtech.openmemeband.protocol.features.NowPlaying
import club.touchtech.openmemeband.protocol.features.PlayState
import java.time.LocalDateTime

/** Optional Android notification-listener bridge used for band alerts and media controls. */
class BandNotificationListener : NotificationListenerService() {
    private val controllers = linkedMapOf<String, MediaController>()
    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = publishNowPlaying()
        override fun onPlaybackStateChanged(state: android.media.session.PlaybackState?) = publishNowPlaying()
        override fun onSessionDestroyed() { refreshSessions() }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        activeNotifications.orEmpty().forEach(::sendNotification)
        refreshSessions()
        notifyPhoneSilent()
    }

    private fun notifyPhoneSilent() {
        val audio = getSystemService(AudioManager::class.java)
        val silent = audio?.ringerMode == AudioManager.RINGER_MODE_SILENT ||
            com.redmibandpro.apple.data.QuietSchedule.isQuietNow(this)
        (application as? BandApp)?.client?.sendPhoneSilent(silent)
    }

    override fun onListenerDisconnected() {
        controllers.values.forEach { runCatching { it.unregisterCallback(callback) } }
        controllers.clear()
        if (instance === this) instance = null
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        sendNotification(sbn)
        refreshSessions()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (sbn.notification?.category == Notification.CATEGORY_CALL) {
            (application as? BandApp)?.client?.endForwardedCall()
            refreshSessions()
            return
        }
        val id = stableId(sbn.key)
        val ref = club.touchtech.openmemeband.protocol.features.NotificationRef(id, sbn.packageName, sbn.key)
        (application as? BandApp)?.client?.dismissPhoneNotification(ref)
        refreshSessions()
    }

    private fun sendNotification(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        val n = sbn.notification ?: return
        val extras = n.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val phoneClient = (application as? BandApp)?.client
        val quiet = com.redmibandpro.apple.data.QuietSchedule.load(this)
        val inQuietHours = com.redmibandpro.apple.data.QuietSchedule.isQuietNow(this)
        if (n.category == Notification.CATEGORY_CALL) {
            if (inQuietHours && !quiet.allowCalls) return
            val number = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()
            phoneClient?.forwardIncomingCall(title, number)
            return
        }
        if (n.category == Notification.CATEGORY_TRANSPORT) return
        if (inQuietHours) return
        val body = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        if (title.isBlank() && body.isBlank()) return
        val appName = runCatching {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(sbn.packageName, 0)).toString()
        }.getOrDefault(sbn.packageName)
        val alertPrefs = getSharedPreferences("band_alerts", Context.MODE_PRIVATE)
        val known = alertPrefs.getStringSet("known_packages", emptySet()).orEmpty().toMutableSet().apply { add(sbn.packageName) }
        alertPrefs.edit().putStringSet("known_packages", known).putString("label:${sbn.packageName}", appName).apply()
        if (!alertPrefs.getBoolean("allow:${sbn.packageName}", true)) return
        val id = stableId(sbn.key)
        phoneClient?.forwardPhoneNotification(
            BandNotification(id, sbn.packageName, appName, title, body, LocalDateTime.now(), sbn.key, openOnPhone = true),
        )
    }

    private fun refreshSessions() {
        val manager = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
        val sessions = runCatching { manager.getActiveSessions(ComponentName(this, BandNotificationListener::class.java)) }.getOrDefault(emptyList())
        val selected = sessions.firstOrNull { it.playbackState?.state == android.media.session.PlaybackState.STATE_PLAYING }
            ?: sessions.firstOrNull()
        val keep = selected?.sessionToken?.let { it.toString() }
        controllers.keys.filter { it != keep }.toList().forEach { key ->
            controllers.remove(key)?.let { runCatching { it.unregisterCallback(callback) } }
        }
        if (selected != null && keep != null && keep !in controllers) {
            controllers[keep] = selected
            runCatching { selected.registerCallback(callback) }
        }
        publishNowPlaying()
    }

    private fun publishNowPlaying() {
        val controller = controllers.values.firstOrNull()
        val metadata = controller?.metadata
        val playback = controller?.playbackState
        val playState = when (playback?.state) {
            android.media.session.PlaybackState.STATE_PLAYING, android.media.session.PlaybackState.STATE_FAST_FORWARDING,
            android.media.session.PlaybackState.STATE_REWINDING, android.media.session.PlaybackState.STATE_BUFFERING -> PlayState.PLAYING
            android.media.session.PlaybackState.STATE_PAUSED, android.media.session.PlaybackState.STATE_STOPPED -> PlayState.PAUSED
            else -> PlayState.NOTHING
        }
        val audio = getSystemService(AudioManager::class.java)
        val maxVolume = audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 0
        val volume = audio?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
        val now = NowPlaying(
            state = playState,
            volumePercent = if (maxVolume > 0) volume * 100 / maxVolume else 0,
            title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty(),
            artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty(),
            positionSeconds = ((playback?.position ?: 0L) / 1000L).toInt(),
            durationSeconds = ((metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L) / 1000L).toInt(),
        )
        (application as? BandApp)?.client?.sendNowPlaying(now)
    }

    private fun stableId(key: String): Int = (key.hashCode() and 0x7fffffff).coerceAtLeast(1)

    companion object {
        @Volatile private var instance: BandNotificationListener? = null

        fun listenerEnabled(context: Context): Boolean = runCatching {
            android.provider.Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
                ?.contains(context.packageName) == true
        }.getOrDefault(false)

        fun sendMusicInfo() { instance?.publishNowPlaying() }

        fun dismissOnPhone(refs: List<club.touchtech.openmemeband.protocol.features.NotificationRef>) {
            val service = instance ?: return
            refs.mapNotNull { it.key }.forEach { key -> runCatching { service.cancelNotification(key) } }
        }

        fun sendMediaButton(key: Int, volumePercent: Int? = null) {
            val service = instance ?: return
            if (key == Music.KEY_VOLUME && volumePercent != null) {
                val audio = service.getSystemService(AudioManager::class.java) ?: return
                val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                val target = (volumePercent.coerceIn(0, 100) * max / 100).coerceIn(0, max)
                audio.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
                service.publishNowPlaying()
                return
            }
            val controller = service.controllers.values.firstOrNull() ?: return
            val controls = controller.transportControls
            when (key) {
                Music.KEY_PLAY -> controls.play()
                Music.KEY_PAUSE -> controls.pause()
                Music.KEY_TOGGLE -> if (controller.playbackState?.state == android.media.session.PlaybackState.STATE_PLAYING) controls.pause() else controls.play()
                Music.KEY_PREVIOUS -> controls.skipToPrevious()
                Music.KEY_NEXT -> controls.skipToNext()
            }
        }
    }
}
