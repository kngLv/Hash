package com.hash.home.ui.eye.vm

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.hash.common.base.viewmodel.BaseViewModel
import com.hash.home.data.api.EyeApi
import com.hash.home.data.repository.EyeRepository
import com.hash.home.ui.eye.model.EyeFeedItem
import com.hash.home.ui.eye.model.EyeFeedItemMapper

/**
 * 管理开眼推荐的首屏、刷新与分页。
 *
 * 分页不维护本地页码，而是保存服务端返回的 `nextPageUrl`；这样 `adIndex` 等由服务端维护的
 * 分页参数不会丢失。
 */
class EyeRecommendViewModel : BaseViewModel() {

    private val repository = EyeRepository()

    private var nextPageUrl: String? = null
    private var isRequesting = false

    /** 当前请求是否为加载下一页，供页面结束对应方向的刷新动画。 */
    var isLoadingMore = false
        private set

    /** 是否还存在服务端提供的下一页地址。 */
    val hasMore: Boolean
        get() = !nextPageUrl.isNullOrBlank()

    private val _recommendItems = MutableLiveData<List<EyeFeedItem>>()
    /** 当前已加载的全部卡片。 */
    val recommendItems: LiveData<List<EyeFeedItem>> = _recommendItems

    private val _errorMessage = MutableLiveData<String>()
    val errorMessage: LiveData<String> = _errorMessage

    /** 首次进入时加载；已加载过首屏则不重复请求。 */
    fun loadInitial(): Boolean {
        return _recommendItems.value == null && request(EyeApi.HOMEPAGE_RECOMMEND_URL, append = false)
    }

    /** 从首页地址重新请求，并以新结果替换已有卡片。 */
    fun refresh(): Boolean {
        if (isRequesting) return false
        nextPageUrl = null
        return request(EyeApi.HOMEPAGE_RECOMMEND_URL, append = false)
    }

    /** 使用上一页响应中的 `nextPageUrl` 请求并追加下一页卡片。 */
    fun loadMore(): Boolean = nextPageUrl?.let { request(it, append = true) } ?: false

    private fun request(url: String, append: Boolean): Boolean {
        if (isRequesting) return false
        isRequesting = true
        isLoadingMore = append
        // 首次加载或首次加载失败后的重试，使用页面统一 Loading；已有列表时只保留刷新控件动画。
        val shouldShowPageLoading = !append && _recommendItems.value == null
        if (shouldShowPageLoading) showLoading()

        repository.loadRecommend(url)
            .onBody { response ->
                nextPageUrl = response.nextPageUrl
                val pageItems = EyeFeedItemMapper.map(response.itemList)
                _recommendItems.value = if (append) {
                    _recommendItems.value.orEmpty() + pageItems
                } else {
                    pageItems
                }
            }
            .onError { error ->
                _errorMessage.value = error.message ?: "开眼推荐加载失败，请稍后重试"
            }
            .onEnd {
                isRequesting = false
                if (shouldShowPageLoading) dismissLoading()
            }
            .enqueue(viewModelScope)
        return true
    }
}
