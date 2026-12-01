package com.hash.video.business.eye

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.hash.video.R
import kotlin.math.roundToInt

/** 开眼播放器的顶栏，布局返回、标题、更多和面板添加的操作。 */
internal class EyeVideoTopBar(context: Context) : LinearLayout(context) {

    private val backAction = createIconAction(R.drawable.ic_eye_video_back, R.string.video_back)
    private val moreAction = createIconAction(R.drawable.ic_eye_video_more, R.string.video_more)
    private val titleView = TextView(context).apply {
        id = R.id.video_eye_title
        setTextColor(Color.WHITE)
        textSize = 16f
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
    }
    private var listener: Listener? = null

    init {
        id = R.id.video_eye_top_bar
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPaddingRelative(dp(4), 0, dp(4), 0)
        background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(0x99000000.toInt(), Color.TRANSPARENT),
        )
        addView(backAction, LayoutParams(dp(48), dp(48)))
        addView(titleView, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        addView(moreAction, LayoutParams(dp(48), dp(48)))
        backAction.setOnClickListener { listener?.onBackClick() }
        moreAction.setOnClickListener { listener?.onMoreClick(it) }
    }

    fun setListener(listener: Listener) {
        this.listener = listener
    }

    fun setTitle(title: String) {
        titleView.text = title
    }

    fun addAction(view: View) {
        addView(view, indexOfChild(moreAction))
    }

    private fun createIconAction(@DrawableRes icon: Int, @StringRes label: Int) = ImageButton(context).apply {
        setImageResource(icon)
        imageTintList = ColorStateList.valueOf(Color.WHITE)
        background = null
        val padding = dp(12)
        setPadding(padding, padding, padding, padding)
        contentDescription = context.getString(label)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

    interface Listener {
        fun onBackClick()
        fun onMoreClick(anchor: View)
    }
}
