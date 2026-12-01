package com.hash.video.ui.progress

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.view.Gravity
import android.view.LayoutInflater
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import com.hash.video.R
import java.util.Locale
import kotlin.math.roundToInt

/** 开眼详情页的细轨道进度条和时间显示。 */
@SuppressLint("ViewConstructor")
internal class EyeDetailVideoProgressView(context: Context, progressColor: Int) :
    BaseVideoProgressView(context), SeekBar.OnSeekBarChangeListener {
    private var currentDurationMs = 0L

    var onTrackingChanged: ((Boolean) -> Unit)? = null
    private val seekBar = (LayoutInflater.from(context)
        .inflate(R.layout.view_eye_detail_video_seek, this, false) as SeekBar).apply {
        val tint = ColorStateList.valueOf(progressColor)
        progressTintList = tint
        thumbTintList = tint
        max = PROGRESS_SCALE
        visibility = GONE
        setOnSeekBarChangeListener(this@EyeDetailVideoProgressView)
    }
    private val timeView = TextView(context).apply {
        id = R.id.video_time
        setTextColor(Color.WHITE)
        textSize = 11f
        gravity = Gravity.CENTER_VERTICAL
        setPadding(context.dp(4), 0, context.dp(4), 0)
        text = formatTimeLine(0L, 0L)
    }

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(seekBar, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
        addView(timeView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT))
    }

    override fun renderProgress(state: ProgressDisplayState) {
        currentDurationMs = state.durationMs
        seekBar.visibility = if (state.isAvailable) VISIBLE else GONE
        seekBar.isEnabled = state.isAvailable
        if (state.isAvailable) {
            seekBar.progress = state.positionMs.toProgress(state.durationMs)
            seekBar.secondaryProgress = state.bufferedPositionMs.toProgress(state.durationMs)
        } else {
            seekBar.progress = 0
            seekBar.secondaryProgress = 0
        }
        timeView.text = formatTimeLine(state.positionMs, state.durationMs)
    }

    override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
        if (fromUser) {
            dispatchUserSeekPreview(progress.toPositionMs(), currentDurationMs)
            timeView.text = formatTimeLine(progress.toPositionMs(), currentDurationMs)
        }
    }

    override fun onStartTrackingTouch(seekBar: SeekBar) {
        onTrackingChanged?.invoke(true)
    }

    override fun onStopTrackingTouch(seekBar: SeekBar) {
        dispatchUserSeek(seekBar.progress.toPositionMs(), currentDurationMs)
        onTrackingChanged?.invoke(false)
    }

    private fun Long.toProgress(durationMs: Long): Int = if (durationMs > 0L) {
        ((toFloat() / durationMs) * PROGRESS_SCALE).roundToInt().coerceIn(0, PROGRESS_SCALE)
    } else {
        0
    }

    private fun Int.toPositionMs(): Long = toLong() * currentDurationMs / PROGRESS_SCALE

    private fun formatTimeLine(positionMs: Long, durationMs: Long): String {
        return "${formatDuration(positionMs)} / ${formatDuration(durationMs)}"
    }

    private fun formatDuration(durationMs: Long): String {
        val totalSeconds = durationMs.coerceAtLeast(0L) / 1_000L
        val hours = totalSeconds / 3_600L
        val minutes = totalSeconds % 3_600L / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.ROOT, "%02d:%02d", minutes, seconds)
        }
    }

    private fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

    private companion object {
        const val PROGRESS_SCALE = 1_000
    }
}
