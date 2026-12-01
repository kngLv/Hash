package com.hash.video.business.eye

import android.annotation.SuppressLint
import android.content.Context
import com.hash.video.R

/** 开眼全屏控制面板，底栏提供返回详情页的入口。 */
@SuppressLint("ViewConstructor")
class EyeFullscreenVideoControlPanel internal constructor(context: Context, progressColor: Int) :
    BaseEyeVideoControlPanel(context, progressColor, R.id.video_fullscreen_controls) {

    init {
        addBottomAction(R.drawable.ic_eye_fullscreen_return, R.string.video_return_to_detail) {
            onBackClick?.invoke()
        }
    }
}
