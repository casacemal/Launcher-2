package com.example.carlauncher

import android.net.Uri
import android.os.Bundle
import android.os.Environment
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.util.VLCVideoLayout
import java.io.File

class MediaPlayerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MediaPlayerScreen()
        }
    }
}

@Composable
fun MediaPlayerScreen() {
    val context = LocalContext.current
    val mediaFiles = remember { getMediaFiles() }
    val currentMedia = remember { mutableStateOf<File?>(null) }

    val libVLC = remember {
        LibVLC(context, ArrayList<String>().apply {
            add("--no-sub-autodetect-file")
            add("--no-audio-time-stretch")
            add("--avcodec-fast")
        })
    }
    val mediaPlayer = remember { MediaPlayer(libVLC) }
    val videoLayout = remember { VLCVideoLayout(context) }

    DisposableEffect(Unit) {
        mediaPlayer.attachViews(videoLayout, null, false, false)
        onDispose {
            mediaPlayer.stop()
            mediaPlayer.detachViews()
            mediaPlayer.release()
            libVLC.release()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (currentMedia.value == null) {
            MediaFileList(mediaFiles) { file ->
                currentMedia.value = file
            }
        } else {
            VideoPlayer(videoLayout, mediaPlayer, currentMedia.value!!)
        }
    }
}

@Composable
fun MediaFileList(mediaFiles: List<File>, onFileSelected: (File) -> Unit) {
    LazyColumn {
        items(mediaFiles) {
            Text(
                text = it.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onFileSelected(it) }
                    .padding(16.dp)
            )
        }
    }
}

@Composable
fun VideoPlayer(videoLayout: VLCVideoLayout, mediaPlayer: MediaPlayer, file: File) {
    val context = LocalContext.current

    AndroidView(
        factory = { videoLayout },
        modifier = Modifier.fillMaxSize()
    )

    DisposableEffect(file) {
        val media = Media(mediaPlayer.libVLC, Uri.fromFile(file))
        mediaPlayer.media = media
        mediaPlayer.play()
        onDispose { 
            mediaPlayer.stop()
            media.release()
        }
    }
}

private fun getMediaFiles(): List<File> {
    val files = mutableListOf<File>()
    val mediaDirs = listOf(
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC),
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
    )

    mediaDirs.forEach { dir ->
        dir?.walkTopDown()?.forEach { 
            if (it.isFile && (it.extension in listOf("mp3", "mp4", "mkv", "wav", "aac")) ) {
                files.add(it)
            }
        }
    }
    return files
}
