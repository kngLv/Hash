package com.hash.home.ui.eye.model

import com.hash.home.data.model.EyeContent
import com.hash.home.data.model.EyeHeader
import com.hash.home.data.model.EyePayload
import com.hash.home.data.model.EyeRecommendItem

/** 将开眼接口的异构卡片转换为页面可直接渲染的条目。 */
object EyeFeedItemMapper {

    /** 未识别或关键展示数据缺失的卡片会被忽略，避免 Adapter 出现无效占位项。 */
    fun map(items: List<EyeRecommendItem>): List<EyeFeedItem> = items.mapNotNull(::map)

    private fun map(item: EyeRecommendItem): EyeFeedItem? = when (item.type) {
        TYPE_TEXT_CARD -> mapTextCard(item.data)
        TYPE_FOLLOW_CARD -> mapFollowVideo(item.data)
        TYPE_VIDEO_SMALL_CARD -> item.data.toVideoOrNull()?.let(EyeFeedItem::VideoSmall)
        TYPE_SQUARE_CARD_COLLECTION -> mapEditorCollection(item.data)
        else -> null
    }

    private fun mapTextCard(data: EyePayload): EyeFeedItem? {
        val text = data.text?.takeIf(String::isNotBlank) ?: return null
        return when (data.type) {
            TYPE_TEXT_HEADER -> EyeFeedItem.SectionHeader(
                text = text,
                actionUrl = data.actionUrl,
                showFollow = data.follow != null,
            )

            TYPE_TEXT_FOOTER -> EyeFeedItem.SectionFooter(
                text = text,
                actionUrl = data.actionUrl,
            )

            else -> null
        }
    }

    private fun mapFollowVideo(data: EyePayload): EyeFeedItem.FollowVideo? {
        val video = data.content?.toVideoOrNull() ?: return null
        return EyeFeedItem.FollowVideo(
            publisher = data.header.toPublisher(video),
            video = video,
        )
    }

    private fun mapEditorCollection(data: EyePayload): EyeFeedItem.EditorCollection? {
        val header = data.header ?: return null
        val videos = data.itemList.mapNotNull { child ->
            child.takeIf { it.type == TYPE_FOLLOW_CARD }?.data?.let(::mapFollowVideo)
        }
        if (videos.isEmpty()) return null
        return EyeFeedItem.EditorCollection(
            title = header.title.orEmpty(),
            subtitle = header.subTitle,
            rightText = header.rightText,
            actionUrl = header.actionUrl,
            videos = videos,
        )
    }

    private fun EyeContent.toVideoOrNull(): EyeVideo? = data.toVideoOrNull()

    fun mapVideo(data: EyePayload): EyeVideo? = data.toVideoOrNull()

    private fun EyePayload.toVideoOrNull(): EyeVideo? {
        if (id <= 0L) return null
        return EyeVideo(
            id = id,
            title = title.orEmpty(),
            description = description.orEmpty(),
            cover = EyeVideoCover(
                feed = cover?.feed,
                detail = cover?.detail,
                blurred = cover?.blurred,
                sharing = cover?.sharing,
                homepage = cover?.homepage,
            ),
            playUrl = playUrl,
            durationSeconds = duration,
            category = category,
            author = author?.let {
                EyeVideoAuthor(
                    id = it.id,
                    name = it.name,
                    avatarUrl = it.icon,
                    description = it.description,
                    isPgc = it.ifPgc,
                )
            },
            thumbPlayUrl = thumbPlayUrl,
            editorDescription = descriptionEditor,
            pgcTitle = titlePgc,
            pgcDescription = descriptionPgc,
            library = library,
            resourceType = resourceType,
            videoType = type,
            provider = provider?.let {
                EyeVideoProvider(
                    name = it.name,
                    alias = it.alias,
                    iconUrl = it.icon,
                )
            },
            tags = tags.map {
                EyeVideoTag(
                    id = it.id,
                    name = it.name,
                    actionUrl = it.actionUrl,
                    description = it.desc,
                    backgroundImageUrl = it.bgPicture,
                    headerImageUrl = it.headerImage,
                )
            },
            consumption = consumption?.let {
                EyeVideoConsumption(
                    collectionCount = it.collectionCount,
                    shareCount = it.shareCount,
                    replyCount = it.replyCount,
                    realCollectionCount = it.realCollectionCount,
                )
            },
            webUrl = webUrl?.let {
                EyeVideoWebUrl(
                    raw = it.raw,
                    forWeibo = it.forWeibo,
                )
            },
            labels = buildList {
                label?.let {
                    add(EyeVideoLabel(text = it.text, card = it.card, actionUrl = it.actionUrl))
                }
                labelList.orEmpty().forEach {
                    add(EyeVideoLabel(text = it.text, card = it.card, actionUrl = it.actionUrl))
                }
            },
            subtitles = subtitles.map {
                EyeVideoSubtitle(type = it.type, url = it.url)
            },
            releaseTimeMillis = releaseTime,
            isAd = ad,
            isLimitVideo = ifLimitVideo,
            playInfo = playInfo.map { playInfo ->
                EyeVideoPlayInfo(
                    name = playInfo.name,
                    type = playInfo.type,
                    url = playInfo.url,
                    width = playInfo.width,
                    height = playInfo.height,
                    sources = playInfo.urlList.map { source ->
                        EyeVideoPlaySource(
                            name = source.name,
                            url = source.url,
                            sizeBytes = source.size,
                        )
                    },
                )
            },
            poster = videoPosterBean?.let { poster ->
                EyeVideoPoster(
                    url = poster.url,
                    scale = poster.scale,
                    fileSizeText = poster.fileSizeStr,
                )
            },
        )
    }

    private fun EyeHeader?.toPublisher(video: EyeVideo): EyeVideoPublisher {
        return EyeVideoPublisher(
            title = this?.title?.takeIf(String::isNotBlank)
                ?: video.author?.name.orEmpty(),
            description = this?.description,
            avatarUrl = this?.icon ?: video.author?.avatarUrl,
            actionUrl = this?.actionUrl,
        )
    }

    private const val TYPE_TEXT_CARD = "textCard"
    private const val TYPE_FOLLOW_CARD = "followCard"
    private const val TYPE_VIDEO_SMALL_CARD = "videoSmallCard"
    private const val TYPE_SQUARE_CARD_COLLECTION = "squareCardCollection"
    private const val TYPE_TEXT_HEADER = "header5"
    private const val TYPE_TEXT_FOOTER = "footer2"
}
