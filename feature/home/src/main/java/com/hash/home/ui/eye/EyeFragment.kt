package com.hash.home.ui.eye

import android.widget.TextView
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.hash.common.base.fragment.BaseBindingFragment
import com.hash.common.ext.showToast
import com.hash.home.R
import com.hash.home.databinding.FragmentEyeBinding
import com.hash.home.ui.eye.adapter.EyeRecommendAdapter
import com.hash.home.ui.eye.detail.EyeVideoDetailActivity
import com.hash.home.ui.eye.model.EyeFeedItem
import com.hash.home.ui.eye.model.EyeVideo
import com.hash.home.ui.eye.vm.EyeRecommendViewModel

/**
 * 首页“开眼”Tab。
 */
class EyeFragment : BaseBindingFragment<FragmentEyeBinding>() {

    private val viewModel by viewModels<EyeRecommendViewModel>()
    private val adapter by lazy { EyeRecommendAdapter(onEditorVideoClick = ::openVideo) }

    override fun loadingViewModel() = viewModel

    override fun layoutId(): Int = R.layout.fragment_eye

    override fun initView() {
        adapter.isStateViewEnable = true
        binding.recycler.layoutManager = LinearLayoutManager(requireContext())
        binding.recycler.adapter = adapter
    }

    override fun loadData() {
        viewModel.loadInitial()
    }

    override fun observer() {
        viewModel.recommendItems.observe(viewLifecycleOwner) { items ->
            if (items.isEmpty()) {
                adapter.setStateViewLayout(requireContext(), com.hash.common.R.layout.layout_empty)
            }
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
        }
        viewModel.errorMessage.observe(viewLifecycleOwner) { message ->
            if (viewModel.isLoadingMore) {
                binding.refreshLayout.finishLoadMore(false)
            } else {
                binding.refreshLayout.finishRefresh(false)
            }
            if (viewModel.recommendItems.value.isNullOrEmpty()) {
                adapter.setStateViewLayout(requireContext(), com.hash.common.R.layout.layout_error)
                adapter.stateView?.findViewById<TextView>(com.hash.common.R.id.stateMessage)?.text = message
            }
            // 网络异常已由 LvHttp 全局处理提示；页面这里只负责展示错误状态，避免重复 Toast。
        }
    }

    override fun listener() {
        adapter.setOnItemClickListener { adapter, _, position ->
            when (val item = adapter.getItemOrNull(position)) {
                is EyeFeedItem.FollowVideo -> openVideo(item.video)
                is EyeFeedItem.VideoSmall -> openVideo(item.video)
                else -> Unit
            }
        }
        adapter.setOnItemLongClickListener { adapter, _, position ->
            adapter.getItemOrNull(position)?.let { item ->
                "开眼卡片：${item.typeLabel()}".showToast()
            }
            true
        }
        binding.refreshLayout.setOnRefreshListener {
            binding.refreshLayout.resetNoMoreData()
            if (!viewModel.refresh()) binding.refreshLayout.finishRefresh()
        }
        binding.refreshLayout.setOnLoadMoreListener {
            if (!viewModel.loadMore()) binding.refreshLayout.finishLoadMore()
        }
    }

    private fun openVideo(video: EyeVideo) {
        startActivity(EyeVideoDetailActivity.createIntent(requireContext(), video))
    }

    /** 仅用于当前开眼列表的调试，方便区分服务端下发的异构卡片。 */
    private fun EyeFeedItem.typeLabel(): String = when (this) {
        is EyeFeedItem.EditorCollection -> "squareCardCollection（编辑精选）"
        is EyeFeedItem.SectionHeader -> "textCard/header5（分区标题）"
        is EyeFeedItem.FollowVideo -> "followCard（关注视频）"
        is EyeFeedItem.VideoSmall -> "videoSmallCard（小视频）"
        is EyeFeedItem.SectionFooter -> "textCard/footer2（分区底部）"
    }
}
