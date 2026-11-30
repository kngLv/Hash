package com.hash.home.ui.eye.detail

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hash.home.data.repository.EyeRepository
import com.hash.home.ui.eye.model.EyeFeedItem
import com.hash.home.ui.eye.model.EyeFeedItemMapper

internal class EyeVideoDetailViewModel : ViewModel() {
    private val repository = EyeRepository()

    private val mutableDetail = MutableLiveData<EyeVideoDetail>()
    val detail: LiveData<EyeVideoDetail> = mutableDetail

    private var hasRequestedDetail = false

    private val mutableRelated = MutableLiveData<RelatedState>(RelatedState.Loading)
    val related: LiveData<RelatedState> = mutableRelated
    private var requestingRelated = false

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
                    mutableDetail.value = video.copy(
                        coverUrl = video.coverUrl?.takeIf(String::isNotBlank) ?: mutableDetail.value?.coverUrl,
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
                mutableRelated.value = RelatedState.Content(items)
            }
            .onNullData { mutableRelated.value = RelatedState.Content(emptyList()) }
            .onError { mutableRelated.value = RelatedState.Error }
            .onEnd { requestingRelated = false }
            .enqueue(viewModelScope)
    }

    sealed interface RelatedState {
        data object Loading : RelatedState
        data object Error : RelatedState
        data class Content(val items: List<EyeFeedItem.VideoSmall>) : RelatedState
    }
}
