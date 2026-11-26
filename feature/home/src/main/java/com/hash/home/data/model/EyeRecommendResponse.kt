package com.hash.home.data.model

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

/**
 * 开眼首页推荐与相关推荐的分页根响应。
 *
 * 接口没有 `code/message/data` 包装，JSON 根节点就是本类：
 * `itemList` 是当前页卡片，`nextPageUrl` 是下一页地址；分页时应直接使用该地址，
 * 不要自行拼接页码或广告参数。
 */
data class EyeRecommendResponse(
    /** 当前页的异构卡片列表。 */
    val itemList: List<EyeRecommendItem> = emptyList(),
    /** 当前页返回的卡片数量。 */
    val count: Int = 0,
    /** 服务端返回的总数量；部分接口可能为 0，不能作为是否还有下一页的依据。 */
    val total: Int = 0,
    /** 下一页完整地址；为 `null` 或空时表示没有下一页。 */
    val nextPageUrl: String? = null,
    /** 当前页是否含广告卡片。 */
    val adExist: Boolean = false,
)

/**
 * 推荐流中的一张异构卡片。
 *
 * 结构为 `itemList[] -> type + data`：`type` 决定卡片 UI，实际展示内容在 [data]。
 * 目前接口出现过 `squareCardCollection`、`textCard`、`followCard`、`videoSmallCard`：
 * 集合卡片继续使用 `data.itemList` 嵌套子卡片，关注卡片的视频位于 `data.content.data`，
 * 小视频卡片则直接使用 `data` 中的视频字段。
 */
data class EyeRecommendItem(
    val type: String = "",
    val data: EyePayload = EyePayload(),
    val trackingData: JsonElement? = null,
    val tag: JsonElement? = null,
    val id: Long = 0L,
    val adIndex: Int = -1,
)

/**
 * 开眼接口中的通用内容载体，即卡片的 `data` 部分。
 *
 * 同时覆盖文本卡片、集合卡片、关注卡片和直接视频卡片；视频详情接口也使用这套字段。
 * 这是一个按卡片类型复用的宽模型，并非每个字段都会同时存在：
 *
 * - 文本卡片：主要读取 [text]、[title]、[rightText]；
 * - 集合卡片：读取 [header] 与 [itemList]，子项仍是 [EyeRecommendItem]；
 * - 关注卡片：读取 [header] 与 [content]，真正的视频在 `content.data`；
 * - 视频卡片／视频详情：读取 [playUrl]、[cover]、[author]、[consumption]、[tags] 等字段。
 */
data class EyePayload(
    val dataType: String = "",
    val id: Long = 0L,
    val type: String = "",
    val actionUrl: String? = null,
    val text: String? = null,
    val subTitle: String? = null,
    val title: String? = null,
    val description: String? = null,
    val descriptionEditor: String? = null,
    val descriptionPgc: String? = null,
    val titlePgc: String? = null,
    val slogan: String? = null,
    val remark: String? = null,
    val rightText: String? = null,
    val footer: JsonElement? = null,
    val header: EyeHeader? = null,
    val content: EyeContent? = null,
    val itemList: List<EyeRecommendItem> = emptyList(),
    val count: Int = 0,
    val follow: EyeFollowStatus? = null,
    val icon: String? = null,
    val iconType: String? = null,
    val image: String? = null,
    val cover: EyeCover? = null,
    val playUrl: String? = null,
    val thumbPlayUrl: String? = null,
    val duration: Long = 0L,
    val playInfo: List<EyePlayInfo> = emptyList(),
    val videoPosterBean: EyeVideoPoster? = null,
    val webUrl: EyeWebUrl? = null,
    val category: String? = null,
    val library: String? = null,
    val resourceType: String? = null,
    val provider: EyeProvider? = null,
    val author: EyeAuthor? = null,
    val tags: List<EyeTag> = emptyList(),
    val consumption: EyeConsumption? = null,
    val label: EyeLabel? = null,
    val labelList: List<EyeLabel>? = null,
    val subtitles: List<EyeSubtitle> = emptyList(),
    val releaseTime: Long = 0L,
    val date: Long = 0L,
    val idx: Int = 0,
    val searchWeight: Int = 0,
    val src: JsonElement? = null,
    val ad: Boolean = false,
    val collected: Boolean = false,
    val reallyCollected: Boolean = false,
    val played: Boolean = false,
    val ifLimitVideo: Boolean = false,
    val campaign: JsonElement? = null,
    val waterMarks: JsonElement? = null,
    val promotion: JsonElement? = null,
    val playlists: JsonElement? = null,
    val lastViewTime: JsonElement? = null,
    val brandWebsiteInfo: JsonElement? = null,
    val adTrack: JsonElement? = null,
    val shareAdTrack: JsonElement? = null,
    val favoriteAdTrack: JsonElement? = null,
    val webAdTrack: JsonElement? = null,
    val recallSource: JsonElement? = null,
    @SerializedName("recall_source") val recallSourceLegacy: JsonElement? = null,
)

