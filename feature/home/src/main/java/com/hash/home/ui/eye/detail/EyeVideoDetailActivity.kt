package com.hash.home.ui.eye.detail

import android.app.Activity
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import androidx.activity.OnBackPressedCallback
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.doOnAttach
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.core.view.marginTop
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.core.widget.TextViewCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.alibaba.android.arouter.facade.annotation.Route
import com.alibaba.android.arouter.launcher.ARouter
import com.google.android.material.appbar.AppBarLayout
import com.hash.common.R as CommonR
import com.hash.common.base.activity.BaseBindingActivity
import com.hash.common.ext.showToast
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
import com.hash.video.api.VideoOverlayResult
import com.hash.video.api.VideoSystemOverlay
import com.hash.video.ui.interaction.VideoPlaybackAdjustments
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
    private var playerOffset = 0
    private var playerCollapsible = true
    /** 当前页面是否应接管同一开眼视频的系统悬浮窗播放。 */
    private var shouldRestoreOverlay = false
    private val moreDialog by lazy { EyeVideoMoreDialog(this, ::startOverlayPlayback) }
    private var originalRequestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    private val fullscreenBackCallback = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() = closeFullscreen()
    }
    private val collapsedBackground by lazy { ContextCompat.getColor(this, CommonR.color.background) }
    private val collapsedBackColor by lazy { ContextCompat.getColor(this, CommonR.color.textTitle) }
    private val collapsedActionColor by lazy { ContextCompat.getColor(this, CommonR.color.primary) }

    override fun layoutId(): Int = R.layout.activity_eye_video_detail

    override fun useDarkStatusBarIcons(): Boolean = false

    override fun initView() {
        resolveOverlayForDetail()
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val topInset = insets.getInsets(
                WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout(),
            ).top
            // 用外边距留出状态栏区域，由黑色根布局绘制背景。
            if (binding.detailContent.marginTop != topInset) {
                binding.detailContent.updateLayoutParams<ViewGroup.MarginLayoutParams> { topMargin = topInset }
            }
            insets
        }
        binding.root.doOnAttach { ViewCompat.requestApplyInsets(it) }
        binding.videoPlayer.showNotification = false
        updateInlinePlayerHeight(resources.configuration)
        binding.fullscreenVideoPlayer.apply {
            playbackToken = binding.videoPlayer.playbackToken
            showNotification = false
            // 让全屏控件避开系统栏和屏幕缺口，视频画面仍可铺满窗口。
            ViewCompat.setOnApplyWindowInsetsListener(panel) { view, insets ->
                val safeArea = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout(),
                )
                view.updatePadding(safeArea.left, safeArea.top, safeArea.right, safeArea.bottom)
                insets
            }
        }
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
        val playbackAdjustments = VideoPlaybackAdjustments(this)
        binding.videoPlayer.panel.apply {
            onBackClick = ::finish
            onMoreClick = { moreDialog.show() }
            onBrightnessGesture = playbackAdjustments::adjustBrightness
            onVolumeGesture = playbackAdjustments::adjustVolume
            onLandscapeClick = { showFullscreen(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE) }
            onPortraitClick = { showFullscreen(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT) }
        }
        binding.fullscreenVideoPlayer.panel.apply {
            onBrightnessGesture = playbackAdjustments::adjustBrightness
            onVolumeGesture = playbackAdjustments::adjustVolume
            onBackClick = ::closeFullscreen
            onMoreClick = { moreDialog.show() }
        }
        onBackPressedDispatcher.addCallback(this, fullscreenBackCallback)
        binding.collapsedBack.setOnClickListener { finish() }
        binding.resumePlayback.setOnClickListener {
            binding.playerAppBar.setExpanded(true, true)
            binding.videoPlayer.play()
        }
        binding.playerAppBar.addOnOffsetChangedListener(AppBarLayout.OnOffsetChangedListener { _, offset ->
            playerOffset = offset
            renderPlayerCollapse()
            if (offset == 0 && !playerCollapsible) updatePlayerScrollFlags()
        })
        binding.playerHeader.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            renderPlayerCollapse()
        }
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

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateInlinePlayerHeight(newConfig)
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

    private fun updateInlinePlayerHeight(configuration: Configuration) {
        // 竖屏视频也为简介与评论留出可滚动区域。
        binding.videoPlayer.maxDisplayHeightPx =
            (configuration.screenHeightDp * resources.displayMetrics.density * 0.42f).toInt()
    }

    private fun showFullscreen(orientation: Int) {
        if (fullscreenBackCallback.isEnabled) return
        val media = viewModel.detail.value?.toMedia() ?: return
        binding.videoPlayer.cancelTouchGestures()
        originalRequestedOrientation = requestedOrientation
        fullscreenBackCallback.isEnabled = true
        val player = binding.fullscreenVideoPlayer
        player.setMedia(media)
        player.isVisible = true
        // 画面在使用同一个播放凭证的两个 View 之间迁移，保留当前进度和播放状态。
        if (player.playbackState.value.media == media) {
            player.attachRender()
        } else {
            hasAutoPlayed = true
            player.play()
        }
        binding.detailContent.isInvisible = true
        WindowCompat.getInsetsController(window, binding.root).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
        requestedOrientation = orientation
    }

    private fun closeFullscreen() {
        if (!fullscreenBackCallback.isEnabled) return
        binding.fullscreenVideoPlayer.cancelTouchGestures()
        fullscreenBackCallback.isEnabled = false
        binding.detailContent.isVisible = true
        binding.videoPlayer.attachRender()
        binding.fullscreenVideoPlayer.panel.hideControls()
        binding.fullscreenVideoPlayer.isVisible = false
        requestedOrientation = originalRequestedOrientation
        WindowCompat.getInsetsController(window, binding.root).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
            show(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun renderPlayer(detail: EyeVideoDetail?) {
        val media = detail?.toMedia()
        binding.playerHeader.isVisible = media != null
        if (media != null) {
            binding.videoPlayer.setMedia(media)
            if (shouldRestoreOverlay && restoreOverlayIfMatches()) shouldRestoreOverlay = false
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) autoPlayIfReady()
        } else {
            renderPlayerCollapse()
        }
    }

    private fun autoPlayIfReady() {
        if (hasAutoPlayed || !binding.playerHeader.isVisible || isFinishing) return
        if (!binding.videoPlayer.isAttachedToWindow) {
            binding.videoPlayer.doOnAttach {
                if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) autoPlayIfReady()
            }
            return
        }
        hasAutoPlayed = true
        binding.videoPlayer.play()
    }

    private fun startOverlayPlayback() {
        moreDialog.dismiss()
        when (VideoSystemOverlay.enter(this, binding.videoPlayer.playbackToken, createOverlayReturnIntent())) {
            VideoOverlayResult.SHOWN -> finish()
            VideoOverlayResult.ALREADY_SHOWN -> Unit
            VideoOverlayResult.PERMISSION_REQUIRED -> startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
            else -> getString(R.string.news_detail_float_unavailable).showToast()
        }
    }

    /**
     * 打开详情时只接管同一视频的小窗；其他详情留下的悬浮播放必须立即关闭，避免错误续播。
     * 真正的画面移交在播放器已有目标媒体后执行，确保渲染容器已准备好。
     */
    private fun resolveOverlayForDetail() {
        shouldRestoreOverlay = false
        val overlayMedia = VideoSystemOverlay.currentMediaOrNull() ?: return
        shouldRestoreOverlay = overlayMedia.contentKey == "eye:$videoId"
        if (!shouldRestoreOverlay) VideoSystemOverlay.close()
    }

    private fun restoreOverlayIfMatches(): Boolean =
        VideoSystemOverlay.restoreIfMatches(binding.videoPlayer.playbackToken) {
            it.contentKey == "eye:$videoId"
        }

    private fun createOverlayReturnIntent(): PendingIntent = PendingIntent.getActivity(
        this,
        videoId.hashCode(),
        Intent(this, EyeVideoDetailActivity::class.java)
            .putExtra(EXTRA_VIDEO_ID, videoId)
            .putExtra(EXTRA_VIDEO_PREVIEW, intent.getBundleExtra(EXTRA_VIDEO_PREVIEW)),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun setPlayerCollapsible(collapsible: Boolean) {
        playerCollapsible = collapsible
        updatePlayerScrollFlags()
        if (!collapsible && playerOffset < 0) binding.playerAppBar.setExpanded(true, true)
    }

    private fun updatePlayerScrollFlags() {
        val header = binding.playerHeader
        val params = header.layoutParams as AppBarLayout.LayoutParams
        // 展开动画需要当前滚动范围，等偏移归零后再锁住播放器。
        val flags = if (playerCollapsible || playerOffset < 0) {
            AppBarLayout.LayoutParams.SCROLL_FLAG_SCROLL or
                AppBarLayout.LayoutParams.SCROLL_FLAG_EXIT_UNTIL_COLLAPSED or
                AppBarLayout.LayoutParams.SCROLL_FLAG_SNAP
        } else {
            AppBarLayout.LayoutParams.SCROLL_FLAG_NO_SCROLL
        }
        if (params.scrollFlags == flags) return
        params.scrollFlags = flags
        header.layoutParams = params
    }

    private fun renderPlayerCollapse() {
        val header = binding.playerHeader
        val player = binding.videoPlayer
        val range = (header.height - header.minimumHeight).coerceAtLeast(0)
        val distance = if (header.isVisible) (-playerOffset).coerceIn(0, range) else 0
        val fraction = if (range > 0) distance.toFloat() / range else 0f
        val scale = if (header.height > 0) 1f - distance.toFloat() / header.height else 1f
        // 抵消 AppBar 的上移，让播放器以可见区域的顶部中心为基准等比缩小。
        player.pivotX = player.width / 2f
        player.pivotY = 0f
        player.translationY = distance.toFloat()
        player.scaleX = scale
        player.scaleY = scale

        val controlsAlpha = (fraction / 0.35f).coerceAtMost(1f)
        val surfaceAlpha = ((fraction - 0.55f) / 0.45f).coerceIn(0f, 1f)
        binding.collapsedPlayback.isInvisible = fraction == 0f
        if (fraction == 0f) return

        val scrim = ColorUtils.setAlphaComponent(Color.BLACK, (controlsAlpha * 96).toInt())
        binding.collapsedPlayback.setBackgroundColor(
            ColorUtils.blendARGB(scrim, collapsedBackground, surfaceAlpha),
        )
        binding.collapsedBack.alpha = controlsAlpha
        binding.resumePlayback.alpha = controlsAlpha
        binding.collapsedDivider.alpha = surfaceAlpha
        val backColor = ColorUtils.blendARGB(Color.WHITE, collapsedBackColor, surfaceAlpha)
        if (binding.collapsedBack.imageTintList?.defaultColor != backColor) {
            binding.collapsedBack.imageTintList = ColorStateList.valueOf(backColor)
        }
        val actionColor = ColorUtils.blendARGB(Color.WHITE, collapsedActionColor, surfaceAlpha)
        if (binding.resumePlayback.currentTextColor != actionColor) {
            binding.resumePlayback.setTextColor(actionColor)
            TextViewCompat.setCompoundDrawableTintList(
                binding.resumePlayback,
                ColorStateList.valueOf(actionColor),
            )
        }
        val controlsReady = controlsAlpha >= 0.5f
        binding.collapsedBack.isEnabled = controlsReady
        binding.resumePlayback.isEnabled = controlsReady
        binding.collapsedPlayback.importantForAccessibility = if (controlsReady) {
            View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
        } else {
            View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        }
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
