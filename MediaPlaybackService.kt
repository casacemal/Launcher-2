package com.example.carlauncher

import android.content.Intent
import android.content.IntentFilter
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class MediaPlaybackService : NotificationListenerService() {
    private val mediaControllers = mutableMapOf<String, MediaController>()
    private var activeController: MediaController? = null
    private lateinit var commandReceiver: MediaCommandReceiver

    override fun onCreate() {
        super.onCreate()
        commandReceiver = MediaCommandReceiver(this)
        val filter = IntentFilter("com.example.carlauncher.MEDIA_COMMAND")
        registerReceiver(commandReceiver, filter)
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(commandReceiver)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.notification.category == "transport") {
            val token = sbn.notification.extras.getParcelable<MediaSession.Token>("android.media.session")
            if (token != null && !mediaControllers.containsKey(sbn.packageName)) {
                val controller = MediaController(applicationContext, token)
                mediaControllers[sbn.packageName] = controller
                controller.registerCallback(object : MediaController.Callback() {
                    override fun onPlaybackStateChanged(state: PlaybackState?) {
                        updateMediaState(controller)
                        if (state?.state == PlaybackState.STATE_PLAYING) {
                            activeController = controller
                        }
                    }

                    override fun onMetadataChanged(metadata: android.media.MediaMetadata?) {
                        updateMediaState(controller)
                    }
                })
            }
        }
    }

    private fun updateMediaState(controller: MediaController) {
        val metadata = controller.metadata
        val track = metadata?.getString(android.media.MediaMetadata.METADATA_KEY_TITLE)
        val artist = metadata?.getString(android.media.MediaMetadata.METADATA_KEY_ARTIST)
        val albumArt = metadata?.getBitmap(android.media.MediaMetadata.METADATA_KEY_ALBUM_ART)

        MediaState.updateMetadata(
            MediaMetadata(
                track = track,
                artist = artist,
                albumArt = albumArt
            )
        )
    }

    fun sendMediaCommand(command: String) {
        when (command) {
            "play_pause" -> {
                val state = activeController?.playbackState?.state
                if (state == PlaybackState.STATE_PLAYING) {
                    activeController?.transportControls?.pause()
                } else {
                    activeController?.transportControls?.play()
                }
            }
            "next" -> activeController?.transportControls?.skipToNext()
            "previous" -> activeController?.transportControls?.skipToPrevious()
        }
    }
}
