package com.exeon.factcheck.overlay

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import androidx.core.content.ContextCompat
import com.exeon.factcheck.capture.ScreenCapturePermissionActivity
import com.exeon.factcheck.permissions.PermissionManager
import com.exeon.factcheck.service.VerificationModeService
import kotlin.math.max
import kotlin.math.roundToInt

class OverlayBubbleService : Service() {
    private lateinit var windowManager: WindowManager
    private val prefs by lazy {
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private var bubbleView: BubbleView? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var resultCardOverlay: ResultCardOverlay? = null
    private var captureInProgress = false
    private var bubbleHiddenForCapture = false

    private val captureStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != VerificationModeService.ACTION_CAPTURE_STATE_CHANGED) return

            val status = intent.getStringExtra(VerificationModeService.EXTRA_CAPTURE_STATUS)
            val message = intent.getStringExtra(VerificationModeService.EXTRA_CAPTURE_MESSAGE)

            when (status) {
                VerificationModeService.STATUS_PREPARING_CAPTURE -> {
                    hideOverlaysForCapture()
                }

                VerificationModeService.STATUS_READING_TEXT -> {
                    restoreBubbleAfterCapture()
                    showResultCard(message ?: "Reading visible text...")
                }

                VerificationModeService.STATUS_TEXT_FOUND -> {
                    captureInProgress = false
                    restoreBubbleAfterCapture()
                    showResultCard(message.orEmpty())
                }

                VerificationModeService.STATUS_NO_TEXT -> {
                    captureInProgress = false
                    restoreBubbleAfterCapture()
                    showResultCard(message ?: "No visible text found.")
                }

                VerificationModeService.STATUS_ERROR -> {
                    captureInProgress = false
                    restoreBubbleAfterCapture()
                    showResultCard(message ?: "Exeon could not capture this screen.")
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        ContextCompat.registerReceiver(
            this,
            captureStateReceiver,
            IntentFilter(VerificationModeService.ACTION_CAPTURE_STATE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_HIDE) {
            stopSelf()
            return START_NOT_STICKY
        }

        showBubbleIfAllowed()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        runCatching { unregisterReceiver(captureStateReceiver) }
        removeResultCard()
        removeBubble()
        super.onDestroy()
    }

    private fun showBubbleIfAllowed() {
        if (bubbleView != null) return
        if (!PermissionManager.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        val size = dp(BUBBLE_SIZE_DP)
        val initialX = prefs.getInt(KEY_BUBBLE_X, defaultBubbleX(size))
        val initialY = prefs.getInt(KEY_BUBBLE_Y, dp(160))

        val view = BubbleView(this).apply {
            listener = object : BubbleView.Listener {
                override fun onBubbleTap() {
                    startScreenCapture()
                }

                override fun onBubbleDragBy(deltaX: Int, deltaY: Int) {
                    moveBubbleBy(deltaX, deltaY)
                }

                override fun onBubbleDragFinished() {
                    persistBubblePosition()
                }
            }
        }

        val params = WindowManager.LayoutParams(
            size,
            size,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = clampX(initialX, size)
            y = clampY(initialY, size)
        }

        windowManager.addView(view, params)
        bubbleView = view
        bubbleParams = params
    }

    private fun moveBubbleBy(deltaX: Int, deltaY: Int) {
        val view = bubbleView ?: return
        val params = bubbleParams ?: return
        val size = dp(BUBBLE_SIZE_DP)

        params.x = clampX(params.x + deltaX, size)
        params.y = clampY(params.y + deltaY, size)
        windowManager.updateViewLayout(view, params)
    }

    private fun persistBubblePosition() {
        val params = bubbleParams ?: return
        prefs.edit()
            .putInt(KEY_BUBBLE_X, params.x)
            .putInt(KEY_BUBBLE_Y, params.y)
            .apply()
    }

    private fun startScreenCapture() {
        if (captureInProgress) {
            showResultCard("Reading visible text...")
            return
        }

        captureInProgress = true
        showResultCard("Reading visible text...")
        runCatching {
            startActivity(ScreenCapturePermissionActivity.intent(this))
        }.onFailure {
            captureInProgress = false
            showResultCard("Exeon could not capture this screen.")
        }
    }

    private fun showResultCard(message: String) {
        resultCardOverlay?.let { card ->
            card.updateMessage(message)
            return
        }

        val card = ResultCardOverlay(
            context = this,
            initialMessage = message,
            onClose = ::removeResultCard,
            onStopVerificationMode = {
                removeResultCard()
                VerificationModeService.stop(this)
            }
        )

        val params = WindowManager.LayoutParams(
            max(dp(280), resources.displayMetrics.widthPixels - dp(32)),
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = dp(24)
        }

        windowManager.addView(card, params)
        resultCardOverlay = card
    }

    private fun hideOverlaysForCapture() {
        removeResultCard()
        if (bubbleView != null) {
            removeBubble()
            bubbleHiddenForCapture = true
        }
    }

    private fun restoreBubbleAfterCapture() {
        if (!bubbleHiddenForCapture) return
        bubbleHiddenForCapture = false
        showBubbleIfAllowed()
    }

    private fun removeResultCard() {
        resultCardOverlay?.let { card ->
            runCatching { windowManager.removeView(card) }
        }
        resultCardOverlay = null
    }

    private fun removeBubble() {
        bubbleView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        bubbleView = null
        bubbleParams = null
    }

    private fun overlayWindowType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
    }

    private fun defaultBubbleX(size: Int): Int {
        return max(dp(16), resources.displayMetrics.widthPixels - size - dp(24))
    }

    private fun clampX(value: Int, size: Int): Int {
        return value.coerceIn(0, max(0, resources.displayMetrics.widthPixels - size))
    }

    private fun clampY(value: Int, size: Int): Int {
        val bottomInset = dp(72)
        return value.coerceIn(0, max(0, resources.displayMetrics.heightPixels - size - bottomInset))
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).roundToInt()
    }

    companion object {
        const val ACTION_SHOW = "com.exeon.factcheck.action.SHOW_BUBBLE"
        const val ACTION_HIDE = "com.exeon.factcheck.action.HIDE_BUBBLE"

        private const val PREFS_NAME = "exeon_overlay_prefs"
        private const val KEY_BUBBLE_X = "bubble_x"
        private const val KEY_BUBBLE_Y = "bubble_y"
        private const val BUBBLE_SIZE_DP = 48
    }
}
