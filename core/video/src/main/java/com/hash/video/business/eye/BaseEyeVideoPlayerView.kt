package com.hash.video.business.eye

import android.content.Context
import android.graphics.Color
import android.util.AttributeSet
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import com.hash.video.api.VideoMedia
import com.hash.video.api.VideoPlaybackState
import com.hash.video.api.VideoPlaybackStatus
import com.hash.video.api.isLoading
import com.hash.video.api.isSameSourceAs
import com.hash.video.ui.gesture.VideoGestureConfig
import com.hash.video.ui.player.BaseHashVideoPlayerView
import com.hash.video.ui.player.VideoDisplaySize

/** 开眼播放器共用的封面、暂停帧和手势配置。 */
@OptIn(UnstableApi::class)
abstract class BaseEyeVideoPlayerView internal constructor(
    context: Context,
    attrs: AttributeSet?,
    defStyleAttr: Int,
) : BaseHashVideoPlayerView(context, attrs, defStyleAttr) {

    private var hasDisplayedPlaybackFrame = false

    abstract val panel: BaseEyeVideoControlPanel

    protected val progressColor: Int = context.obtainStyledAttributes(
        attrs, intArrayOf(android.R.attr.progressTint), defStyleAttr, 0,
    ).let { style ->
        style.getColor(0, Color.WHITE).also { style.recycle() }
    }

    protected fun installEyeControlPanel() {
        installControlPanel(
            panel,
            gestureConfig = VideoGestureConfig(
                singleTapEnabled = true,
                doubleTapEnabled = true,
                seekEnabled = true,
                brightnessEnabled = true,
                volumeEnabled = true,
                longPressSpeed = 2f,
            ),
        )
    }

    // 内嵌高度在测量时计算，全屏尺寸由覆盖层约束。
    final override fun applyDisplaySize(size: VideoDisplaySize) = Unit

    override fun onMediaChanged(media: VideoMedia) {
        hasDisplayedPlaybackFrame = false
        setPosterCover(media)
        panel.setTitle(media.title)
    }

    override fun onPlaybackStateChanged(state: VideoPlaybackState) {
        val boundMedia = media ?: return
        if (!boundMedia.isSameSourceAs(state.media)) {
            val frame = pausedFrameFor(boundMedia)
            if (frame != null) showPosterFrame(frame) else showPosterCover()
            return
        }
        // 续播准备期间继续显示上次暂停帧，等真实画面接上。
        if (state.status.isLoading) {
            val frame = pausedFrameFor(boundMedia)
            if (frame != null) {
                showPosterFrame(frame)
                return
            }
        }
        when (state.status) {
            VideoPlaybackStatus.PLAYING,
            VideoPlaybackStatus.PAUSED,
            VideoPlaybackStatus.ENDED,
                -> hasDisplayedPlaybackFrame = true

            else -> Unit
        }
        if (hasDisplayedPlaybackFrame) hidePoster() else showPosterCover()
    }
}
