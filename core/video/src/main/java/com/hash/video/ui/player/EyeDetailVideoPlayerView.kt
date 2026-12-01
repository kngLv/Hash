package com.hash.video.ui.player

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
import com.hash.video.ui.panel.EyeDetailVideoControlPanel

/** 开眼视频详情页使用的播放器，控制面板和手势在这里配置。 */
@OptIn(UnstableApi::class)
class EyeDetailVideoPlayerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : BaseHashVideoPlayerView(context, attrs, defStyleAttr) {

    private var hasDisplayedPlaybackFrame = false

    /** 开眼详情页的控制面板。 */
    val panel: EyeDetailVideoControlPanel

    /** 限制竖屏视频在详情页的显示高度，为简介和评论留出空间。 */
    var maxDisplayHeightPx: Int? = null
        set(value) {
            if (field == value) return
            field = value
            refreshDisplaySize()
        }

    init {
        val style = context.obtainStyledAttributes(
            attrs,
            intArrayOf(android.R.attr.progressTint),
            defStyleAttr,
            0
        )
        val progressColor = style.getColor(0, Color.WHITE)
        style.recycle()
        panel = EyeDetailVideoControlPanel(
            context = context,
            progressColor = progressColor,
        )
        installControlPanel(
            panel,
            gestureConfig = VideoGestureConfig(
                singleTapEnabled = true,
                doubleTapEnabled = true,
                seekEnabled = true,
                brightnessEnabled = true,
                volumeEnabled = true,
            ),
        )
    }

    override fun resolveDisplaySize(
        containerWidth: Int,
        containerHeight: Int,
        media: VideoMedia,
    ): VideoDisplaySize {
        val size = super.resolveDisplaySize(containerWidth, containerHeight, media)
        val limit = maxDisplayHeightPx?.takeIf { it > 0 } ?: return size
        return size.copy(height = size.height.coerceAtMost(limit))
    }

    override fun onMediaChanged(media: VideoMedia) {
        hasDisplayedPlaybackFrame = false
        setPosterCover(media)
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
