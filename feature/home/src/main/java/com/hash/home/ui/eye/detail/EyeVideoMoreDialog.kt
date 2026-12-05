package com.hash.home.ui.eye.detail

import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import com.hash.common.base.dialog.BaseDialog
import com.hash.home.R

/** 播放器更多菜单。当前仅展示入口与示例设置。 */
internal class EyeVideoMoreDialog(
    context: Context,
    onWindowClick: () -> Unit,
) : BaseDialog.Builder<EyeVideoMoreDialog>(context) {

    init {
        setContentView(R.layout.dialog_eye_video_more)
        setWidth(MATCH_PARENT)
        setHeight(WRAP_CONTENT)
        setGravity(Gravity.BOTTOM)
        setSwipeToDismissEnabled(true)
        setBackgroundDimAmount(0.45f)
        setCanceledOnTouchOutside(true)
        setOnClickListener(R.id.eye_more_window, object : BaseDialog.OnClickListener<View> {
            override fun onClick(dialog: BaseDialog?, view: View) = onWindowClick()
        })
    }
}
