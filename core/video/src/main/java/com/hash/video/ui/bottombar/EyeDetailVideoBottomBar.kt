package com.hash.video.ui.bottombar

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.view.Gravity
import android.widget.ImageButton
import android.widget.LinearLayout
import com.hash.video.R
import com.hash.video.api.VideoPlaybackState
import com.hash.video.api.VideoPlaybackStatus
import com.hash.video.api.isFinished
import com.hash.video.api.isPlaying
import com.hash.video.ui.progress.EyeDetailVideoProgressView
import kotlin.math.roundToInt

/** 开眼详情页的底部操作栏，负责播放按钮、进度与横竖屏入口的布局。 */
@SuppressLint("ViewConstructor")
internal class EyeDetailVideoBottomBar(context: Context, progressColor: Int) : LinearLayout(context) {

    private val playbackAction = createIconAction(R.drawable.ic_eye_detail_control_play).apply {
        id = R.id.video_play_toggle
    }
    private val progressControl = EyeDetailVideoProgressView(context, progressColor)
    private val landscapeAction = createIconAction(R.drawable.ic_eye_detail_control_landscape).apply {
        contentDescription = context.getString(R.string.video_landscape)
    }
    private val portraitAction = createIconAction(R.drawable.ic_eye_detail_control_portrait).apply {
        contentDescription = context.getString(R.string.video_portrait)
    }
    private var listener: Listener? = null

    init {
        id = R.id.video_embedded_controls
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(context.dp(4), 0, context.dp(4), 0)
        addView(playbackAction, actionLayoutParams())
        addView(progressControl, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
        addView(landscapeAction, actionLayoutParams())
        addView(portraitAction, actionLayoutParams())
        playbackAction.setOnClickListener { listener?.onTogglePlayback() }
        progressControl.setSeekListener { listener?.onSeek(it) }
        progressControl.onTrackingChanged = { listener?.onSeekTrackingChanged(it) }
    }

    fun setListener(listener: Listener) {
        this.listener = listener
    }

    fun render(state: VideoPlaybackState, hasMedia: Boolean) {
        val status = state.status
        playbackAction.visibility = if (hasMedia) VISIBLE else GONE
        playbackAction.setImageResource(
            if (status.isPlaying) R.drawable.ic_eye_detail_control_pause else R.drawable.ic_eye_detail_control_play,
        )
        playbackAction.contentDescription = context.getString(status.playbackActionDescription())
        progressControl.renderProgress(state.progress)
    }

    fun renderSeekPreview(positionMs: Long, durationMs: Long) =
        progressControl.renderSeekPreview(positionMs, durationMs)

    fun endSeekPreview() = progressControl.endSeekPreview()

    fun cancelSeekPreview() = progressControl.cancelSeekPreview()

    private fun VideoPlaybackStatus.playbackActionDescription(): Int = when {
        isPlaying -> R.string.video_pause
        isFinished -> R.string.video_replay
        this == VideoPlaybackStatus.ERROR -> R.string.video_retry
        else -> R.string.video_play
    }

    private fun createIconAction(iconRes: Int): ImageButton = ImageButton(context).apply {
        setImageResource(iconRes)
        imageTintList = ColorStateList.valueOf(Color.WHITE)
        background = null
        val padding = context.dp((ACTION_SIZE_DP - ICON_SIZE_DP) / 2)
        setPadding(padding, padding, padding, padding)
        isClickable = true
        isFocusable = true
    }

    private fun actionLayoutParams() = LayoutParams(context.dp(ACTION_SIZE_DP), context.dp(ACTION_SIZE_DP))

    private fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

    private companion object {
        const val ACTION_SIZE_DP = 40
        const val ICON_SIZE_DP = 24
    }

    interface Listener {
        fun onTogglePlayback()
        fun onSeek(positionMs: Long)
        fun onSeekTrackingChanged(isTracking: Boolean)
    }
}
