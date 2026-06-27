package com.exeon.factcheck.overlay

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.widget.FrameLayout
import android.widget.ImageView
import com.exeon.factcheck.R
import kotlin.math.abs
import kotlin.math.roundToInt

class BubbleView(context: Context) : FrameLayout(context) {
    interface Listener {
        fun onBubbleTap()
        fun onBubbleDragBy(deltaX: Int, deltaY: Int)
        fun onBubbleDragFinished()
    }

    var listener: Listener? = null

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var downRawX = 0f
    private var downRawY = 0f
    private var lastRawX = 0f
    private var lastRawY = 0f
    private var isDragging = false

    init {
        isClickable = true
        contentDescription = "Exeon fact-check bubble"
        alpha = 0.88f
        elevation = dp(8).toFloat()
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.argb(88, 255, 255, 255))
            setStroke(dp(1), Color.argb(170, 255, 255, 255))
        }

        addView(
            ImageView(context).apply {
                setImageResource(R.drawable.ic_bubble_check)
                alpha = 0.92f
            },
            LayoutParams(dp(22), dp(22)).apply {
                gravity = android.view.Gravity.CENTER
            }
        )
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                downRawX = event.rawX
                downRawY = event.rawY
                lastRawX = event.rawX
                lastRawY = event.rawY
                isDragging = false
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val totalDx = event.rawX - downRawX
                val totalDy = event.rawY - downRawY
                if (abs(totalDx) > touchSlop || abs(totalDy) > touchSlop) {
                    isDragging = true
                }

                val deltaX = (event.rawX - lastRawX).roundToInt()
                val deltaY = (event.rawY - lastRawY).roundToInt()
                if (deltaX != 0 || deltaY != 0) {
                    listener?.onBubbleDragBy(deltaX, deltaY)
                }

                lastRawX = event.rawX
                lastRawY = event.rawY
                return true
            }

            MotionEvent.ACTION_UP -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                if (isDragging) {
                    listener?.onBubbleDragFinished()
                } else {
                    performClick()
                    listener?.onBubbleTap()
                }
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                if (isDragging) listener?.onBubbleDragFinished()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).roundToInt()
    }
}
