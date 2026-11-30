package com.hash.home.ui.eye.model

/** 开眼推荐列表的页面条目；Adapter 只处理本模型，不直接依赖接口 DTO。 */
sealed interface EyeFeedItem {

    /** 顶部编辑精选集合，内部保留服务端下发的关注视频。 */
    data class EditorCollection(
        val title: String,
        val subtitle: String?,
        val actionUrl: String?,
        val videos: List<FollowVideo>,
    ) : EyeFeedItem

    /** 分区标题，例如“5 分钟新知”。 */
    data class SectionHeader(
        val text: String,
        val actionUrl: String?,
        val showFollow: Boolean,
    ) : EyeFeedItem

    /** 带作者信息的视频卡片。 */
    data class FollowVideo(
        val publisher: EyeVideoPublisher,
        val video: EyeVideo,
    ) : EyeFeedItem {
        /** 优先署名作者，栏目标题与片名相同时省略。 */
        val byline: String?
            get() = video.author?.name?.takeIf(String::isNotBlank)
                ?: publisher.title.takeIf { it.isNotBlank() && it != video.title }
    }

    /** 普通小视频卡片。 */
    data class VideoSmall(
        val video: EyeVideo,
    ) : EyeFeedItem
}

/** 关注视频卡片中展示的作者或栏目资料。 */
data class EyeVideoPublisher(
    val title: String,
    val description: String?,
    val avatarUrl: String?,
    val actionUrl: String?,
)

/** 推荐列表展示与进入视频详情所需的视频数据。 */
data class EyeVideo(
    val id: Long,
    val title: String,
    val description: String,
    /** 接口下发的多用途封面；接口本身不提供封面像素宽高。 */
    val cover: EyeVideoCover,
    val playUrl: String?,
    /** 接口单位为秒。 */
    val durationSeconds: Long,
    val category: String?,
    val author: EyeVideoAuthor?,
    /** 服务端提供的缩略播放地址；部分视频可能为空。 */
    val thumbPlayUrl: String?,
    /** 编辑版简介与 PGC 标题/简介，供详情页按需展示。 */
    val editorDescription: String?,
    val pgcTitle: String?,
    val pgcDescription: String?,
    val library: String?,
    val resourceType: String?,
    val videoType: String?,
    val provider: EyeVideoProvider?,
    val tags: List<EyeVideoTag>,
    val consumption: EyeVideoConsumption?,
    val webUrl: EyeVideoWebUrl?,
    val labels: List<EyeVideoLabel>,
    val subtitles: List<EyeVideoSubtitle>,
    /** 发布时间，Unix 毫秒时间戳；未提供时为 0。 */
    val releaseTimeMillis: Long,
    val isAd: Boolean,
    val isLimitVideo: Boolean,
    /** 各清晰度播放源；宽高来自视频轨道，可用于确定播放器比例。 */
    val playInfo: List<EyeVideoPlayInfo>,
    val poster: EyeVideoPoster?,
)

/** 同一视频在列表、详情、模糊背景和分享场景使用的封面地址。 */
data class EyeVideoCover(
    val feed: String?,
    val detail: String?,
    val blurred: String?,
    val sharing: String?,
    val homepage: String?,
)

/** 一种清晰度的视频轨道；[width]、[height] 是该轨道的像素尺寸。 */
data class EyeVideoPlayInfo(
    val name: String?,
    val type: String?,
    val url: String?,
    val width: Int,
    val height: Int,
    val sources: List<EyeVideoPlaySource>,
)

/** 同一清晰度下的备用 CDN 播放地址。 */
data class EyeVideoPlaySource(
    val name: String?,
    val url: String?,
    val sizeBytes: Long,
)

/** 接口提供的视频海报资源；部分视频不提供。 */
data class EyeVideoPoster(
    val url: String?,
    val scale: Float,
    val fileSizeText: String?,
)

/** 视频资源提供方。 */
data class EyeVideoProvider(
    val name: String?,
    val alias: String?,
    val iconUrl: String?,
)

/** 视频标签；保留跳转与图片字段，以便后续实现标签页入口。 */
data class EyeVideoTag(
    val id: Long,
    val name: String?,
    val actionUrl: String?,
    val description: String?,
    val backgroundImageUrl: String?,
    val headerImageUrl: String?,
)

/** 视频互动统计。 */
data class EyeVideoConsumption(
    val collectionCount: Int,
    val shareCount: Int,
    val replyCount: Int,
    val realCollectionCount: Int,
)

/** 视频网页详情与微博分享地址。 */
data class EyeVideoWebUrl(
    val raw: String?,
    val forWeibo: String?,
)

/** 卡片的运营标签。 */
data class EyeVideoLabel(
    val text: String?,
    val card: String?,
    val actionUrl: String?,
)

/** 视频字幕资源。 */
data class EyeVideoSubtitle(
    val type: String?,
    val url: String?,
)

/** 视频原始作者资料；与卡片上的 [EyeVideoPublisher] 分开，避免混淆展示来源。 */
data class EyeVideoAuthor(
    val id: Long,
    val name: String?,
    val avatarUrl: String?,
    val description: String?,
    val isPgc: Boolean,
)
