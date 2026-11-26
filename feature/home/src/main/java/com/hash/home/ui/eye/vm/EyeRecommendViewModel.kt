package com.hash.home.ui.eye.vm

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hash.home.data.api.EyeApi
import com.hash.home.data.model.EyeRecommendItem
import com.hash.home.data.repository.EyeRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * 管理开眼推荐的首屏、刷新与分页。
 *
 * 分页不维护本地页码，而是保存服务端返回的 `nextPageUrl`；这样 `adIndex` 等由服务端维护的
 * 分页参数不会丢失。
 */
class EyeRecommendViewModel : ViewModel() {

    private val repository = EyeRepository()
    private val items = mutableListOf<EyeRecommendItem>()

    private var nextPageUrl: String? = null
    private var isRequesting = false

    /** 是否还存在服务端提供的下一页地址。 */
    val hasMore: Boolean
        get() = !nextPageUrl.isNullOrBlank()

    private val _recommendItems = MutableLiveData<List<EyeRecommendItem>>()
    /** 当前已加载的全部卡片；列表为空时表示刷新后的首屏数据。 */
    val recommendItems: LiveData<List<EyeRecommendItem>> = _recommendItems

    private val _errorMessage = MutableLiveData<String>()
    val errorMessage: LiveData<String> = _errorMessage

    /** 首次进入时加载；已加载过首屏则不重复请求。 */
    fun loadInitial(): Boolean {
        if (_recommendItems.value != null) return false
        return request(EyeApi.HOMEPAGE_RECOMMEND_URL)
    }

    /** 从首页地址重新请求，并以新结果替换已有卡片。 */
    fun refresh(): Boolean {
        if (isRequesting) return false
        items.clear()
        nextPageUrl = null
        return request(EyeApi.HOMEPAGE_RECOMMEND_URL)
    }

    /** 使用上一页响应中的 `nextPageUrl` 请求并追加下一页卡片。 */
    fun loadMore(): Boolean = nextPageUrl?.let(::request) ?: false

    private fun request(url: String): Boolean {
        if (isRequesting) return false
        isRequesting = true
        viewModelScope.launch {
            try {
                val response = repository.loadRecommend(url)
                nextPageUrl = response.nextPageUrl
                // 空列表代表本次是首屏／刷新；已有内容时说明是在加载下一页。
                items += response.itemList
                // 发布不可变快照，避免后续追加分页时改动已被观察者使用的列表。
                _recommendItems.value = items.toList()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                _errorMessage.value = error.message ?: "开眼推荐加载失败，请稍后重试"
            } finally {
                isRequesting = false
            }
        }
        return true
    }
}
