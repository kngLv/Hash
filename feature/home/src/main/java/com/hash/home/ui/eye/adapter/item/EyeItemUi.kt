package com.hash.home.ui.eye.adapter.item

import com.hash.common.utils.image.LoadOptions
import java.util.Locale

internal val eyeCoverOptions = LoadOptions.Builder()
    .centerCrop()
    .roundedRadiusDp(6)
    .crossFade()
    .clearOnLoadFailed(true)
    .build()

internal val eyeAvatarOptions = LoadOptions.Builder()
    .circleCrop()
    .clearOnLoadFailed(true)
    .build()

internal fun Long.toDurationText(): String {
    val seconds = coerceAtLeast(0)
    return String.format(Locale.getDefault(), "%d:%02d", seconds / 60, seconds % 60)
}
