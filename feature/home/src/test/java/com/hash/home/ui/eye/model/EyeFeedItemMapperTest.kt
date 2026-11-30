package com.hash.home.ui.eye.model

import com.hash.home.data.model.EyeAuthor
import com.hash.home.data.model.EyeContent
import com.hash.home.data.model.EyeCover
import com.hash.home.data.model.EyeConsumption
import com.hash.home.data.model.EyeHeader
import com.hash.home.data.model.EyeLabel
import com.hash.home.data.model.EyePayload
import com.hash.home.data.model.EyePlayInfo
import com.hash.home.data.model.EyePlayUrl
import com.hash.home.data.model.EyeProvider
import com.hash.home.data.model.EyeRecommendItem
import com.hash.home.data.model.EyeSubtitle
import com.hash.home.data.model.EyeTag
import com.hash.home.data.model.EyeVideoPoster
import com.hash.home.data.model.EyeWebUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EyeFeedItemMapperTest {

    @Test
    fun `映射推荐流的四类内容并跳过未接入的分区尾入口`() {
        val video = EyePayload(
            id = 315165,
            title = "无限乐趣",
            description = "视频简介",
            cover = EyeCover(feed = "https://example.com/cover.jpg"),
            playUrl = "https://example.com/video.mp4",
            duration = 60,
            category = "创意",
            author = EyeAuthor(id = 2161, name = "全球创意视频精选", icon = "https://example.com/avatar.jpg"),
            thumbPlayUrl = "https://example.com/thumb.mp4",
            descriptionEditor = "编辑版简介",
            titlePgc = "创意",
            descriptionPgc = "PGC 简介",
            library = "DAILY",
            resourceType = "video",
            type = "NORMAL",
            provider = EyeProvider(name = "Vimeo", alias = "vimeo", icon = "https://example.com/provider.jpg"),
            tags = listOf(EyeTag(id = 1, name = "灵感", actionUrl = "eyepetizer://tag/1")),
            consumption = EyeConsumption(collectionCount = 1, shareCount = 2, replyCount = 3, realCollectionCount = 4),
            webUrl = EyeWebUrl(raw = "https://example.com/detail", forWeibo = "https://example.com/weibo"),
            label = EyeLabel(text = "推荐", card = "tag"),
            labelList = listOf(EyeLabel(text = "精选")),
            subtitles = listOf(EyeSubtitle(type = "zh", url = "https://example.com/subtitle.vtt")),
            releaseTime = 1_700_000_000_000,
            ad = true,
            ifLimitVideo = true,
            playInfo = listOf(
                EyePlayInfo(
                    name = "高清",
                    type = "high",
                    url = "https://example.com/high.mp4",
                    width = 1280,
                    height = 720,
                    urlList = listOf(EyePlayUrl(name = "备用 CDN", url = "https://example.com/cdn.mp4", size = 1024)),
                ),
            ),
            videoPosterBean = EyeVideoPoster(url = "https://example.com/poster.mp4", scale = 0.75f),
        )
        val follow = EyeRecommendItem(
            type = "followCard",
            data = EyePayload(
                header = EyeHeader(title = "编辑精选", description = "精选视频"),
                content = EyeContent(type = "video", data = video),
            ),
        )
        val source = listOf(
            EyeRecommendItem(
                type = "squareCardCollection",
                data = EyePayload(
                    header = EyeHeader(title = "开眼编辑精选", rightText = "查看往期"),
                    itemList = listOf(follow),
                ),
            ),
            EyeRecommendItem(type = "textCard", data = EyePayload(type = "header5", text = "5 分钟新知")),
            follow,
            EyeRecommendItem(type = "videoSmallCard", data = video),
            EyeRecommendItem(type = "textCard", data = EyePayload(type = "footer2", text = "查看全部热门排行")),
            EyeRecommendItem(type = "unknownCard"),
        )

        val mapped = EyeFeedItemMapper.map(source)

        assertEquals(4, mapped.size)
        assertTrue(mapped[0] is EyeFeedItem.EditorCollection)
        assertTrue(mapped[1] is EyeFeedItem.SectionHeader)
        assertTrue(mapped[2] is EyeFeedItem.FollowVideo)
        assertTrue(mapped[3] is EyeFeedItem.VideoSmall)
        val collection = mapped[0] as EyeFeedItem.EditorCollection
        assertEquals("开眼编辑精选", collection.title)
        assertEquals("全球创意视频精选", collection.videos.single().byline)
        assertEquals(315165L, collection.videos.single().video.id)
        val smallVideo = (mapped[3] as EyeFeedItem.VideoSmall).video
        assertEquals("https://example.com/cover.jpg", smallVideo.cover.feed)
        assertEquals(1280, smallVideo.playInfo.single().width)
        assertEquals(720, smallVideo.playInfo.single().height)
        assertEquals("https://example.com/cdn.mp4", smallVideo.playInfo.single().sources.single().url)
        assertEquals("https://example.com/poster.mp4", smallVideo.poster?.url)
        assertEquals("https://example.com/thumb.mp4", smallVideo.thumbPlayUrl)
        assertEquals("Vimeo", smallVideo.provider?.name)
        assertEquals("灵感", smallVideo.tags.single().name)
        assertEquals(3, smallVideo.consumption?.replyCount)
        assertEquals("https://example.com/detail", smallVideo.webUrl?.raw)
        assertEquals(listOf("推荐", "精选"), smallVideo.labels.map { it.text })
        assertEquals("https://example.com/subtitle.vtt", smallVideo.subtitles.single().url)
        assertTrue(smallVideo.isAd)
        assertTrue(smallVideo.isLimitVideo)
    }
}
