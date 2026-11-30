package com.hash.home.ui.eye.detail

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.hash.common.base.viewmodel.BaseViewModel
import com.hash.home.data.model.EyeReply
import com.hash.home.data.repository.EyeRepository
import com.hash.home.ui.eye.model.EyeFeedItem
import com.hash.home.ui.eye.model.EyeFeedItemMapper
import com.hash.home.ui.eye.model.EyeVideo

internal class EyeVideoDetailViewModel : BaseViewModel() {
    private val repository = EyeRepository()

    private val mutableDetail = MutableLiveData<EyeVideoDetail>()
    val detail: LiveData<EyeVideoDetail> = mutableDetail

    private var hasRequestedDetail = false

    private val mutableRelated = MutableLiveData<RelatedState>(RelatedState.Loading)
    val related: LiveData<RelatedState> = mutableRelated
    private var requestingRelated = false

    private val mutableReplies = MutableLiveData<RepliesState>()
    val replies: LiveData<RepliesState> = mutableReplies
    private var nextRepliesUrl: String? = null
    private var repliesLoaded = false

    fun load(videoId: Long, preview: EyeVideoDetail?) {
        if (mutableDetail.value == null && preview?.id == videoId) mutableDetail.value = preview
        if (mutableDetail.value?.playUrl == null && !hasRequestedDetail) loadDetail(videoId)
        if (mutableRelated.value == RelatedState.Loading) loadRelated(videoId)
    }

    private fun loadDetail(videoId: Long) {
        hasRequestedDetail = true
        repository.loadVideoDetail(videoId)
            .onBody { payload ->
                val video = EyeFeedItemMapper.mapVideo(payload)?.takeIf { it.id == videoId }?.toDetail()
                if (video != null) {
                    val preview = mutableDetail.value
                    mutableDetail.value = video.copy(
                        coverUrl = video.coverUrl ?: preview?.coverUrl,
                        shareUrl = video.shareUrl ?: preview?.shareUrl,
                    )
                }
            }
            .enqueue(viewModelScope)
    }

    fun loadRelated(videoId: Long) {
        if (requestingRelated) return
        requestingRelated = true
        mutableRelated.value = RelatedState.Loading
        repository.loadRelatedVideos(videoId)
            .onBody { response ->
                val items = EyeFeedItemMapper.map(response.itemList)
                    .filterIsInstance<EyeFeedItem.VideoSmall>()
                    .filterNot { it.video.id == videoId }
                    .distinctBy { it.video.id }
                val promoted = items.firstOrNull { it.video.isAd }
                    ?: items.firstOrNull().takeIf { items.size > 1 }
                mutableRelated.value = RelatedState.Content(items.filterNot { it == promoted }, promoted?.video)
            }
            .onNullData { mutableRelated.value = RelatedState.Content(emptyList()) }
            .onError { mutableRelated.value = RelatedState.Error }
            .onEnd { requestingRelated = false }
            .enqueue(viewModelScope)
    }

    fun loadInitialReplies(videoId: Long) {
        if (!repliesLoaded && mutableReplies.value?.failed != true) loadReplies(videoId)
    }

    fun loadReplies(videoId: Long) {
        val current = mutableReplies.value ?: RepliesState()
        if (current.loading || (repliesLoaded && nextRepliesUrl == null)) return
        val requestedUrl = nextRepliesUrl
        mutableReplies.value = current.copy(loading = true, failed = false)
        repository.loadVideoReplies(videoId, requestedUrl)
            .onBody { page ->
                repliesLoaded = true
                nextRepliesUrl = page.nextPageUrl?.takeIf { it.isNotBlank() && it != requestedUrl }
                val replies = page.itemList.orEmpty()
                    .filter { it.type == "reply" }
                    .mapNotNull { it.data?.takeIf { reply -> !reply.message.isNullOrBlank() } }
                mutableReplies.value = RepliesState(
                    items = (current.items + replies).distinctBy { it.id },
                    hasMore = nextRepliesUrl != null,
                )
            }
            .onNullData {
                repliesLoaded = true
                nextRepliesUrl = null
                mutableReplies.value = RepliesState(items = current.items)
            }
            .onError { mutableReplies.value = current.copy(failed = true) }
            .enqueue(viewModelScope)
    }

    data class RepliesState(
        val items: List<EyeReply> = emptyList(),
        val loading: Boolean = false,
        val failed: Boolean = false,
        val hasMore: Boolean = false,
    )

    sealed interface RelatedState {
        data object Loading : RelatedState
        data object Error : RelatedState
        data class Content(
            val items: List<EyeFeedItem.VideoSmall>,
            val promotedVideo: EyeVideo? = null,
        ) : RelatedState
    }
}
