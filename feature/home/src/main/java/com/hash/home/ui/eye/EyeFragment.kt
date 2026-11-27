package com.hash.home.ui.eye

import android.view.View
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.hash.common.base.fragment.BaseBindingFragment
import com.hash.common.ext.showToast
import com.hash.home.R
import com.hash.home.databinding.FragmentEyeBinding
import com.hash.home.ui.eye.adapter.EyeRecommendAdapter
import com.hash.home.ui.eye.vm.EyeRecommendViewModel

/**
 * 首页“开眼”Tab。
 *
 * 当前阶段只完成数据请求与分页状态管理，卡片列表 UI 会在后续根据 [EyeRecommendViewModel.recommendItems] 接入。
 */
class EyeFragment : BaseBindingFragment<FragmentEyeBinding>() {

    private val viewModel by viewModels<EyeRecommendViewModel>()
    private val adapter by lazy { EyeRecommendAdapter() }

    override fun layoutId(): Int = R.layout.fragment_eye

    override fun initView() {
        binding.recycler.layoutManager = LinearLayoutManager(requireContext())
        binding.recycler.adapter = adapter
    }

    override fun loadData() {
        viewModel.loadInitial()
    }

    override fun observer() {
        viewModel.recommendItems.observe(this) { items ->
            adapter.submitList(items)
            if (viewModel.isLoadingMore) {
                if (viewModel.hasMore) {
                    binding.refreshLayout.finishLoadMore()
                } else {
                    binding.refreshLayout.finishLoadMoreWithNoMoreData()
                }
            } else {
                binding.refreshLayout.finishRefresh()
            }
            binding.errorState.root.visibility = View.GONE
            binding.emptyState.root.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
        }
        viewModel.errorMessage.observe(this) { message ->
            if (viewModel.isLoadingMore) {
                binding.refreshLayout.finishLoadMore(false)
            } else {
                binding.refreshLayout.finishRefresh(false)
            }
            if (viewModel.recommendItems.value.isNullOrEmpty()) {
                binding.emptyState.root.visibility = View.GONE
                binding.errorState.root.visibility = View.VISIBLE
                binding.errorState.stateMessage.text = message
            }
            message.showToast()
        }
    }

    override fun listener() {
        binding.refreshLayout.setOnRefreshListener {
            binding.refreshLayout.resetNoMoreData()
            if (!viewModel.refresh()) binding.refreshLayout.finishRefresh()
        }
        binding.refreshLayout.setOnLoadMoreListener {
            if (!viewModel.loadMore()) binding.refreshLayout.finishLoadMore()
        }
    }
}
