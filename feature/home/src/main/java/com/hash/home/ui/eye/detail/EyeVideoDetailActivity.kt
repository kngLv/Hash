package com.hash.home.ui.eye.detail

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.core.view.doOnAttach
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.tabs.TabLayout
import com.hash.common.base.activity.BaseBindingActivity
import com.hash.common.ui.insets.applyScrollContentInsets
import com.hash.common.ui.insets.applyTopBarInsets
import com.hash.common.utils.image.ImageLoader
import com.hash.home.R
import com.hash.home.databinding.ActivityEyeVideoDetailBinding
import com.hash.home.databinding.ItemEyeVideoDetailInfoBinding
import com.hash.home.ui.eye.adapter.EyeRecommendAdapter
import com.hash.home.ui.eye.adapter.item.eyeAvatarOptions
import com.hash.home.ui.eye.adapter.item.eyeDetailCoverOptions
import com.hash.home.ui.eye.model.EyeFeedItem
import com.hash.home.ui.eye.model.EyeVideo
import com.hash.video.api.VideoPlaybackStatus
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class EyeVideoDetailActivity : BaseBindingActivity<ActivityEyeVideoDetailBinding>() {

    private val viewModel by viewModels<EyeVideoDetailViewModel>()
    private val videoId by lazy { intent.getLongExtra(EXTRA_VIDEO_ID, 0L) }
    private val relatedAdapter = EyeRecommendAdapter(flatVideoRows = true)
    private val replyAdapter = EyeReplyAdapter()
    private lateinit var info: ItemEyeVideoDetailInfoBinding
    private lateinit var replyStatus: TextView
    private var promotedVideo: EyeVideo? = null
    private var hasAutoPlayed = false

    override fun layoutId(): Int = R.layout.activity_eye_video_detail

    override fun useDarkStatusBarIcons(): Boolean = false

    override fun initView() {
        binding.root.applyTopBarInsets()
        binding.videoPlayer.showNotification = false
        // 竖屏视频也为简介与评论留出可滚动区域。
        binding.videoPlayer.maxDisplayHeightPx =
            (resources.configuration.screenHeightDp * resources.displayMetrics.density * 0.42f).toInt()
        binding.detailList.layoutManager = LinearLayoutManager(this)
        info = ItemEyeVideoDetailInfoBinding.inflate(LayoutInflater.from(this), binding.detailList, false)
        binding.detailList.apply {
            adapter = ConcatAdapter(DetailSingleViewAdapter(info.root), relatedAdapter)
            applyScrollContentInsets()
        }
        replyStatus = TextView(this).apply {
            layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            gravity = Gravity.CENTER
            minHeight = (52 * resources.displayMetrics.density).toInt()
            setTextColor(ContextCompat.getColor(context, com.hash.common.R.color.textSecondary))
        }
        binding.replyList.apply {
            layoutManager = LinearLayoutManager(this@EyeVideoDetailActivity)
            adapter = ConcatAdapter(replyAdapter, DetailSingleViewAdapter(replyStatus))
            applyScrollContentInsets()
        }
        binding.detailTabs.apply {
            addTab(newTab().setText(R.string.eye_intro_tab))
            addTab(newTab().setText(R.string.eye_reply_tab))
        }
        renderDetail()
    }

    override fun listener() {
        binding.collapsedBack.setOnClickListener { finish() }
        binding.resumePlayback.setOnClickListener {
            binding.playerAppBar.setExpanded(true, false)
            binding.videoPlayer.play()
        }
        binding.playerAppBar.addOnOffsetChangedListener(AppBarLayout.OnOffsetChangedListener { appBar, offset ->
            binding.collapsedPlayback.isVisible =
                binding.videoPlayer.isVisible && appBar.totalScrollRange > 0 && offset <= -appBar.totalScrollRange
        })
        binding.detailTabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                val showReplies = tab.position == 1
                binding.detailList.isVisible = !showReplies
                binding.replyList.isVisible = showReplies
                if (showReplies && videoId > 0) viewModel.loadInitialReplies(videoId)
            }
            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })
        binding.promotion.setOnClickListener { promotedVideo?.let(::openRelated) }
        replyStatus.setOnClickListener { if (videoId > 0) viewModel.loadReplies(videoId) }
        info.relatedStatus.setOnClickListener { if (videoId > 0) viewModel.loadRelated(videoId) }
        relatedAdapter.setOnItemClickListener { adapter, _, position ->
            val item = adapter.getItemOrNull(position) as? EyeFeedItem.VideoSmall
                ?: return@setOnItemClickListener
            openRelated(item.video)
        }
    }

    override fun observer() {
        viewModel.detail.observe(this) { renderDetail() }
        viewModel.related.observe(this, ::renderRelated)
        viewModel.replies.observe(this, ::renderReplies)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                binding.videoPlayer.playbackState
                    .map { state ->
                        // 被另一页接管后，当前页展示的是封面或暂停帧，仍允许折叠。
                        state.media?.id != "eye:$videoId" || state.status !in FIXED_PLAYER_STATUSES
                    }
                    .distinctUntilChanged()
                    .collect(::setPlayerCollapsible)
            }
        }
    }

    override fun loadData() {
        if (videoId <= 0) return
        val preview = intent.getBundleExtra(EXTRA_VIDEO_PREVIEW)?.let(EyeVideoDetail::fromBundle)
        viewModel.load(videoId, preview)
    }

    override fun onRestoreData(savedInstanceState: Bundle) {
        hasAutoPlayed = savedInstanceState.getBoolean(STATE_HAS_AUTO_PLAYED)
        binding.detailTabs.getTabAt(savedInstanceState.getInt(STATE_SELECTED_TAB))?.select()
        loadData()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_HAS_AUTO_PLAYED, hasAutoPlayed)
        outState.putInt(STATE_SELECTED_TAB, binding.detailTabs.selectedTabPosition)
    }

    override fun onPostResume() {
        super.onPostResume()
        autoPlayIfReady()
    }

    override fun onStop() {
        binding.videoPlayer.pause()
        super.onStop()
    }

    override fun onDestroy() {
        binding.videoPlayer.releasePlayback(retainPlaybackHistory = true)
        super.onDestroy()
    }

    private fun renderDetail() {
        val detail = viewModel.detail.value
        val media = detail?.toMedia()
        binding.videoPlayer.isVisible = media != null
        if (media != null) {
            binding.videoPlayer.setMedia(media)
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) autoPlayIfReady()
        }

        info.videoInfo.isVisible = detail != null
        info.relatedSection.isVisible = videoId > 0
        if (detail == null) return
        info.videoTitle.text = detail.title.ifBlank { getString(R.string.eye_video_detail) }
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
        if (hasAutoPlayed || !binding.videoPlayer.isVisible || isFinishing) return
        if (!binding.videoPlayer.isAttachedToWindow) {
            binding.videoPlayer.doOnAttach {
                if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) autoPlayIfReady()
            }
            return
        }
        hasAutoPlayed = true
        binding.videoPlayer.play()
    }

    private fun setPlayerCollapsible(collapsible: Boolean) {
        val player = binding.videoPlayer
        val params = player.layoutParams as AppBarLayout.LayoutParams
        val flags = if (collapsible) {
            AppBarLayout.LayoutParams.SCROLL_FLAG_SCROLL or
                AppBarLayout.LayoutParams.SCROLL_FLAG_EXIT_UNTIL_COLLAPSED or
                AppBarLayout.LayoutParams.SCROLL_FLAG_SNAP
        } else {
            AppBarLayout.LayoutParams.SCROLL_FLAG_NO_SCROLL
        }
        if (params.scrollFlags == flags) return
        params.scrollFlags = flags
        player.layoutParams = params
        if (!collapsible) binding.playerAppBar.setExpanded(true, false)
    }

    private fun openRelated(video: EyeVideo) {
        binding.videoPlayer.pause()
        startActivity(createIntent(this, video))
    }

    private fun renderRelated(state: EyeVideoDetailViewModel.RelatedState) {
        val items = (state as? EyeVideoDetailViewModel.RelatedState.Content)?.items.orEmpty()
        val promoted = items.firstOrNull { it.video.isAd } ?: items.firstOrNull().takeIf { items.size > 1 }
        promotedVideo = promoted?.video
        binding.promotion.isVisible = promoted != null
        promoted?.video?.let { video ->
            binding.promotionTitle.text = video.title
            binding.promotionLabel.setText(if (video.isAd) R.string.eye_promotion_ad else R.string.eye_promotion_pick)
            ImageLoader.load(binding.promotionCover, video.cover.feed ?: video.cover.detail, eyeDetailCoverOptions)
        }
        val relatedItems = items.filterNot { it == promoted }
        info.relatedStatus.apply {
            isVisible = relatedItems.isEmpty()
            isEnabled = state == EyeVideoDetailViewModel.RelatedState.Error
            setText(
                when (state) {
                    EyeVideoDetailViewModel.RelatedState.Loading -> R.string.eye_related_loading
                    EyeVideoDetailViewModel.RelatedState.Error -> R.string.eye_related_retry
                    is EyeVideoDetailViewModel.RelatedState.Content -> R.string.eye_related_empty
                },
            )
        }
        relatedAdapter.submitList(relatedItems)
    }

    private fun renderReplies(state: EyeVideoDetailViewModel.RepliesState) {
        replyAdapter.submitList(state.items)
        replyStatus.apply {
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

    companion object {
        private const val EXTRA_VIDEO_ID = "eyeVideoId"
        private const val EXTRA_VIDEO_PREVIEW = "eyeVideoPreview"
        private const val STATE_HAS_AUTO_PLAYED = "eyeHasAutoPlayed"
        private const val STATE_SELECTED_TAB = "eyeSelectedTab"
        private val FIXED_PLAYER_STATUSES = setOf(
            VideoPlaybackStatus.PREPARING, VideoPlaybackStatus.BUFFERING, VideoPlaybackStatus.PLAYING,
        )

        fun createIntent(context: Context, videoId: Long) =
            Intent(context, EyeVideoDetailActivity::class.java).putExtra(EXTRA_VIDEO_ID, videoId)

        internal fun createIntent(context: Context, video: EyeVideo) =
            createIntent(context, video.id).putExtra(EXTRA_VIDEO_PREVIEW, video.toDetail().toBundle())
    }
}

private class DetailSingleViewAdapter(private val content: View) :
    RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    override fun getItemCount(): Int = 1

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        object : RecyclerView.ViewHolder(content) {}

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) = Unit
}
