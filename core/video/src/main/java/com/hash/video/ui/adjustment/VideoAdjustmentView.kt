package com.hash.video.ui.adjustment

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import com.hash.video.R
import kotlin.math.roundToInt

/** 展示当前亮度或音量比例，并在调节完成后自动隐藏。 */
@SuppressLint("ViewConstructor")
class VideoAdjustmentView(context: Context, @ColorInt progressColor: Int) : LinearLayout(context) {

    private val iconView = ImageView(context).apply {
        id = R.id.video_adjustment_icon
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    private val labelView = TextView(context).apply {
        id = R.id.video_adjustment_label
        setTextColor(Color.WHITE)
        textSize = 12f
    }
    private val valueView = TextView(context).apply {
        id = R.id.video_adjustment_value
        setTextColor(Color.WHITE)
        textSize = 13f
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        fontFeatureSettings = "tnum"
    }
    private val progressView = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
        id = R.id.video_adjustment_progress
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        isIndeterminate = false
        max = 100
        setPadding(0, 0, 0, 0)
        progressDrawable = context.getDrawable(R.drawable.bg_eye_detail_seek_track)
        progressTintList = ColorStateList.valueOf(progressColor)
    }
    private val hideTask = Runnable { isVisible = false }
    @DrawableRes private var currentIcon = 0

    init {
        id = R.id.video_adjustment
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setBackgroundResource(R.drawable.bg_eye_detail_adjustment)
        setPadding(dp(14), dp(10), dp(14), dp(10))
        visibility = GONE

        val textRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(labelView, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
            addView(valueView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        }
        val details = LinearLayout(context).apply {
            orientation = VERTICAL
            addView(textRow, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
            addView(progressView, LayoutParams(LayoutParams.MATCH_PARENT, dp(3)).apply {
                topMargin = dp(6)
            })
        }
        addView(iconView, LayoutParams(dp(24), dp(24)))
        addView(details, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = dp(12)
        })
    }

    /** [level] 为 0～1 的亮度比例，传入 null 时隐藏提示。 */
    fun showBrightness(level: Float?, autoHide: Boolean = true) = showLevel(
        R.drawable.ic_eye_detail_adjustment_brightness, R.string.video_adjustment_brightness, level, autoHide,
    )

    /** [level] 为 0～1 的音量比例，传入 null 时隐藏提示。 */
    fun showVolume(level: Float?, autoHide: Boolean = true) = showLevel(
        R.drawable.ic_eye_detail_adjustment_volume, R.string.video_adjustment_volume, level, autoHide,
    )

    private fun showLevel(@DrawableRes icon: Int, @StringRes label: Int, level: Float?, autoHide: Boolean) {
        removeCallbacks(hideTask)
        if (level == null) {
            isVisible = false
            return
        }
        if (currentIcon != icon) {
            currentIcon = icon
            iconView.setImageResource(icon)
            labelView.setText(label)
        }
        val percent = (level.coerceIn(0f, 1f) * 100).roundToInt()
        valueView.text = context.getString(R.string.video_adjustment_percent, percent)
        progressView.progress = percent
        isVisible = true
        if (autoHide) postDelayed(hideTask, HIDE_DELAY_MS)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(hideTask)
        isVisible = false
        super.onDetachedFromWindow()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

    private companion object {
        const val HIDE_DELAY_MS = 600L
    }
}
