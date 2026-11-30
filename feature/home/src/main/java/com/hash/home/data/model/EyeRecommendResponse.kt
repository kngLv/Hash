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
    @field:SerializedName("itemList") val itemList: List<EyeRecommendItem> = emptyList(),
    /** 当前页返回的卡片数量。 */
    @field:SerializedName("count") val count: Int = 0,
    /** 服务端返回的总数量；部分接口可能为 0，不能作为是否还有下一页的依据。 */
    @field:SerializedName("total") val total: Int = 0,
    /** 下一页完整地址；为 `null` 或空时表示没有下一页。 */
    @field:SerializedName("nextPageUrl") val nextPageUrl: String? = null,
    /** 当前页是否含广告卡片。 */
    @field:SerializedName("adExist") val adExist: Boolean = false,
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
    @field:SerializedName("type") val type: String = "",
    @field:SerializedName("data") val data: EyePayload = EyePayload(),
    @field:SerializedName("trackingData") val trackingData: JsonElement? = null,
    @field:SerializedName("tag") val tag: JsonElement? = null,
    @field:SerializedName("id") val id: Long = 0L,
    @field:SerializedName("adIndex") val adIndex: Int = -1,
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
    @field:SerializedName("dataType") val dataType: String = "",
    @field:SerializedName("id") val id: Long = 0L,
    @field:SerializedName("type") val type: String = "",
    @field:SerializedName("actionUrl") val actionUrl: String? = null,
    @field:SerializedName("text") val text: String? = null,
    @field:SerializedName("subTitle") val subTitle: String? = null,
    @field:SerializedName("title") val title: String? = null,
    @field:SerializedName("description") val description: String? = null,
    @field:SerializedName("descriptionEditor") val descriptionEditor: String? = null,
    @field:SerializedName("descriptionPgc") val descriptionPgc: String? = null,
    @field:SerializedName("titlePgc") val titlePgc: String? = null,
    @field:SerializedName("slogan") val slogan: String? = null,
    @field:SerializedName("remark") val remark: String? = null,
    @field:SerializedName("rightText") val rightText: String? = null,
    @field:SerializedName("footer") val footer: JsonElement? = null,
    @field:SerializedName("header") val header: EyeHeader? = null,
    @field:SerializedName("content") val content: EyeContent? = null,
    @field:SerializedName("itemList") val itemList: List<EyeRecommendItem> = emptyList(),
    @field:SerializedName("count") val count: Int = 0,
    @field:SerializedName("follow") val follow: EyeFollowStatus? = null,
    @field:SerializedName("icon") val icon: String? = null,
    @field:SerializedName("iconType") val iconType: String? = null,
    @field:SerializedName("image") val image: String? = null,
    @field:SerializedName("cover") val cover: EyeCover? = null,
    @field:SerializedName("playUrl") val playUrl: String? = null,
    @field:SerializedName("thumbPlayUrl") val thumbPlayUrl: String? = null,
    @field:SerializedName("duration") val duration: Long = 0L,
    @field:SerializedName("playInfo") val playInfo: List<EyePlayInfo> = emptyList(),
    @field:SerializedName("videoPosterBean") val videoPosterBean: EyeVideoPoster? = null,
    @field:SerializedName("webUrl") val webUrl: EyeWebUrl? = null,
    @field:SerializedName("category") val category: String? = null,
    @field:SerializedName("library") val library: String? = null,
    @field:SerializedName("resourceType") val resourceType: String? = null,
    @field:SerializedName("provider") val provider: EyeProvider? = null,
    @field:SerializedName("author") val author: EyeAuthor? = null,
    @field:SerializedName("tags") val tags: List<EyeTag> = emptyList(),
    @field:SerializedName("consumption") val consumption: EyeConsumption? = null,
    @field:SerializedName("label") val label: EyeLabel? = null,
    @field:SerializedName("labelList") val labelList: List<EyeLabel>? = null,
    @field:SerializedName("subtitles") val subtitles: List<EyeSubtitle> = emptyList(),
    @field:SerializedName("releaseTime") val releaseTime: Long = 0L,
    @field:SerializedName("date") val date: Long = 0L,
    @field:SerializedName("idx") val idx: Int = 0,
    @field:SerializedName("searchWeight") val searchWeight: Int = 0,
    @field:SerializedName("src") val src: JsonElement? = null,
    @field:SerializedName("ad") val ad: Boolean = false,
    @field:SerializedName("collected") val collected: Boolean = false,
    @field:SerializedName("reallyCollected") val reallyCollected: Boolean = false,
    @field:SerializedName("played") val played: Boolean = false,
    @field:SerializedName("ifLimitVideo") val ifLimitVideo: Boolean = false,
    @field:SerializedName("campaign") val campaign: JsonElement? = null,
    @field:SerializedName("waterMarks") val waterMarks: JsonElement? = null,
    @field:SerializedName("promotion") val promotion: JsonElement? = null,
    @field:SerializedName("playlists") val playlists: JsonElement? = null,
    @field:SerializedName("lastViewTime") val lastViewTime: JsonElement? = null,
    @field:SerializedName("brandWebsiteInfo") val brandWebsiteInfo: JsonElement? = null,
    @field:SerializedName("adTrack") val adTrack: JsonElement? = null,
    @field:SerializedName("shareAdTrack") val shareAdTrack: JsonElement? = null,
    @field:SerializedName("favoriteAdTrack") val favoriteAdTrack: JsonElement? = null,
    @field:SerializedName("webAdTrack") val webAdTrack: JsonElement? = null,
    @field:SerializedName("recallSource") val recallSource: JsonElement? = null,
    @field:SerializedName("recall_source") val recallSourceLegacy: JsonElement? = null,
)

