package com.hash.home.ui.eye.detail

import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.chad.library.adapter4.QuickAdapterHelper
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
        binding.replyStatus.apply {
            (parent as ViewGroup).removeView(this)
            layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            )
        }
        binding.replyList.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = QuickAdapterHelper.Builder(replyAdapter).build()
                .addAfterAdapter(DetailSingleViewAdapter(binding.replyStatus))
                .adapter
            applyScrollContentInsets()
        }
    }

    override fun listener() {
        binding.replyStatus.setOnClickListener { if (videoId > 0) viewModel.loadReplies(videoId) }
    }

    override fun observer() {
        viewModel.replies.observe(viewLifecycleOwner) { state ->
            replyAdapter.submitList(state.items)
            binding.replyStatus.apply {
                isVisible = state.loading || state.failed || state.hasMore || state.items.isEmpty()
                isEnabled = state.failed || (state.hasMore && !state.loading)
                setText(
                    when {
                        state.loading -> R.string.eye_reply_loading
                        state.failed -> R.string.eye_reply_retry
                        state.hasMore -> R.string.eye_reply_more
                        else -> R.string.eye_reply_empty
                    },
                )
            }
        }
    }

    override fun onDestroyView() {
        binding.replyList.adapter = null
        super.onDestroyView()
    }
}
