package com.arybishal.samachar.voice

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.arybishal.samachar.MainActivity
import com.arybishal.samachar.R
import com.arybishal.samachar.data.npNum

/**
 * v1.6.0: foreground service for Nepali voice playback (screen-off listening).
 * Notification shows the article title + sentence progress with pause/resume
 * and stop actions. Not exported; actions only come from its own notification.
 */
class VoiceService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE -> NepaliVoicePlayer.togglePause()
            ACTION_STOP -> { NepaliVoicePlayer.stop(); stopSelf(); return START_NOT_STICKY }
        }
        try {
            val notification = buildNotification()
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(NOTIF_ID, notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            } else {
                startForeground(NOTIF_ID, notification)
            }
        } catch (_: Exception) {
            // If foreground start is refused, playback continues in-app only.
        }
        if (!NepaliVoicePlayer.isActive) stopSelf()
        return START_NOT_STICKY
    }

    private fun buildNotification(): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26 && nm?.getNotificationChannel(CHANNEL) == null) {
            nm?.createNotificationChannel(
                NotificationChannel(CHANNEL, "नेपाली आवाज", NotificationManager.IMPORTANCE_LOW)
                    .apply { description = "समाचार सुन्ने आवाज" })
        }
        fun actionIntent(action: String, request: Int): PendingIntent =
            PendingIntent.getService(
                this, request,
                Intent(this, VoiceService::class.java).setAction(action),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val paused = NepaliVoicePlayer.paused
        val progress = if (NepaliVoicePlayer.sentenceCount > 0)
            "वाक्य ${npNum(NepaliVoicePlayer.sentenceIndex)}/${npNum(NepaliVoicePlayer.sentenceCount)}"
        else "तयार हुँदैछ…"
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_samachar)
            .setContentTitle(NepaliVoicePlayer.title.ifBlank { "समाचार सुन्दै" })
            .setContentText(if (paused) "रोकिएको छ • $progress" else progress)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(0, if (paused) "▶ फेरि सुन्नुहोस्" else "⏸ रोक्नुहोस्",
                actionIntent(ACTION_TOGGLE, 1))
            .addAction(0, "⏹ बन्द गर्नुहोस्", actionIntent(ACTION_STOP, 2))
            .build()
    }

    companion object {
        const val CHANNEL = "nepali_voice"
        const val NOTIF_ID = 9101
        const val ACTION_START = "com.arybishal.samachar.voice.START"
        const val ACTION_REFRESH = "com.arybishal.samachar.voice.REFRESH"
        const val ACTION_TOGGLE = "com.arybishal.samachar.voice.TOGGLE"
        const val ACTION_STOP = "com.arybishal.samachar.voice.STOP"
    }
}