/** 关注卡片的 `content` 节点；真正的视频或内容数据位于 [data]。 */
data class EyeContent(
    @field:SerializedName("type") val type: String = "",
    @field:SerializedName("data") val data: EyePayload = EyePayload(),
)

/** 集合卡片或关注卡片的 `header` 节点，提供作者、标题、右侧操作等头部展示信息。 */
data class EyeHeader(
    @field:SerializedName("id") val id: Long = 0L,
    @field:SerializedName("title") val title: String? = null,
    @field:SerializedName("subTitle") val subTitle: String? = null,
    @field:SerializedName("subTitleFont") val subTitleFont: String? = null,
    @field:SerializedName("font") val font: String? = null,
    @field:SerializedName("textAlign") val textAlign: String? = null,
    @field:SerializedName("cover") val cover: JsonElement? = null,
    @field:SerializedName("label") val label: EyeLabel? = null,
    @field:SerializedName("labelList") val labelList: List<EyeLabel>? = null,
    @field:SerializedName("actionUrl") val actionUrl: String? = null,
    @field:SerializedName("rightText") val rightText: String? = null,
    @field:SerializedName("icon") val icon: String? = null,
    @field:SerializedName("iconType") val iconType: String? = null,
    @field:SerializedName("description") val description: String? = null,
    @field:SerializedName("time") val time: Long = 0L,
    @field:SerializedName("showHateVideo") val showHateVideo: Boolean = false,
)

/** 视频作者或内容发布者。 */
data class EyeAuthor(
    @field:SerializedName("id") val id: Long = 0L,
    @field:SerializedName("icon") val icon: String? = null,
    @field:SerializedName("name") val name: String? = null,
    @field:SerializedName("description") val description: String? = null,
    @field:SerializedName("link") val link: String? = null,
    @field:SerializedName("latestReleaseTime") val latestReleaseTime: Long = 0L,
    @field:SerializedName("videoNum") val videoNum: Int = 0,
    @field:SerializedName("adTrack") val adTrack: JsonElement? = null,
    @field:SerializedName("follow") val follow: EyeFollowStatus? = null,
    @field:SerializedName("shield") val shield: EyeShieldStatus? = null,
    @field:SerializedName("approvedNotReadyVideoCount") val approvedNotReadyVideoCount: Int = 0,
    @field:SerializedName("ifPgc") val ifPgc: Boolean = false,
    @field:SerializedName("recSort") val recSort: Int = 0,
    @field:SerializedName("expert") val expert: Boolean = false,
)

