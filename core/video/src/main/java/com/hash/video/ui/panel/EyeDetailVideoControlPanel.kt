package com.hash.video.ui.panel

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.Animatable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import com.hash.video.R
import com.hash.video.api.VideoPlaybackState
import com.hash.video.api.VideoPlaybackStatus
import com.hash.video.api.isLoading
import com.hash.video.api.isPlaying
import com.hash.video.ui.bottombar.EyeDetailVideoBottomBar
import com.hash.video.ui.gesture.VideoGestureEvent
import com.hash.video.ui.interaction.VideoInteractionIntent
import kotlin.math.roundToInt

/** 开眼详情页的控制面板，负责加载提示、播放操作和底栏布局。 */
internal class EyeDetailVideoControlPanel(context: Context) : AbstractVideoControlPanel(context) {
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
    private val centerPlayAction = ImageButton(context).apply {
        id = R.id.video_play_action
        setImageResource(R.drawable.ic_video_play)
        imageTintList = ColorStateList.valueOf(Color.WHITE)
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(0x66000000)
        }
        val padding = dp(CENTER_ACTION_SIZE_DP / 4)
        setPadding(padding, padding, padding, padding)
        isFocusable = true
    }
    private val bottomBar = EyeDetailVideoBottomBar(context)

    init {
        addView(loadingView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        addView(errorMessageView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        addView(centerPlayAction, LayoutParams(dp(CENTER_ACTION_SIZE_DP), dp(CENTER_ACTION_SIZE_DP), Gravity.CENTER))
        addView(bottomBar, LayoutParams(LayoutParams.MATCH_PARENT, dp(CONTROL_HEIGHT_DP), Gravity.BOTTOM))
        centerPlayAction.setOnClickListener { dispatchIntent(VideoInteractionIntent.TogglePlayback) }
        errorMessageView.setOnClickListener { dispatchIntent(VideoInteractionIntent.TogglePlayback) }
        bottomBar.setListener(object : EyeDetailVideoBottomBar.Listener {
            override fun onTogglePlayback() = dispatchIntent(VideoInteractionIntent.TogglePlayback)
            override fun onSeek(positionMs: Long) = dispatchIntent(VideoInteractionIntent.SeekTo(positionMs))
        })
    }

    override fun toggleControls() {
        bottomBar.visibility = if (bottomBar.visibility == VISIBLE) GONE else VISIBLE
    }

    override fun render(state: VideoPlaybackState, hasMedia: Boolean) {
        val status = state.status
        val errorMessage = state.errorMessage.takeIf { status == VideoPlaybackStatus.ERROR }
        loadingView.visibility = if (status.isLoading) VISIBLE else GONE
        errorMessageView.visibility = if (errorMessage != null) VISIBLE else GONE
        errorMessageView.text = errorMessage.orEmpty()
        errorMessageView.contentDescription = errorMessage?.let { "$it，点击重试" }
        centerPlayAction.visibility =
            if (hasMedia && !status.isLoading && !status.isPlaying && errorMessage == null) VISIBLE else GONE
        centerPlayAction.contentDescription = context.getString(
            if (status.isPlaying) R.string.video_pause else R.string.video_play,
        )
        bottomBar.render(state, hasMedia)
    }

    override fun onGesture(event: VideoGestureEvent) {
        when (event) {
            is VideoGestureEvent.SeekPreview -> {
                bottomBar.visibility = VISIBLE
                bottomBar.renderSeekPreview(event.positionMs, event.durationMs)
            }
            is VideoGestureEvent.SeekPreviewEnd -> bottomBar.endSeekPreview()
            VideoGestureEvent.SeekPreviewCancel -> bottomBar.cancelSeekPreview()
            else -> Unit
        }
    }

    override fun onDetachedFromWindow() {
        (loadingView.indeterminateDrawable as? Animatable)?.stop()
        super.onDetachedFromWindow()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

    private companion object {
        const val CENTER_ACTION_SIZE_DP = 64
        const val CONTROL_HEIGHT_DP = 56
    }
}
