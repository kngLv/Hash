package com.hash.video.business.eye

import android.content.Context
import android.util.AttributeSet
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi

/** 开眼横屏和竖屏共用的全屏播放器，尺寸由详情页的覆盖层决定。 */
@OptIn(UnstableApi::class)
class EyeFullscreenVideoPlayerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : BaseEyeVideoPlayerView(context, attrs, defStyleAttr) {

    override val panel = EyeFullscreenVideoControlPanel(context, progressColor)

    init {
        installEyeControlPanel()
    }
}