/** 关注状态。 */
data class EyeFollowStatus(
    @field:SerializedName("itemType") val itemType: String? = null,
    @field:SerializedName("itemId") val itemId: Long = 0L,
    @field:SerializedName("followed") val followed: Boolean = false,
)

/** 屏蔽状态。 */
data class EyeShieldStatus(
    @field:SerializedName("itemType") val itemType: String? = null,
    @field:SerializedName("itemId") val itemId: Long = 0L,
    @field:SerializedName("shielded") val shielded: Boolean = false,
)

/** 视频封面地址。 */
data class EyeCover(
    @field:SerializedName("feed") val feed: String? = null,
    @field:SerializedName("detail") val detail: String? = null,
    @field:SerializedName("blurred") val blurred: String? = null,
    @field:SerializedName("sharing") val sharing: String? = null,
    @field:SerializedName("homepage") val homepage: String? = null,
)

/** 视频的可选清晰度。 */
data class EyePlayInfo(
    @field:SerializedName("height") val height: Int = 0,
    @field:SerializedName("width") val width: Int = 0,
    @field:SerializedName("name") val name: String? = null,
    @field:SerializedName("type") val type: String? = null,
    @field:SerializedName("url") val url: String? = null,
    @field:SerializedName("urlList") val urlList: List<EyePlayUrl> = emptyList(),
)

/** 同一清晰度下不同 CDN 的播放地址。 */
data class EyePlayUrl(
    @field:SerializedName("name") val name: String? = null,
    @field:SerializedName("url") val url: String? = null,
    @field:SerializedName("size") val size: Long = 0L,
)

/** 视频海报信息。 */
data class EyeVideoPoster(
    @field:SerializedName("scale") val scale: Float = 0f,
    @field:SerializedName("url") val url: String? = null,
    @field:SerializedName("fileSizeStr") val fileSizeStr: String? = null,
)

/** 视频网页分享地址。 */
data class EyeWebUrl(
    @field:SerializedName("raw") val raw: String? = null,
    @field:SerializedName("forWeibo") val forWeibo: String? = null,
)

/** 视频分类标签。 */
data class EyeTag(
    @field:SerializedName("id") val id: Long = 0L,
    @field:SerializedName("name") val name: String? = null,
    @field:SerializedName("actionUrl") val actionUrl: String? = null,
    @field:SerializedName("adTrack") val adTrack: JsonElement? = null,
    @field:SerializedName("desc") val desc: String? = null,
    @field:SerializedName("bgPicture") val bgPicture: String? = null,
    @field:SerializedName("headerImage") val headerImage: String? = null,
    @field:SerializedName("tagRecType") val tagRecType: String? = null,
    @field:SerializedName("childTagList") val childTagList: JsonElement? = null,
    @field:SerializedName("childTagIdList") val childTagIdList: JsonElement? = null,
    @field:SerializedName("haveReward") val haveReward: Boolean = false,
    @field:SerializedName("ifNewest") val ifNewest: Boolean = false,
    @field:SerializedName("newestEndTime") val newestEndTime: JsonElement? = null,
    @field:SerializedName("communityIndex") val communityIndex: Int = 0,
)

/** 视频收藏、分享和评论统计。 */
data class EyeConsumption(
    @field:SerializedName("collectionCount") val collectionCount: Int = 0,
    @field:SerializedName("shareCount") val shareCount: Int = 0,
    @field:SerializedName("replyCount") val replyCount: Int = 0,
    @field:SerializedName("realCollectionCount") val realCollectionCount: Int = 0,
)

/** 资源提供方。 */
data class EyeProvider(
    @field:SerializedName("name") val name: String? = null,
    @field:SerializedName("alias") val alias: String? = null,
    @field:SerializedName("icon") val icon: String? = null,
)

/** 卡片展示标签。 */
data class EyeLabel(
    @field:SerializedName("text") val text: String? = null,
    @field:SerializedName("card") val card: String? = null,
    @field:SerializedName("actionUrl") val actionUrl: String? = null,
    @field:SerializedName("detail") val detail: JsonElement? = null,
)

/** 视频字幕。 */
data class EyeSubtitle(
    @field:SerializedName("type") val type: String? = null,
    @field:SerializedName("url") val url: String? = null,
)
