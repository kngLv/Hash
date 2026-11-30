package com.hash.home.ui.eye.detail

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.viewModels
import androidx.core.view.doOnAttach
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.hash.common.base.activity.BaseBindingActivity
import com.hash.common.ui.insets.applyScrollContentInsets
import com.hash.common.ui.insets.applyTopBarInsets
import com.hash.common.utils.image.ImageLoader
import com.hash.home.R
import com.hash.home.databinding.ActivityEyeVideoDetailBinding
import com.hash.home.databinding.ItemEyeVideoDetailInfoBinding
import com.hash.home.ui.eye.adapter.EyeRecommendAdapter
import com.hash.home.ui.eye.adapter.item.eyeAvatarOptions
import com.hash.home.ui.eye.adapter.item.toDurationText
import com.hash.home.ui.eye.model.EyeFeedItem
import com.hash.home.ui.eye.model.EyeVideo

class EyeVideoDetailActivity : BaseBindingActivity<ActivityEyeVideoDetailBinding>() {

    private val viewModel by viewModels<EyeVideoDetailViewModel>()
    private val videoId by lazy { intent.getLongExtra(EXTRA_VIDEO_ID, 0L) }
    private val relatedAdapter = EyeRecommendAdapter()
    private lateinit var info: ItemEyeVideoDetailInfoBinding
    private var hasAutoPlayed = false

    override fun layoutId(): Int = R.layout.activity_eye_video_detail

    override fun initView() {
        binding.toolbar.applyTopBarInsets()
        binding.toolbar.setTitle(getString(R.string.eye_video_detail))
        binding.toolbar.setBackClickListener { finish() }
        binding.detailList.layoutManager = LinearLayoutManager(this)
        info = ItemEyeVideoDetailInfoBinding.inflate(LayoutInflater.from(this), binding.detailList, false)
        info.videoPlayer.showNotification = false
        binding.detailList.apply {
            adapter = ConcatAdapter(DetailHeaderAdapter(info.root), relatedAdapter)
            applyScrollContentInsets()
        }
        renderDetail()
    }

    override fun listener() {
        info.relatedStatus.setOnClickListener { if (videoId > 0) viewModel.loadRelated(videoId) }
        relatedAdapter.setOnItemClickListener { adapter, _, position ->
            val item = adapter.getItemOrNull(position) as? EyeFeedItem.VideoSmall
                ?: return@setOnItemClickListener
            info.videoPlayer.pause()
            startActivity(createIntent(this, item.video))
        }
    }

    override fun observer() {
        viewModel.detail.observe(this) { renderDetail() }
        viewModel.related.observe(this, ::renderRelated)
    }

    override fun loadData() {
        if (videoId <= 0) return
        val preview = intent.getBundleExtra(EXTRA_VIDEO_PREVIEW)?.let(EyeVideoDetail::fromBundle)
        viewModel.load(videoId, preview)
    }

    override fun onRestoreData(savedInstanceState: Bundle) {
        hasAutoPlayed = savedInstanceState.getBoolean(STATE_HAS_AUTO_PLAYED)
        loadData()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_HAS_AUTO_PLAYED, hasAutoPlayed)
    }

    override fun onPostResume() {
        super.onPostResume()
        autoPlayIfReady()
    }

    override fun onStop() {
        info.videoPlayer.pause()
        super.onStop()
    }

    override fun onDestroy() {
        info.videoPlayer.releasePlayback()
        super.onDestroy()
    }

    private fun renderDetail() {
        val detail = viewModel.detail.value
        val media = detail?.toMedia()
        info.videoPlayer.isVisible = media != null
        if (media != null) {
            info.videoPlayer.setMedia(media)
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) autoPlayIfReady()
        }

        info.videoInfo.isVisible = detail != null
        info.relatedSection.isVisible = videoId > 0
        if (detail == null) return
        info.videoTitle.text = detail.title.ifBlank { getString(R.string.eye_video_detail) }
        info.videoMeta.text = listOfNotNull(
            detail.category?.takeIf(String::isNotBlank)?.let { "#$it" },
            detail.durationSeconds.takeIf { it > 0 }?.toDurationText(),
        ).joinToString("  ·  ")
        info.videoMeta.isVisible = info.videoMeta.text.isNotEmpty()
        info.authorRow.isVisible = !detail.author.isNullOrBlank()
        info.authorName.text = detail.author
        info.authorAvatar.isVisible = !detail.authorAvatar.isNullOrBlank()
        if (info.authorRow.isVisible && info.authorAvatar.isVisible) {
            ImageLoader.load(info.authorAvatar, detail.authorAvatar, eyeAvatarOptions)
        }
        info.videoDescription.text = detail.description
        info.videoDescription.isVisible = detail.description.isNotBlank()
    }

    private fun autoPlayIfReady() {
        if (hasAutoPlayed || !info.videoPlayer.isVisible || isFinishing) return
        if (!info.videoPlayer.isAttachedToWindow) {
            info.videoPlayer.doOnAttach {
                if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) autoPlayIfReady()
            }
            return
        }
        hasAutoPlayed = true
        info.videoPlayer.play()
    }

    private fun renderRelated(state: EyeVideoDetailViewModel.RelatedState) {
        val items = (state as? EyeVideoDetailViewModel.RelatedState.Content)?.items.orEmpty()
        info.relatedStatus.apply {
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

    companion object {
        private const val EXTRA_VIDEO_ID = "eyeVideoId"
        private const val EXTRA_VIDEO_PREVIEW = "eyeVideoPreview"
        private const val STATE_HAS_AUTO_PLAYED = "eyeHasAutoPlayed"

        fun createIntent(context: Context, videoId: Long) =
            Intent(context, EyeVideoDetailActivity::class.java).putExtra(EXTRA_VIDEO_ID, videoId)

        internal fun createIntent(context: Context, video: EyeVideo) =
            createIntent(context, video.id).putExtra(EXTRA_VIDEO_PREVIEW, video.toDetail().toBundle())
    }
}

private class DetailHeaderAdapter(private val header: View) :
    RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    override fun getItemCount(): Int = 1

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        object : RecyclerView.ViewHolder(header) {}

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) = Unit
}
