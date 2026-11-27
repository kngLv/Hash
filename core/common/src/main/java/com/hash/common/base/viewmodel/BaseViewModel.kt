package com.hash.common.base.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

abstract class BaseViewModel : ViewModel() {

    private val mutableLoading = MutableStateFlow(false)
    val loading = mutableLoading.asStateFlow()

    /** 请求显示 Loading，重复调用保持当前状态。 */
    protected fun showLoading() {
        mutableLoading.value = true
    }

    /** 请求关闭 Loading。 */
    protected fun dismissLoading() {
        mutableLoading.value = false
    }
}
