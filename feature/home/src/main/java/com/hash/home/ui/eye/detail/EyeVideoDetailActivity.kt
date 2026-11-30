package com.hash.home.ui.eye.detail

import android.app.Activity
import android.os.Bundle
import androidx.activity.viewModels
import androidx.core.view.doOnAttach
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.alibaba.android.arouter.facade.annotation.Route
import com.alibaba.android.arouter.launcher.ARouter
import com.google.android.material.appbar.AppBarLayout
import com.hash.common.base.activity.BaseBindingActivity
import com.hash.common.ui.helper.ViewPager2Helper
import com.hash.common.ui.indicator.IndicatorNavAdapter
import com.hash.common.ui.insets.applyTopBarInsets
import com.hash.common.utils.image.ImageLoader
import com.hash.home.R
import com.hash.home.databinding.ActivityEyeVideoDetailBinding
import com.hash.home.ui.eye.adapter.item.eyeCoverOptions
import com.hash.home.ui.eye.model.EyeVideo
import com.hash.router.RouterActivityPath
import com.hash.video.api.VideoPlaybackStatus
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import net.lucode.hackware.magicindicator.buildins.commonnavigator.CommonNavigator

@Route(path = RouterActivityPath.Home.EYE_VIDEO_DETAIL)
class EyeVideoDetailActivity : BaseBindingActivity<ActivityEyeVideoDetailBinding>() {

    private val viewModel by viewModels<EyeVideoDetailViewModel>()
    internal val videoId by lazy { intent.getLongExtra(EXTRA_VIDEO_ID, 0L) }
    private var promotedVideo: EyeVideo? = null
    private var hasAutoPlayed = false
    private var indicatorCallback: ViewPager2.OnPageChangeCallback? = null

    override fun layoutId(): Int = R.layout.activity_eye_video_detail

    override fun useDarkStatusBarIcons(): Boolean = false

    override fun initView() {
        binding.root.applyTopBarInsets()
        binding.videoPlayer.showNotification = false
        // 竖屏视频也为简介与评论留出可滚动区域。
        binding.videoPlayer.maxDisplayHeightPx =
            (resources.configuration.screenHeightDp * resources.displayMetrics.density * 0.42f).toInt()
        val tabs = listOf(getString(R.string.eye_intro_tab), getString(R.string.eye_reply_tab))
        binding.detailIndicator.navigator = CommonNavigator(this).apply {
            isAdjustMode = false
            adapter = IndicatorNavAdapter(tabs, textSize = 16f) { position ->
                binding.detailPager.currentItem = position
            }
        }
        indicatorCallback = ViewPager2Helper.bind(binding.detailIndicator, binding.detailPager)
        binding.detailPager.apply {
            offscreenPageLimit = 1
            adapter = object : FragmentStateAdapter(this@EyeVideoDetailActivity) {
                override fun getItemCount() = tabs.size

                override fun createFragment(position: Int): Fragment =
                    if (position == 0) EyeVideoIntroFragment() else EyeVideoRepliesFragment()
            }
        }
        renderPlayer(viewModel.detail.value)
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
        binding.promotion.setOnClickListener { promotedVideo?.let(::openRelated) }
    }

    override fun observer() {
        viewModel.detail.observe(this, ::renderPlayer)
        viewModel.related.observe(this) { state ->
            renderPromotion((state as? EyeVideoDetailViewModel.RelatedState.Content)?.promotedVideo)
        }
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
        binding.videoPlayer.pause()
        super.onStop()
    }

    override fun onDestroy() {
        indicatorCallback?.let(binding.detailPager::unregisterOnPageChangeCallback)
        indicatorCallback = null
        binding.videoPlayer.releasePlayback(retainPlaybackHistory = true)
        super.onDestroy()
    }

    private fun renderPlayer(detail: EyeVideoDetail?) {
        val media = detail?.toMedia()
        binding.videoPlayer.isVisible = media != null
        if (media != null) {
            binding.videoPlayer.setMedia(media)
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) autoPlayIfReady()
        }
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

    internal fun openRelated(video: EyeVideo) {
        binding.videoPlayer.pause()
        open(this, video)
    }

    private fun renderPromotion(video: EyeVideo?) {
        promotedVideo = video
        binding.promotion.isVisible = video != null
        if (video == null) return
        binding.promotionTitle.text = video.title
        binding.promotionLabel.setText(if (video.isAd) R.string.eye_promotion_ad else R.string.eye_promotion_pick)
        val cover = video.cover.feed ?: video.cover.detail
        binding.promotionCover.isVisible = !cover.isNullOrBlank()
        ImageLoader.load(binding.promotionCover, cover, eyeCoverOptions)
    }

    companion object {
        /** 路由必传的视频 ID，用于请求视频详情、相关推荐和评论。 */
        const val EXTRA_VIDEO_ID = "eyeVideoId"

        /** 列表传入的首屏视频数据，可直接展示；缺少播放地址时再请求详情。 */
        private const val EXTRA_VIDEO_PREVIEW = "eyeVideoPreview"

        /** 记录本页是否已触发自动播放，避免 Activity 重建后重复播放。 */
        private const val STATE_HAS_AUTO_PLAYED = "eyeHasAutoPlayed"
        private val FIXED_PLAYER_STATUSES = setOf(
            VideoPlaybackStatus.PREPARING, VideoPlaybackStatus.BUFFERING, VideoPlaybackStatus.PLAYING,
        )

        internal fun open(activity: Activity, video: EyeVideo) {
            ARouter.getInstance()
                .build(RouterActivityPath.Home.EYE_VIDEO_DETAIL)
                .withLong(EXTRA_VIDEO_ID, video.id)
                .withBundle(EXTRA_VIDEO_PREVIEW, video.toDetail().toBundle())
                .navigation(activity)
        }
    }
}
