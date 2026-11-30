package com.hash.home.ui.eye.adapter.item

import android.view.View
import android.widget.FrameLayout
import androidx.constraintlayout.widget.ConstraintLayout
import com.hash.common.utils.image.LoadOptions
import com.hash.home.ui.eye.model.EyeVideo
import java.util.Locale

internal val eyeCoverOptions = LoadOptions.Builder()
    .roundedRadiusDp(16)
    .centerCrop()
    .crossFade()
    .clearOnLoadFailed(true)
    .build()

internal val eyeAvatarOptions = LoadOptions.Builder()
    .circleCrop()
    .centerCrop()
    .clearOnLoadFailed(true)
    .build()

internal val eyeDetailCoverOptions = LoadOptions.Builder()
    .centerCrop()
    .roundedRadiusDp(8)
    .clearOnLoadFailed(true)
    .build()

/** 组合视频分类、栏目和精选标识，作为卡片的辅助信息。 */
internal fun EyeVideo.metaText(publisher: String? = null): String = buildList {
    category?.takeIf(String::isNotBlank)?.let { add("#$it") }
    publisher?.takeIf(String::isNotBlank)?.let(::add)
    if (library == "DAILY") add("开眼精选")
}.joinToString(" · ")

/** 卡片左上角仅展示一个最重要的运营标识。 */
internal fun EyeVideo.cardLabel(): String = when {
    isAd -> "广告"
    labels.firstOrNull()?.text?.isNotBlank() == true -> labels.first().text.orEmpty()
    library == "DAILY" -> "每日精选"
    else -> ""
}

internal fun Long.toDurationText(): String {
    val seconds = coerceAtLeast(0)
    return String.format(Locale.getDefault(), "%d:%02d", seconds / 60, seconds % 60)
}

internal fun Boolean.toVisibility(): Int = if (this) View.VISIBLE else View.GONE

/** 优先使用接口视频轨道尺寸，避免封面加载完成前播放器比例跳动。 */
internal fun FrameLayout.updateAspectRatio(video: EyeVideo) {
    val playInfo = video.playInfo.firstOrNull { it.width > 0 && it.height > 0 } ?: return
    val params = layoutParams as? ConstraintLayout.LayoutParams ?: return
    val ratio = "${playInfo.width}:${playInfo.height}"
    if (params.dimensionRatio != ratio) {
        params.dimensionRatio = ratio
        layoutParams = params
    }
}
