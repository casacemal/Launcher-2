package com.example.carlauncher

import android.graphics.Bitmap
import kotlinx.coroutines.flow.MutableStateFlow

object MediaState {
    val mediaMetadata = MutableStateFlow(MediaMetadata())

    fun updateMetadata(newMetadata: MediaMetadata) {
        mediaMetadata.value = newMetadata
    }
}

data class MediaMetadata(
    val track: String? = null,
    val artist: String? = null,
    val albumArt: Bitmap? = null
)
