package com.lipengzhou.webtvlive

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder

/** Keeps the small LAN endpoint available after boot so no ADB server is needed at runtime. */
class RemoteControlService : Service() {
    private var server: RemoteControlServer? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundWithNotification()
        RemoteControlKeepAliveJobService.schedule(this)
        val handler = RemoteControlHttpHandler(
            token = RemoteControlRepository.token(this),
            session = RemoteControlRepository.session,
        ) { command -> RemoteControlRepository.play(applicationContext, command) }
        server = RemoteControlServer(RemoteControlContract.PORT, handler).also { it.start() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        server?.close()
        server = null
        super.onDestroy()
    }

    private fun startForegroundWithNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                getString(R.string.remote_control_notification_channel),
                NotificationManager.IMPORTANCE_MIN,
            ),
        )
        val notification = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.remote_control_notification_title))
            .setContentText(getString(R.string.remote_control_notification_text, RemoteControlContract.PORT))
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        private const val CHANNEL_ID = "remote_control"
        private const val NOTIFICATION_ID = 27

        fun start(context: Context) {
            context.startForegroundService(Intent(context, RemoteControlService::class.java))
        }
    }
}
