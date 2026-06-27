package com.exeon.factcheck.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.exeon.factcheck.MainActivity
import com.exeon.factcheck.R
import com.exeon.factcheck.overlay.OverlayBubbleService
import com.exeon.factcheck.permissions.PermissionManager

class VerificationModeService : Service() {
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return when (intent?.action) {
            ACTION_STOP -> {
                stopVerificationMode()
                START_NOT_STICKY
            }

            else -> {
                startVerificationMode()
                START_STICKY
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        if (isRunning) {
            isRunning = false
            stopService(Intent(this, OverlayBubbleService::class.java))
            broadcastModeChanged(false)
        }
        super.onDestroy()
    }

    private fun startVerificationMode() {
        if (!PermissionManager.canDrawOverlays(this)) {
            isRunning = false
            broadcastModeChanged(false)
            stopSelf()
            return
        }

        startForeground(NOTIFICATION_ID, buildNotification())

        if (!isRunning) {
            isRunning = true
            broadcastModeChanged(true)
        }

        startService(
            Intent(this, OverlayBubbleService::class.java)
                .setAction(OverlayBubbleService.ACTION_SHOW)
        )
    }

    private fun stopVerificationMode() {
        stopService(Intent(this, OverlayBubbleService::class.java))
        if (isRunning) {
            isRunning = false
            broadcastModeChanged(false)
        }
        stopForegroundCompat()
        stopSelf()
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            REQUEST_OPEN_APP,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, VerificationModeService::class.java)
            .setAction(ACTION_STOP)
        val stopPendingIntent = PendingIntent.getService(
            this,
            REQUEST_STOP_MODE,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_bubble_check)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.verification_mode_active))
            .setContentIntent(openPendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(R.drawable.ic_bubble_check, "Open Exeon", openPendingIntent)
            .addAction(R.drawable.ic_bubble_check, "Stop", stopPendingIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Verification Mode",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows when Exeon Verification Mode is active."
        }

        val notificationManager =
            getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    private fun broadcastModeChanged(active: Boolean) {
        sendBroadcast(
            Intent(ACTION_MODE_CHANGED)
                .setPackage(packageName)
                .putExtra(EXTRA_IS_ACTIVE, active)
        )
    }

    companion object {
        const val ACTION_START = "com.exeon.factcheck.action.START_VERIFICATION_MODE"
        const val ACTION_STOP = "com.exeon.factcheck.action.STOP_VERIFICATION_MODE"
        const val ACTION_MODE_CHANGED = "com.exeon.factcheck.action.VERIFICATION_MODE_CHANGED"
        const val EXTRA_IS_ACTIVE = "extra_is_active"

        private const val CHANNEL_ID = "exeon_verification_mode"
        private const val NOTIFICATION_ID = 1001
        private const val REQUEST_OPEN_APP = 2001
        private const val REQUEST_STOP_MODE = 2002

        @Volatile
        var isRunning: Boolean = false
            private set

        fun start(context: Context) {
            val intent = Intent(context, VerificationModeService::class.java)
                .setAction(ACTION_START)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, VerificationModeService::class.java)
                .setAction(ACTION_STOP)
            context.startService(intent)
        }
    }
}
