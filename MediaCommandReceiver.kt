package com.example.carlauncher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class MediaCommandReceiver(private val service: MediaPlaybackService) : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        val command = intent?.getStringExtra("command")
        if (command != null) {
            service.sendMediaCommand(command)
        }
    }
}