/** 关注卡片的 `content` 节点；真正的视频或内容数据位于 [data]。 */
data class EyeContent(
    val type: String = "",
    val data: EyePayload = EyePayload(),
)

/** 集合卡片或关注卡片的 `header` 节点，提供作者、标题、右侧操作等头部展示信息。 */
data class EyeHeader(
    val id: Long = 0L,
    val title: String? = null,
    val subTitle: String? = null,
    val subTitleFont: String? = null,
    val font: String? = null,
    val textAlign: String? = null,
    val cover: JsonElement? = null,
    val label: EyeLabel? = null,
    val labelList: List<EyeLabel>? = null,
    val actionUrl: String? = null,
    val rightText: String? = null,
    val icon: String? = null,
    val iconType: String? = null,
    val description: String? = null,
    val time: Long = 0L,
    val showHateVideo: Boolean = false,
)

/** 视频作者或内容发布者。 */
data class EyeAuthor(
    val id: Long = 0L,
    val icon: String? = null,
    val name: String? = null,
    val description: String? = null,
    val link: String? = null,
    val latestReleaseTime: Long = 0L,
    val videoNum: Int = 0,
    val adTrack: JsonElement? = null,
    val follow: EyeFollowStatus? = null,
    val shield: EyeShieldStatus? = null,
    val approvedNotReadyVideoCount: Int = 0,
    val ifPgc: Boolean = false,
    val recSort: Int = 0,
    val expert: Boolean = false,
)

/** 关注状态。 */
data class EyeFollowStatus(
    val itemType: String? = null,
    val itemId: Long = 0L,
    val followed: Boolean = false,
)

/** 屏蔽状态。 */
data class EyeShieldStatus(
    val itemType: String? = null,
    val itemId: Long = 0L,
    val shielded: Boolean = false,
)

/** 视频封面地址。 */
data class EyeCover(
    val feed: String? = null,
    val detail: String? = null,
    val blurred: String? = null,
    val sharing: String? = null,
    val homepage: String? = null,
)

/** 视频的可选清晰度。 */
data class EyePlayInfo(
    val height: Int = 0,
    val width: Int = 0,
    val name: String? = null,
    val type: String? = null,
    val url: String? = null,
    val urlList: List<EyePlayUrl> = emptyList(),
)

/** 同一清晰度下不同 CDN 的播放地址。 */
data class EyePlayUrl(
    val name: String? = null,
    val url: String? = null,
    val size: Long = 0L,
)

/** 视频海报信息。 */
data class EyeVideoPoster(
    val scale: Float = 0f,
    val url: String? = null,
    val fileSizeStr: String? = null,
)

/** 视频网页分享地址。 */
data class EyeWebUrl(
    val raw: String? = null,
    val forWeibo: String? = null,
)

/** 视频分类标签。 */
data class EyeTag(
    val id: Long = 0L,
    val name: String? = null,
    val actionUrl: String? = null,
    val adTrack: JsonElement? = null,
    val desc: String? = null,
    val bgPicture: String? = null,
    val headerImage: String? = null,
    val tagRecType: String? = null,
    val childTagList: JsonElement? = null,
    val childTagIdList: JsonElement? = null,
    val haveReward: Boolean = false,
    val ifNewest: Boolean = false,
    val newestEndTime: JsonElement? = null,
    val communityIndex: Int = 0,
)

/** 视频收藏、分享和评论统计。 */
data class EyeConsumption(
    val collectionCount: Int = 0,
    val shareCount: Int = 0,
    val replyCount: Int = 0,
    val realCollectionCount: Int = 0,
)

/** 资源提供方。 */
data class EyeProvider(
    val name: String? = null,
    val alias: String? = null,
    val icon: String? = null,
)

/** 卡片展示标签。 */
data class EyeLabel(
    val text: String? = null,
    val card: String? = null,
    val actionUrl: String? = null,
    val detail: JsonElement? = null,
)

/** 视频字幕。 */
data class EyeSubtitle(
    val type: String? = null,
    val url: String? = null,
)
