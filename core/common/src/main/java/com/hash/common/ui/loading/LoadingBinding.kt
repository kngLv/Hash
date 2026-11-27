package com.hash.common.ui.loading

import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.hash.common.base.viewmodel.BaseViewModel
import kotlinx.coroutines.launch

internal fun LifecycleOwner.observeLoading(
    viewModel: BaseViewModel,
    render: (Boolean?) -> Unit,
) {
    // 后台请求结束时也要关闭已保留的弹窗，首次显示仍由控制器判断生命周期。
    lifecycleScope.launch {
        viewModel.loading.collect { render(it) }
    }
}
