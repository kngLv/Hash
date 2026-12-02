package com.hash.video.business.eye

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.Animatable
import android.graphics.drawable.ClipDrawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.annotation.IdRes
import androidx.annotation.StringRes
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.isVisible
import com.hash.video.R
import com.hash.video.api.VideoPlaybackState
import com.hash.video.api.VideoPlaybackStatus
import com.hash.video.api.isLoading
import com.hash.video.ui.adjustment.VideoAdjustmentView
import com.hash.video.ui.gesture.VideoGestureEvent
import com.hash.video.ui.gesture.VideoGesturePhase
import com.hash.video.ui.interaction.VideoInteractionIntent
import com.hash.video.ui.panel.AbstractVideoControlPanel
import kotlin.math.roundToInt

/** 开眼控制面板共用的播放操作、进度和手势反馈。 */
@SuppressLint("ViewConstructor")
abstract class BaseEyeVideoControlPanel internal constructor(
    context: Context,
    progressColor: Int,
    @IdRes bottomBarId: Int,
) : AbstractVideoControlPanel(context) {
    /** 左侧竖滑的位移和阶段，回调返回调节后的亮度比例。 */
    var onBrightnessGesture: ((Float, VideoGesturePhase) -> Float?)? = null

    /** 右侧竖滑的位移和阶段，回调返回调节后的音量比例。 */
    var onVolumeGesture: ((Float, VideoGesturePhase) -> Float?)? = null

    var onBackClick: (() -> Unit)? = null
    var onMoreClick: ((View) -> Unit)? = null

    /** 视频加载时显示的居中指示器。 */
    private val loadingView = ProgressBar(context).apply {
        id = R.id.video_loading
        visibility = GONE
        isIndeterminate = true
    }

    /** 显示播放错误，点击可重试。 */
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

    /** 常驻的底部细进度线，只展示实际播放进度。 */
    private val progressLine = View(context).apply {
        id = R.id.video_eye_detail_progress_line
        background = playedProgress
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    /** 顶部操作栏，显示返回、视频标题、更多及自定义操作。 */
    private val topBar = EyeVideoTopBar(context).apply { visibility = GONE }

    /** 底部操作栏，提供播放、暂停、进度拖动及自定义操作。 */
    private val bottomBar = EyeVideoBottomBar(context, progressColor).apply {
        id = bottomBarId
        visibility = GONE
    }
    private val hideControlsTask = Runnable { setControlsVisible(false) }

    /** 居中显示亮度或音量调节结果。 */
    private val adjustment = VideoAdjustmentView(context, progressColor)

    /** 长按倍速期间显示的提示。 */
    private val speedBoostHint = TextView(context).apply {
        visibility = GONE
        setTextColor(Color.WHITE)
        textSize = 14f
        background = GradientDrawable().apply {
            cornerRadius = dp(16).toFloat()
            setColor(0xAA000000.toInt())
        }
        setPadding(dp(14), dp(6), dp(14), dp(6))
    }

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
        addView(adjustment, LayoutParams(dp(ADJUSTMENT_WIDTH_DP), LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        addView(topBar, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.TOP))
        addView(speedBoostHint, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        errorMessageView.setOnClickListener { dispatchIntent(VideoInteractionIntent.TogglePlayback) }
        topBar.setListener(object : EyeVideoTopBar.Listener {
            override fun onBackClick() {
                this@BaseEyeVideoControlPanel.onBackClick?.invoke()
            }

            override fun onMoreClick(anchor: View) {
                this@BaseEyeVideoControlPanel.onMoreClick?.invoke(anchor)
            }
        })
        bottomBar.setListener(object : EyeVideoBottomBar.Listener {
            override fun onTogglePlayback() {
                dispatchIntent(VideoInteractionIntent.TogglePlayback)
                scheduleControlsHide()
            }

            override fun onSeek(positionMs: Long) = dispatchIntent(VideoInteractionIntent.SeekTo(positionMs))

            override fun onSeekTrackingChanged(isTracking: Boolean) {
                if (isTracking) removeCallbacks(hideControlsTask) else scheduleControlsHide()
            }
        })
    }

    protected fun addBottomAction(@DrawableRes icon: Int, @StringRes label: Int, onClick: () -> Unit) =
        bottomBar.addAction(icon, label, onClick)

    /** 依次把自定义 View 加在标题和更多按钮之间。 */
    protected fun addTopAction(view: View) = topBar.addAction(view)

    internal fun setTitle(title: String) = topBar.setTitle(title)

    override fun toggleControls() {
        if (bottomBar.isVisible) {
            hideControls()
        } else {
            setControlsVisible(true)
            scheduleControlsHide()
        }
    }

    fun hideControls() {
        removeCallbacks(hideControlsTask)
        setControlsVisible(false)
    }

    private fun setControlsVisible(visible: Boolean) {
        bottomBar.isVisible = visible
        topBar.isVisible = visible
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
            is VideoGestureEvent.SpeedBoostStart -> {
                speedBoostHint.text = context.getString(R.string.video_temporary_speed, event.speed)
                speedBoostHint.isVisible = true
            }
            VideoGestureEvent.SpeedBoostEnd -> speedBoostHint.isVisible = false
            is VideoGestureEvent.SeekPreview -> {
                removeCallbacks(hideControlsTask)
                setControlsVisible(true)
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
            is VideoGestureEvent.BrightnessAdjustment -> adjustment.showBrightness(
                level = onBrightnessGesture?.invoke(event.delta, event.phase)
                    .takeUnless { event.phase == VideoGesturePhase.CANCEL },
                autoHide = event.phase == VideoGesturePhase.END,
            )
            is VideoGestureEvent.VolumeAdjustment -> adjustment.showVolume(
                level = onVolumeGesture?.invoke(event.delta, event.phase)
                    .takeUnless { event.phase == VideoGesturePhase.CANCEL },
                autoHide = event.phase == VideoGesturePhase.END,
            )
            else -> Unit
        }
    }

    override fun onDetachedFromWindow() {
        hideControls()
        (loadingView.indeterminateDrawable as? Animatable)?.stop()
        super.onDetachedFromWindow()
    }

    private fun scheduleControlsHide() {
        removeCallbacks(hideControlsTask)
        if (bottomBar.isVisible) postDelayed(hideControlsTask, CONTROLS_HIDE_DELAY_MS)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

    private companion object {
        const val CONTROL_HEIGHT_DP = 40
        const val PROGRESS_LINE_HEIGHT_DP = 2
        const val CONTROLS_HIDE_DELAY_MS = 4_000L
        const val ADJUSTMENT_WIDTH_DP = 180
    }
}
