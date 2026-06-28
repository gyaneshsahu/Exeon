package com.exeon.factcheck.capture

import android.graphics.Bitmap

sealed interface FrameCaptureResult {
    data class Success(val bitmap: Bitmap) : FrameCaptureResult
    data object Failure : FrameCaptureResult
}
