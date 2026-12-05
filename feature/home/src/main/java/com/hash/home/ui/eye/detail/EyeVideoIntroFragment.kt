package com.hash.home.ui.eye.detail

import android.content.Intent
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.chad.library.adapter4.QuickAdapterHelper
import com.hash.common.base.fragment.BaseBindingFragment
import com.hash.common.shared.favorite.FavoriteEyeVideoSnapshot
import com.hash.common.shared.favorite.FavoriteStore
import com.hash.common.ui.insets.applyScrollContentInsets
import com.hash.common.utils.image.ImageLoader
import com.hash.home.R
import com.hash.home.databinding.FragmentEyeVideoIntroBinding
import com.hash.home.ui.eye.adapter.EyeRecommendAdapter
import com.hash.home.ui.eye.adapter.item.eyeAvatarOptions
import com.hash.home.ui.eye.model.EyeFeedItem

class EyeVideoIntroFragment : BaseBindingFragment<FragmentEyeVideoIntroBinding>() {
    private val viewModel by activityViewModels<EyeVideoDetailViewModel>()
    private val relatedAdapter = EyeRecommendAdapter()
    private val host get() = requireActivity() as EyeVideoDetailActivity

    override fun layoutId(): Int = R.layout.fragment_eye_video_intro

    override fun initView() {
        // 将简介挂为列表头，让它随推荐列表一起滚动。
        (binding.introHeader.parent as ViewGroup).removeView(binding.introHeader)
        binding.introHeader.layoutParams = RecyclerView.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
        )
        binding.detailList.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = QuickAdapterHelper.Builder(relatedAdapter).build()
                .addBeforeAdapter(DetailSingleViewAdapter(binding.introHeader))
                .adapter
            applyScrollContentInsets()
        }

        binding.videoInfo.isVisible = false
        binding.relatedSection.isVisible = host.videoId > 0
    }

    override fun listener() {
        binding.favoriteVideo.setOnClickListener {
            val detail = viewModel.detail.value ?: return@setOnClickListener
            if (FavoriteStore.getEyeVideos().any { it.videoId == detail.id }) {
                FavoriteStore.removeEyeVideo(detail.id)
            } else {
                FavoriteStore.saveEyeVideo(
                    FavoriteEyeVideoSnapshot(
                        videoId = detail.id, title = detail.title, description = detail.description,
                        coverUrl = detail.coverUrl, playUrl = detail.playUrl, authorName = detail.author,
                    ),
                )
            }
            renderFavorite(detail.id)
        }
        binding.shareVideo.setOnClickListener {
            val text = viewModel.detail.value?.shareText?.takeIf(String::isNotEmpty)
                ?: return@setOnClickListener
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            startActivity(Intent.createChooser(intent, null))
        }
        binding.relatedStatus.setOnClickListener { viewModel.loadRelated(host.videoId) }
        relatedAdapter.setOnItemClickListener { adapter, _, position ->
            val item = adapter.getItemOrNull(position) as? EyeFeedItem.VideoSmall
                ?: return@setOnItemClickListener
            host.openRelated(item.video)
        }
    }

    override fun observer() {
        viewModel.detail.observe(viewLifecycleOwner) { detail ->
            binding.videoInfo.isVisible = true
            binding.videoTitle.text = detail.title.ifBlank { getString(R.string.eye_video_detail) }
            binding.authorRow.isVisible = !detail.author.isNullOrBlank()
            binding.authorName.text = detail.author
            binding.authorAvatar.isVisible = !detail.authorAvatar.isNullOrBlank()
            if (binding.authorRow.isVisible && binding.authorAvatar.isVisible) {
                ImageLoader.load(binding.authorAvatar, detail.authorAvatar, eyeAvatarOptions)
            }
            binding.videoDescription.text = detail.description
            binding.videoDescription.isVisible = detail.description.isNotBlank()
            binding.shareVideo.isEnabled = detail.shareText.isNotEmpty()
            renderFavorite(detail.id)
        }
        viewModel.related.observe(viewLifecycleOwner) { state ->
            val items = (state as? EyeVideoDetailViewModel.RelatedState.Content)?.items.orEmpty()
            binding.relatedStatus.apply {
                isVisible = items.isEmpty()
                isEnabled = state == EyeVideoDetailViewModel.RelatedState.Error
                setText(
                    when (state) {
                        EyeVideoDetailViewModel.RelatedState.Loading -> R.string.eye_related_loading
                        EyeVideoDetailViewModel.RelatedState.Error -> R.string.eye_related_retry
                        is EyeVideoDetailViewModel.RelatedState.Content -> R.string.eye_related_empty
                    },
                )
            }
            relatedAdapter.submitList(items)
        }
    }

    private fun renderFavorite(videoId: Long) {
        binding.favoriteVideo.setText(
            if (FavoriteStore.getEyeVideos().any { it.videoId == videoId }) "已收藏" else "收藏",
        )
    }

    override fun onDestroyView() {
        binding.detailList.adapter = null
        super.onDestroyView()
    }
}
