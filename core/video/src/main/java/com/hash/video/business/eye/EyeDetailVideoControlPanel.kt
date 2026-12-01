package com.hash.video.business.eye

import android.annotation.SuppressLint
import android.content.Context
import com.hash.video.R

/** 开眼详情页的控制面板，提供横屏和竖屏全屏入口。 */
@SuppressLint("ViewConstructor")
class EyeDetailVideoControlPanel internal constructor(context: Context, progressColor: Int) :
    BaseEyeVideoControlPanel(context, progressColor, R.id.video_embedded_controls) {

    var onLandscapeClick: (() -> Unit)? = null
    var onPortraitClick: (() -> Unit)? = null

    init {
        addBottomAction(R.drawable.ic_eye_detail_control_landscape, R.string.video_landscape) {
            onLandscapeClick?.invoke()
        }
        addBottomAction(R.drawable.ic_eye_detail_control_portrait, R.string.video_portrait) {
            onPortraitClick?.invoke()
        }
    }
}
