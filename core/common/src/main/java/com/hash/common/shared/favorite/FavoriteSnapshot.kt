package com.hash.common.shared.favorite

/** 收藏列表展示新闻所需的稳定字段，不依赖业务模块的网络模型。 */
data class FavoriteNewsSnapshot(
    val newsId: String = "",
    val title: String = "",
    val digest: String = "",
    val imageUrl: String? = null,
    val source: String = "",
    val postTime: String = "",
    val savedAtMillis: Long = 0L,
)

/** 收藏列表展示开眼视频所需的稳定字段。 */
data class FavoriteEyeVideoSnapshot(
    val videoId: Long = 0L,
    val title: String = "",
    val description: String = "",
    val coverUrl: String? = null,
    val playUrl: String? = null,
    val authorName: String? = null,
    val savedAtMillis: Long = 0L,
)
