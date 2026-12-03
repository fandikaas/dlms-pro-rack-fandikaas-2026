package com.proaudio.dlms.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.proaudio.dlms.MainActivity
import com.proaudio.dlms.audio.DlmsAudioEngine

class DlmsBackgroundService : Service() {

    companion object {
        const val CHANNEL_ID = "dlms_dsp_channel"
        const val NOTIFICATION_ID = 4800
        val sharedEngine = DlmsAudioEngine()
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = buildNotification()
        startForeground(NOTIFICATION_ID, notification)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && !sharedEngine.state.value.isEngineActive) {
            sharedEngine.startEngine()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        sharedEngine.stopEngine()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "DLMS System Audio Processor",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Audio DSP service status"
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("dbx DLMS 4800 Pro Active")
            .setContentText("DLMS audio processor is active")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .build()
    }
}
