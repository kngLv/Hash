package com.hash.home.ui.eye

import androidx.fragment.app.viewModels
import com.hash.common.base.fragment.BaseBindingFragment
import com.hash.common.ext.showToast
import com.hash.home.R
import com.hash.home.databinding.FragmentEyeBinding
import com.hash.home.ui.eye.vm.EyeRecommendViewModel

/**
 * 首页“开眼”Tab。
 *
 * 当前阶段只完成数据请求与分页状态管理，卡片列表 UI 会在后续根据 [EyeRecommendViewModel.recommendItems] 接入。
 */
class EyeFragment : BaseBindingFragment<FragmentEyeBinding>() {

    private val viewModel by viewModels<EyeRecommendViewModel>()

    override fun layoutId(): Int = R.layout.fragment_eye

    override fun initView() = Unit

    override fun loadData() {
        viewModel.loadInitial()
    }

    override fun observer() {
        viewModel.errorMessage.observe(this) { message ->
            message.showToast()
        }
    }
}
