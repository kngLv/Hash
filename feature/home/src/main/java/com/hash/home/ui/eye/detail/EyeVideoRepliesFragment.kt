package com.hash.home.ui.eye.detail

import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.hash.common.R as CommonR
import com.hash.common.base.fragment.BaseBindingFragment
import com.hash.common.ui.insets.applyScrollContentInsets
import com.hash.home.R
import com.hash.home.databinding.FragmentEyeVideoRepliesBinding

class EyeVideoRepliesFragment : BaseBindingFragment<FragmentEyeVideoRepliesBinding>() {
    private val viewModel by activityViewModels<EyeVideoDetailViewModel>()
    private val videoId get() = (requireActivity() as EyeVideoDetailActivity).videoId
    private val replyAdapter = EyeReplyAdapter()

    override fun layoutId(): Int = R.layout.fragment_eye_video_replies

    override fun loadData() {
        if (videoId > 0) viewModel.loadInitialReplies(videoId)
    }

    override fun initView() {
        binding.replyList.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = replyAdapter
            applyScrollContentInsets()
        }
    }

    override fun listener() {
        binding.replyList.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (dy > 0) loadMoreIfAtEnd(recyclerView)
            }

            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    loadMoreIfAtEnd(recyclerView, retry = true)
                }
            }
        })
    }

    override fun observer() {
        val list = binding.replyList
        viewModel.replies.observe(viewLifecycleOwner) { state ->
            val stateLayout = when {
                state.items.isNotEmpty() || state.loading -> null
                state.failed -> CommonR.layout.layout_error
                state.hasMore -> null
                else -> CommonR.layout.layout_empty
            }
            replyAdapter.isStateViewEnable = stateLayout != null
            if (stateLayout != null) {
                replyAdapter.setStateViewLayout(list.context, stateLayout)
                if (state.failed) {
                    replyAdapter.stateView?.setOnClickListener { viewModel.loadReplies(videoId) }
                }
            }
            replyAdapter.submitList(state.items)
        }
    }

    private fun loadMoreIfAtEnd(list: RecyclerView, retry: Boolean = false) {
        val state = viewModel.replies.value ?: return
        if (list.adapter != replyAdapter || !state.hasMore || state.loading || (state.failed && !retry)) return
        if (!list.canScrollVertically(1)) viewModel.loadReplies(videoId)
    }

    override fun onDestroyView() {
        binding.replyList.adapter = null
        replyAdapter.stateView = null
        super.onDestroyView()
    }
}
