package com.hash.common.base.fragment

import android.os.Bundle
import android.view.View
import com.hash.common.base.viewmodel.BaseViewModel
import com.hash.common.ui.loading.LoadingController
import com.hash.common.ui.loading.observeLoading

/**
 * 应用内 Fragment 基类。
 *
 * 页面可按需调用 [showLoading] 和 [dismissLoading]。
 */
abstract class BaseAppFragment : BaseFragment() {

    private var loadingController: LoadingController? = null

    /** 返回使用默认 Loading 的 ViewModel。 */
    protected open fun loadingViewModel(): BaseViewModel? = null

    /** 是否允许用户关闭 ViewModel 触发的 Loading 弹窗。 */
    protected open val loadingCancelable: Boolean = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        loadingViewModel()?.let { viewModel ->
            viewLifecycleOwner.observeLoading(viewModel) { loading ->
                if (loading) showLoading(cancelable = loadingCancelable) else dismissLoading()
            }
        }
    }

    /** 显示当前 Fragment 的 Loading，取消只关闭弹窗。 */
    protected fun showLoading(cancelable: Boolean = false) {
        val owner = viewLifecycleOwnerLiveData.value ?: return
        val host = activity ?: return
        val controller = loadingController ?: LoadingController(host, owner.lifecycle)
            .also { loadingController = it }
        controller.show(cancelable)
    }

    /** 隐藏当前 Fragment 的默认 Loading。 */
    protected fun dismissLoading() {
        loadingController?.dismiss()
    }

    override fun onDestroyView() {
        dismissLoading()
        loadingController = null
        super.onDestroyView()
    }
}
