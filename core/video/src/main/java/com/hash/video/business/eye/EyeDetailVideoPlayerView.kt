package com.hash.video.business.eye

import android.content.Context
import android.util.AttributeSet
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import com.hash.video.api.VideoMedia

/** 开眼详情页的内嵌播放器。 */
@OptIn(UnstableApi::class)
class EyeDetailVideoPlayerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : BaseEyeVideoPlayerView(context, attrs, defStyleAttr) {

    override val panel = EyeDetailVideoControlPanel(context, progressColor)

    /** 限制内嵌播放器高度，为简介和评论留出空间。 */
    var maxDisplayHeightPx: Int? = null
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
        }

    init {
        installEyeControlPanel()
    }

    override fun onMediaChanged(media: VideoMedia) {
        super.onMediaChanged(media)
        requestLayout()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val boundMedia = media
        val width = MeasureSpec.getSize(widthMeasureSpec)
        if (boundMedia == null || width == 0 || MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.EXACTLY) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            return
        }
        // 旋转返回时，View.width 可能仍是上次布局的宽度，测量规格才是当前可用宽度。
        val naturalHeight = resolveDisplaySize(width, 0, boundMedia).height
        val maxHeight = maxDisplayHeightPx?.takeIf { it > 0 } ?: naturalHeight
        val height = resolveSize(naturalHeight.coerceAtMost(maxHeight), heightMeasureSpec)
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY))
    }
}
