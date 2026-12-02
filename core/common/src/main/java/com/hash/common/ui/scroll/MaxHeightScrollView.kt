package com.hash.common.ui.scroll

import android.content.Context
import android.util.AttributeSet
import android.widget.ScrollView
import androidx.annotation.FloatRange
import androidx.core.content.withStyledAttributes
import com.hash.common.R
import kotlin.math.roundToInt

/** 将滚动容器的最大高度限制为当前窗口可用高度的一部分。 */
class MaxHeightScrollView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = android.R.attr.scrollViewStyle,
) : ScrollView(context, attrs, defStyleAttr) {

    /** 取值为 (0, 1]，默认 1。修改后会重新测量。 */
    @get:FloatRange(from = 0.0, to = 1.0, fromInclusive = false)
    var maxHeightRatio: Float = 1f
        set(@FloatRange(from = 0.0, to = 1.0, fromInclusive = false) value) {
            require(value > 0f && value <= 1f)
            if (field == value) return
            field = value
            requestLayout()
        }

    init {
        context.withStyledAttributes(attrs, R.styleable.MaxHeightScrollView, defStyleAttr) {
            maxHeightRatio = getFloat(R.styleable.MaxHeightScrollView_maxHeightRatio, maxHeightRatio)
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val heightDp = resources.configuration.screenHeightDp
        if (heightDp <= 0) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            return
        }

        val limit = (heightDp * resources.displayMetrics.density * maxHeightRatio).roundToInt().coerceAtLeast(1)
        val mode = MeasureSpec.getMode(heightMeasureSpec)
        val cappedHeightSpec = if (mode == MeasureSpec.UNSPECIFIED) {
            MeasureSpec.makeMeasureSpec(limit, MeasureSpec.AT_MOST)
        } else {
            MeasureSpec.makeMeasureSpec(minOf(limit, MeasureSpec.getSize(heightMeasureSpec)), mode)
        }
        super.onMeasure(widthMeasureSpec, cappedHeightSpec)
    }
}
