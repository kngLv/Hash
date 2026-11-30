package com.hash.home.data.model

import com.google.gson.annotations.SerializedName

internal data class EyeRepliesResponse(
    @field:SerializedName("itemList") val itemList: List<EyeReplyItem>? = null,
    @field:SerializedName("nextPageUrl") val nextPageUrl: String? = null,
)

internal data class EyeReplyItem(
    @field:SerializedName("type") val type: String? = null,
    @field:SerializedName("data") val data: EyeReply? = null,
)

internal data class EyeReply(
    @field:SerializedName("id") val id: Long = 0,
    @field:SerializedName("message") val message: String? = null,
    @field:SerializedName("createTime") val createTime: Long = 0,
    @field:SerializedName("likeCount") val likeCount: Long = 0,
    @field:SerializedName("user") val user: EyeReplyUser? = null,
)

internal data class EyeReplyUser(
    @field:SerializedName("nickname") val nickname: String? = null,
    @field:SerializedName("avatar") val avatar: String? = null,
)
