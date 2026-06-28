package com.exeon.factcheck.capture

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.util.DisplayMetrics
import android.view.WindowManager
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.max

class ScreenFrameCapture(context: Context) {
    private val appContext = context.applicationContext
    private val projectionManager =
        appContext.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager

    fun captureOneFrame(
        resultCode: Int,
        resultData: Intent,
        onResult: (FrameCaptureResult) -> Unit
    ) {
        val thread = HandlerThread("ExeonScreenFrameCapture").apply { start() }
        val handler = Handler(thread.looper)
        val delivered = AtomicBoolean(false)
        val screenSize = currentScreenSize()
        var imageReader: ImageReader? = null
        var projection: MediaProjection? = null
        var virtualDisplay: android.hardware.display.VirtualDisplay? = null

        fun cleanup() {
            runCatching { virtualDisplay?.release() }
            runCatching { imageReader?.close() }
            runCatching { projection?.stop() }
            thread.quitSafely()
        }

        fun deliver(result: FrameCaptureResult) {
            if (!delivered.compareAndSet(false, true)) return
            onResult(result)
            cleanup()
        }

        handler.post {
            try {
                projection = projectionManager.getMediaProjection(resultCode, resultData)
                if (projection == null) {
                    deliver(FrameCaptureResult.Failure)
                    return@post
                }

                projection?.registerCallback(
                    object : MediaProjection.Callback() {
                        override fun onStop() {
                            if (!delivered.get()) {
                                deliver(FrameCaptureResult.Failure)
                            }
                        }
                    },
                    handler
                )

                val reader = ImageReader.newInstance(
                    screenSize.width,
                    screenSize.height,
                    PixelFormat.RGBA_8888,
                    MAX_IMAGES
                )
                imageReader = reader

                reader.setOnImageAvailableListener({ availableReader ->
                    val image = availableReader.acquireLatestImage() ?: return@setOnImageAvailableListener
                    availableReader.setOnImageAvailableListener(null, null)

                    val bitmap = runCatching {
                        image.useAsBitmap()
                    }.getOrNull()

                    image.close()

                    if (bitmap == null) {
                        deliver(FrameCaptureResult.Failure)
                    } else {
                        deliver(FrameCaptureResult.Success(bitmap))
                    }
                }, handler)

                virtualDisplay = projection?.createVirtualDisplay(
                    "ExeonScreenFrame",
                    screenSize.width,
                    screenSize.height,
                    screenSize.densityDpi,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                    reader.surface,
                    null,
                    handler
                )

                handler.postDelayed({
                    if (!delivered.get()) {
                        deliver(FrameCaptureResult.Failure)
                    }
                }, CAPTURE_TIMEOUT_MS)
            } catch (_: Throwable) {
                deliver(FrameCaptureResult.Failure)
            }
        }
    }

    private fun Image.useAsBitmap(): Bitmap {
        val plane = planes.firstOrNull() ?: error("No image plane")
        val buffer = plane.buffer
        val pixelStride = plane.pixelStride
        val rowStride = plane.rowStride
        val rowPadding = max(0, rowStride - pixelStride * width)
        val paddedWidth = width + rowPadding / pixelStride

        val paddedBitmap = Bitmap.createBitmap(
            paddedWidth,
            height,
            Bitmap.Config.ARGB_8888
        )
        paddedBitmap.copyPixelsFromBuffer(buffer)

        return if (paddedWidth == width) {
            paddedBitmap
        } else {
            Bitmap.createBitmap(paddedBitmap, 0, 0, width, height).also {
                paddedBitmap.recycle()
            }
        }
    }

    private fun currentScreenSize(): ScreenSize {
        val windowManager = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val densityDpi = appContext.resources.displayMetrics.densityDpi

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            ScreenSize(
                width = max(1, bounds.width()),
                height = max(1, bounds.height()),
                densityDpi = densityDpi
            )
        } else {
            @Suppress("DEPRECATION")
            val metrics = DisplayMetrics().also {
                windowManager.defaultDisplay.getRealMetrics(it)
            }
            ScreenSize(
                width = max(1, metrics.widthPixels),
                height = max(1, metrics.heightPixels),
                densityDpi = metrics.densityDpi
            )
        }
    }

    private data class ScreenSize(
        val width: Int,
        val height: Int,
        val densityDpi: Int
    )

    private companion object {
        const val MAX_IMAGES = 2
        const val CAPTURE_TIMEOUT_MS = 2_500L
    }
}
