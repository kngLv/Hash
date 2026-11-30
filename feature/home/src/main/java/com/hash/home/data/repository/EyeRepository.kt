package com.hash.home.data.repository

import android.net.Uri
import com.hash.common.utils.GlobalUtil
import com.hash.home.data.api.EyeApi
import com.hash.home.data.api.eyeApi
import com.hash.home.data.model.EyeRecommendResponse
import com.hash.net.launch.requestRaw
import com.hash.net.request.RawRequestActionImpl

/** 开眼推荐数据来源；接口直接返回业务数据，不经过项目统一响应包装。 */
class EyeRepository(
    private val udidProvider: () -> String = GlobalUtil::getDeviceId,
) {

    /**
     * 请求一页推荐内容。
     *
     * [url] 首次请求使用首页地址，后续请求直接传服务端返回的 `nextPageUrl`。
     * 服务端当前会在下一页地址中返回 HTTP 协议，这里只升级协议为 HTTPS，不改动其分页参数。
     */
    fun loadRecommend(url: String = EyeApi.HOMEPAGE_RECOMMEND_URL): RawRequestActionImpl<EyeRecommendResponse> {
        return requestRaw {
            eyeApi.homepageRecommend(
                url = url.toSecureEyeUrl(),
                udid = udidProvider(),
            )
        }
    }

    fun loadVideoDetail(videoId: Long) = requestRaw {
        eyeApi.videoDetail(videoId, udidProvider())
    }

    fun loadRelatedVideos(videoId: Long) = requestRaw {
        eyeApi.relatedVideos(videoId, udidProvider())
    }

    internal fun loadVideoReplies(videoId: Long, nextPageUrl: String?) = requestRaw {
        val url = nextPageUrl ?: "${EyeApi.BASE_URL}/api/v2/replies/video?videoId=$videoId"
        val secureUrl = url.toSecureEyeUrl()
        val uri = Uri.parse(secureUrl)
        require(uri.scheme == "https" && uri.host == Uri.parse(EyeApi.BASE_URL).host)
        eyeApi.videoReplies(secureUrl, udidProvider())
    }

    private fun String.toSecureEyeUrl(): String =
        replaceFirst("http://baobab.kaiyanapp.com", EyeApi.BASE_URL)
}
