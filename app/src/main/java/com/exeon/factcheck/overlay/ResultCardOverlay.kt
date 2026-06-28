package com.exeon.factcheck.overlay

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.math.roundToInt

class ResultCardOverlay(
    context: Context,
    initialMessage: String,
    private val onClose: () -> Unit,
    private val onStopVerificationMode: () -> Unit
) : LinearLayout(context) {
    private val messageView = TextView(context).apply {
        textSize = 15f
        setTextColor(Color.parseColor("#506078"))
        setLineSpacing(dp(2).toFloat(), 1f)
    }

    init {
        messageView.text = initialMessage
        orientation = VERTICAL
        elevation = dp(16).toFloat()
        setPadding(dp(20), dp(18), dp(20), dp(16))
        background = GradientDrawable().apply {
            cornerRadius = dp(22).toFloat()
            setColor(Color.argb(246, 255, 255, 255))
            setStroke(dp(1), Color.argb(70, 23, 32, 51))
        }

        addView(
            TextView(context).apply {
                text = "Fact Check"
                textSize = 20f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor("#172033"))
            }
        )

        addView(
            ScrollView(context).apply {
                setPadding(0, dp(8), 0, dp(16))
                addView(
                    messageView,
                    LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
                )
            },
            LayoutParams(LayoutParams.MATCH_PARENT, dp(180))
        )

        addView(
            LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.END

                addView(
                    Button(context).apply {
                        text = "Stop Verification Mode"
                        isAllCaps = false
                        setOnClickListener {
                            onStopVerificationMode()
                        }
                    }
                )

                addView(
                    Button(context).apply {
                        text = "Close"
                        isAllCaps = false
                        setOnClickListener {
                            onClose()
                        }
                    },
                    LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                        leftMargin = dp(8)
                    }
                )
            },
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        )
    }

    fun updateMessage(message: String) {
        messageView.text = message
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).roundToInt()
    }
}
