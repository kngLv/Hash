package com.hash.home.data.api

import com.hash.home.data.model.EyePayload
import com.hash.home.data.model.EyeRecommendResponse
import com.hash.home.data.model.EyeRepliesResponse
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url

/** 开眼首页推荐与视频详情接口。 */
internal interface EyeApi {

    /** 首页“推荐”列表；首屏传 [HOMEPAGE_RECOMMEND_URL]，分页传响应中的 nextPageUrl。 */
    @GET
    suspend fun homepageRecommend(
        @Url url: String,
        @Query("udid") udid: String,
    ): EyeRecommendResponse

    /** 获取指定视频的主体详情，包括播放地址、封面、作者和互动数据。 */
    @GET("$BASE_URL/api/v2/video/{videoId}")
    suspend fun videoDetail(
        @Path("videoId") videoId: Long,
        @Query("udid") udid: String,
    ): EyePayload

    /** 获取指定视频的相关推荐列表。 */
    @GET("$BASE_URL/api/v4/video/related")
    suspend fun relatedVideos(
        @Query("id") videoId: Long,
        @Query("udid") udid: String,
    ): EyeRecommendResponse

    /** 获取指定视频的评论列表。 */
    @GET
    suspend fun videoReplies(
        @Url url: String,
        @Query("udid") udid: String,
    ): EyeRepliesResponse

    companion object {
        const val BASE_URL = "https://baobab.kaiyanapp.com"
        const val HOMEPAGE_RECOMMEND_URL = "$BASE_URL/api/v5/index/tab/allRec"
    }
}
