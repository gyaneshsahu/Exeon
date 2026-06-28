package com.exeon.factcheck.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Activity
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.exeon.factcheck.MainActivity
import com.exeon.factcheck.R
import com.exeon.factcheck.capture.FrameCaptureResult
import com.exeon.factcheck.capture.OCRProcessor
import com.exeon.factcheck.capture.ScreenFrameCapture
import com.exeon.factcheck.overlay.OverlayBubbleService
import com.exeon.factcheck.permissions.PermissionManager

class VerificationModeService : Service() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val screenFrameCapture by lazy { ScreenFrameCapture(this) }
    private var ocrProcessor: OCRProcessor? = null
    private var captureInProgress = false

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

            ACTION_CAPTURE_SCREEN -> {
                handleScreenCapture(intent)
                START_STICKY
            }

            ACTION_CAPTURE_FAILED -> {
                captureInProgress = false
                broadcastCaptureState(STATUS_ERROR, "Exeon could not capture this screen.")
                if (!isRunning) stopSelf()
                START_STICKY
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
        runCatching { ocrProcessor?.close() }
        super.onDestroy()
    }

    private fun startVerificationMode() {
        if (!PermissionManager.canDrawOverlays(this)) {
            isRunning = false
            broadcastModeChanged(false)
            stopSelf()
            return
        }

        startVerificationForeground()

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

    private fun handleScreenCapture(intent: Intent?) {
        if (!isRunning) {
            broadcastCaptureState(STATUS_ERROR, "Exeon could not capture this screen.")
            stopSelf()
            return
        }

        if (captureInProgress) {
            broadcastCaptureState(STATUS_READING_TEXT, "Reading visible text...")
            return
        }

        val resultCode = intent?.getIntExtra(EXTRA_MEDIA_PROJECTION_RESULT_CODE, Activity.RESULT_CANCELED)
            ?: Activity.RESULT_CANCELED
        val resultData = intent?.mediaProjectionData()

        if (resultCode != Activity.RESULT_OK || resultData == null) {
            broadcastCaptureState(STATUS_ERROR, "Exeon could not capture this screen.")
            return
        }

        captureInProgress = true
        startMediaProjectionForeground()
        broadcastCaptureState(STATUS_PREPARING_CAPTURE)

        mainHandler.postDelayed({
            screenFrameCapture.captureOneFrame(resultCode, resultData) { frameResult ->
                mainHandler.post {
                    when (frameResult) {
                        is FrameCaptureResult.Success -> readTextFromFrame(frameResult.bitmap)
                        FrameCaptureResult.Failure -> {
                            captureInProgress = false
                            startVerificationForeground()
                            broadcastCaptureState(
                                STATUS_ERROR,
                                "Exeon could not capture this screen."
                            )
                        }
                    }
                }
            }
        }, CAPTURE_OVERLAY_HIDE_DELAY_MS)
    }

    private fun readTextFromFrame(bitmap: Bitmap) {
        broadcastCaptureState(STATUS_READING_TEXT, "Reading visible text...")

        val processor = ocrProcessor ?: OCRProcessor().also { ocrProcessor = it }
        processor.recognizeText(bitmap) { extractedText ->
            bitmap.recycle()
            captureInProgress = false
            startVerificationForeground()

            if (extractedText.isNullOrBlank()) {
                broadcastCaptureState(STATUS_NO_TEXT, "No visible text found.")
            } else {
                broadcastCaptureState(STATUS_TEXT_FOUND, extractedText)
            }
        }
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

    private fun startVerificationForeground() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                buildNotification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, buildNotification())
        }
    }

    private fun startMediaProjectionForeground() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                buildNotification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(NOTIFICATION_ID, buildNotification())
        }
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

    private fun broadcastCaptureState(status: String, message: String? = null) {
        sendBroadcast(
            Intent(ACTION_CAPTURE_STATE_CHANGED)
                .setPackage(packageName)
                .putExtra(EXTRA_CAPTURE_STATUS, status)
                .putExtra(EXTRA_CAPTURE_MESSAGE, message)
        )
    }

    private fun Intent.mediaProjectionData(): Intent? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getParcelableExtra(EXTRA_MEDIA_PROJECTION_RESULT_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            getParcelableExtra(EXTRA_MEDIA_PROJECTION_RESULT_DATA)
        }
    }

    companion object {
        const val ACTION_START = "com.exeon.factcheck.action.START_VERIFICATION_MODE"
        const val ACTION_STOP = "com.exeon.factcheck.action.STOP_VERIFICATION_MODE"
        const val ACTION_MODE_CHANGED = "com.exeon.factcheck.action.VERIFICATION_MODE_CHANGED"
        const val ACTION_CAPTURE_SCREEN = "com.exeon.factcheck.action.CAPTURE_SCREEN"
        const val ACTION_CAPTURE_FAILED = "com.exeon.factcheck.action.CAPTURE_FAILED"
        const val ACTION_CAPTURE_STATE_CHANGED =
            "com.exeon.factcheck.action.CAPTURE_STATE_CHANGED"
        const val EXTRA_IS_ACTIVE = "extra_is_active"
        const val EXTRA_CAPTURE_STATUS = "extra_capture_status"
        const val EXTRA_CAPTURE_MESSAGE = "extra_capture_message"
        const val STATUS_PREPARING_CAPTURE = "preparing_capture"
        const val STATUS_READING_TEXT = "reading_text"
        const val STATUS_TEXT_FOUND = "text_found"
        const val STATUS_NO_TEXT = "no_text"
        const val STATUS_ERROR = "error"

        private const val CHANNEL_ID = "exeon_verification_mode"
        private const val NOTIFICATION_ID = 1001
        private const val REQUEST_OPEN_APP = 2001
        private const val REQUEST_STOP_MODE = 2002
        private const val EXTRA_MEDIA_PROJECTION_RESULT_CODE = "extra_media_projection_result_code"
        private const val EXTRA_MEDIA_PROJECTION_RESULT_DATA = "extra_media_projection_result_data"
        private const val CAPTURE_OVERLAY_HIDE_DELAY_MS = 350L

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

        fun captureScreen(context: Context, resultCode: Int, resultData: Intent) {
            val intent = Intent(context, VerificationModeService::class.java)
                .setAction(ACTION_CAPTURE_SCREEN)
                .putExtra(EXTRA_MEDIA_PROJECTION_RESULT_CODE, resultCode)
                .putExtra(EXTRA_MEDIA_PROJECTION_RESULT_DATA, resultData)
            context.startService(intent)
        }

        fun reportCaptureError(context: Context) {
            val intent = Intent(context, VerificationModeService::class.java)
                .setAction(ACTION_CAPTURE_FAILED)
            context.startService(intent)
        }
    }
}
