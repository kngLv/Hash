package com.hash.video.ui.panel

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.Animatable
import android.graphics.drawable.ClipDrawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.isVisible
import com.hash.video.R
import com.hash.video.api.VideoPlaybackState
import com.hash.video.api.VideoPlaybackStatus
import com.hash.video.api.isLoading
import com.hash.video.ui.bottombar.EyeDetailVideoBottomBar
import com.hash.video.ui.gesture.VideoGestureEvent
import com.hash.video.ui.gesture.VideoGesturePhase
import com.hash.video.ui.interaction.VideoInteractionIntent
import kotlin.math.roundToInt

/** 开眼详情页的控制面板，负责加载提示、播放操作和底栏布局。 */
@SuppressLint("ViewConstructor")
class EyeDetailVideoControlPanel internal constructor(
    context: Context,
    progressColor: Int,
) : AbstractVideoControlPanel(context) {
    /** 左侧竖滑的位移和阶段，回调返回调节后的亮度比例。 */
    var onBrightnessGesture: ((Float, VideoGesturePhase) -> Float?)? = null

    /** 右侧竖滑的位移和阶段，回调返回调节后的音量比例。 */
    var onVolumeGesture: ((Float, VideoGesturePhase) -> Float?)? = null

    private val loadingView = ProgressBar(context).apply {
        id = R.id.video_loading
        visibility = GONE
        isIndeterminate = true
    }
    private val errorMessageView = TextView(context).apply {
        id = R.id.video_error_message
        visibility = GONE
        setTextColor(Color.WHITE)
        textSize = 14f
        gravity = Gravity.CENTER
        background = GradientDrawable().apply {
            cornerRadius = dp(8).toFloat()
            setColor(0xAA000000.toInt())
        }
        setPadding(dp(16), dp(10), dp(16), dp(10))
        isFocusable = true
    }
    private val playedProgress =
        ClipDrawable(progressColor.toDrawable(), Gravity.START, ClipDrawable.HORIZONTAL)
    private val progressLine = View(context).apply {
        id = R.id.video_eye_detail_progress_line
        background = playedProgress
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    private val bottomBar = EyeDetailVideoBottomBar(context, progressColor).apply { visibility = GONE }
    private val hideControls = Runnable { bottomBar.isVisible = false }
    private val adjustment = LayoutInflater.from(context)
        .inflate(R.layout.view_eye_detail_video_adjustment, this, false)
    private val adjustmentIcon = adjustment.findViewById<ImageView>(R.id.video_adjustment_icon)
    private val adjustmentLabel = adjustment.findViewById<TextView>(R.id.video_adjustment_label)
    private val adjustmentValue = adjustment.findViewById<TextView>(R.id.video_adjustment_value)
    private val adjustmentProgress = adjustment.findViewById<ProgressBar>(R.id.video_adjustment_progress)
    private val hideAdjustment = Runnable { adjustment.isVisible = false }
    @DrawableRes private var currentAdjustmentIcon = 0

    init {
        addView(loadingView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        addView(errorMessageView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        addView(progressLine, LayoutParams(LayoutParams.MATCH_PARENT, dp(PROGRESS_LINE_HEIGHT_DP), Gravity.BOTTOM))
        addView(
            bottomBar,
            LayoutParams(LayoutParams.MATCH_PARENT, dp(CONTROL_HEIGHT_DP), Gravity.BOTTOM).apply {
                bottomMargin = dp(PROGRESS_LINE_HEIGHT_DP)
            },
        )
        adjustmentProgress.progressTintList = ColorStateList.valueOf(progressColor)
        addView(adjustment)
        errorMessageView.setOnClickListener { dispatchIntent(VideoInteractionIntent.TogglePlayback) }
        bottomBar.setListener(object : EyeDetailVideoBottomBar.Listener {
            override fun onTogglePlayback() {
                dispatchIntent(VideoInteractionIntent.TogglePlayback)
                scheduleControlsHide()
            }

            override fun onSeek(positionMs: Long) = dispatchIntent(VideoInteractionIntent.SeekTo(positionMs))

            override fun onSeekTrackingChanged(isTracking: Boolean) {
                if (isTracking) removeCallbacks(hideControls) else scheduleControlsHide()
            }
        })
    }

    override fun toggleControls() {
        if (bottomBar.isVisible) {
            removeCallbacks(hideControls)
            hideControls.run()
        } else {
            bottomBar.isVisible = true
            scheduleControlsHide()
        }
    }

    override fun render(state: VideoPlaybackState, hasMedia: Boolean) {
        val status = state.status
        val errorMessage = state.errorMessage.takeIf { status == VideoPlaybackStatus.ERROR }
        loadingView.visibility = if (status.isLoading) VISIBLE else GONE
        errorMessageView.visibility = if (errorMessage != null) VISIBLE else GONE
        errorMessageView.text = errorMessage.orEmpty()
        errorMessageView.contentDescription = errorMessage?.let { "$it，点击重试" }
        playedProgress.level = (state.progress.fraction * 10_000).roundToInt()
        bottomBar.render(state, hasMedia)
    }

    override fun onGesture(event: VideoGestureEvent) {
        when (event) {
            is VideoGestureEvent.SeekPreview -> {
                removeCallbacks(hideControls)
                bottomBar.isVisible = true
                bottomBar.renderSeekPreview(event.positionMs, event.durationMs)
            }
            is VideoGestureEvent.SeekPreviewEnd -> {
                bottomBar.endSeekPreview()
                scheduleControlsHide()
            }
            VideoGestureEvent.SeekPreviewCancel -> {
                bottomBar.cancelSeekPreview()
                scheduleControlsHide()
            }
            is VideoGestureEvent.BrightnessAdjustment -> renderAdjustment(
                R.drawable.ic_eye_detail_adjustment_brightness,
                R.string.video_adjustment_brightness,
                event.phase,
                onBrightnessGesture?.invoke(event.delta, event.phase),
            )
            is VideoGestureEvent.VolumeAdjustment -> renderAdjustment(
                R.drawable.ic_eye_detail_adjustment_volume,
                R.string.video_adjustment_volume,
                event.phase,
                onVolumeGesture?.invoke(event.delta, event.phase),
            )
            else -> Unit
        }
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(hideAdjustment)
        hideAdjustment.run()
        removeCallbacks(hideControls)
        hideControls.run()
        (loadingView.indeterminateDrawable as? Animatable)?.stop()
        super.onDetachedFromWindow()
    }

    private fun renderAdjustment(
        @DrawableRes icon: Int,
        @StringRes label: Int,
        phase: VideoGesturePhase,
        level: Float?,
    ) {
        removeCallbacks(hideAdjustment)
        if (phase == VideoGesturePhase.CANCEL || level == null) {
            hideAdjustment.run()
            return
        }
        val percent = (level.coerceIn(0f, 1f) * 100).roundToInt()
        if (currentAdjustmentIcon != icon) {
            currentAdjustmentIcon = icon
            adjustmentIcon.setImageResource(icon)
            adjustmentLabel.setText(label)
        }
        adjustmentValue.text = context.getString(R.string.video_adjustment_percent, percent)
        adjustmentProgress.progress = percent
        adjustment.isVisible = true
        if (phase == VideoGesturePhase.END) postDelayed(hideAdjustment, ADJUSTMENT_HIDE_DELAY_MS)
    }

    private fun scheduleControlsHide() {
        removeCallbacks(hideControls)
        if (bottomBar.isVisible) postDelayed(hideControls, CONTROLS_HIDE_DELAY_MS)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

    private companion object {
        const val CONTROL_HEIGHT_DP = 40
        const val PROGRESS_LINE_HEIGHT_DP = 2
        const val CONTROLS_HIDE_DELAY_MS = 4_000L
        const val ADJUSTMENT_HIDE_DELAY_MS = 600L
    }
}
