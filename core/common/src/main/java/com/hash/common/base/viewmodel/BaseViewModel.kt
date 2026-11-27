package com.hash.common.base.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

abstract class BaseViewModel : ViewModel() {

    private val mutableLoading = MutableStateFlow<Boolean?>(null)
    /** null 表示关闭，非空值表示显示及其是否允许点击取消。 */
    val loading = mutableLoading.asStateFlow()

    /** 请求显示 Loading，重复调用保持当前状态。 */
    protected fun showLoading(cancelable: Boolean = true) {
        mutableLoading.compareAndSet(null, cancelable)
    }

    /** 请求关闭 Loading。 */
    protected fun dismissLoading() {
        mutableLoading.value = null
    }
}
