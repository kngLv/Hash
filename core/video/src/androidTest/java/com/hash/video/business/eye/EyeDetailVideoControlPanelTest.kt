package com.hash.video.business.eye

import android.graphics.Color
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ProgressBar
import android.widget.SeekBar
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hash.video.R
import com.hash.video.api.VideoMedia
import com.hash.video.api.VideoPlaybackProgress
import com.hash.video.api.VideoPlaybackState
import com.hash.video.ui.adjustment.VideoAdjustmentView
import com.hash.video.ui.gesture.VideoGestureEvent
import com.hash.video.ui.gesture.VideoGesturePhase
import com.hash.video.ui.player.VideoPlayerViewTestActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EyeDetailVideoControlPanelTest {

    @Test
    fun 内嵌播放器返回竖屏时首次测量就使用竖屏宽度() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync {
            val context = instrumentation.targetContext
            val player = EyeDetailVideoPlayerView(context).apply {
                maxDisplayHeightPx = 180
                setMedia(VideoMedia("rotation-test", "file:///sample.mp4", coverWidth = 16, coverHeight = 9))
            }
            val parent = FrameLayout(context).apply {
                addView(player, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            }
            parent.measure(
                View.MeasureSpec.makeMeasureSpec(960, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
            )
            parent.layout(0, 0, 960, 400)
            assertEquals(180, player.height)

            player.maxDisplayHeightPx = 380
            parent.measure(
                View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(960, View.MeasureSpec.EXACTLY),
            )
            assertEquals(225, player.measuredHeight)
        }
    }

    @Test
    fun 详情和全屏面板各自分发底栏操作() {
        ActivityScenario.launch(VideoPlayerViewTestActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val detail = EyeDetailVideoPlayerView(activity)
                activity.setContentView(detail)
                detail.setMedia(VideoMedia("detail-title-test", "file:///sample.mp4", title = "内嵌视频标题"))
                val orientations = mutableListOf<Int>()
                detail.panel.apply {
                    onLandscapeClick = { orientations.add(R.string.video_landscape) }
                    onPortraitClick = { orientations.add(R.string.video_portrait) }
                    toggleControls()
                }
                assertTrue(detail.findAction(R.string.video_landscape).performClick())
                assertTrue(detail.findAction(R.string.video_portrait).performClick())
                assertEquals(listOf(R.string.video_landscape, R.string.video_portrait), orientations)
                assertEquals("内嵌视频标题", detail.findViewById<TextView>(R.id.video_eye_title).text.toString())

                val fullscreen = EyeFullscreenVideoPlayerView(activity)
                activity.setContentView(fullscreen)
                var exits = 0
                fullscreen.panel.onBackClick = { exits++ }
                fullscreen.panel.toggleControls()

                val bar = fullscreen.findViewById<ViewGroup>(R.id.video_fullscreen_controls)
                assertEquals(3, bar.childCount)
                val returnAction = fullscreen.findAction(R.string.video_return_to_detail)
                assertEquals(returnAction, bar.getChildAt(2))
                assertTrue(returnAction.performClick())
                assertTrue(fullscreen.findAction(R.string.video_back).performClick())
                assertEquals(2, exits)
            }
        }
    }

    @Test
    fun 全屏标题随视频更新且顶底栏同步显隐() {
        ActivityScenario.launch(VideoPlayerViewTestActivity::class.java).use { scenario ->
            lateinit var fullscreen: EyeFullscreenVideoPlayerView
            lateinit var topBar: View
            lateinit var bottomBar: View
            scenario.onActivity { activity ->
                fullscreen = EyeFullscreenVideoPlayerView(activity)
                activity.setContentView(fullscreen)
                topBar = fullscreen.findViewById(R.id.video_eye_top_bar)
                bottomBar = fullscreen.findViewById(R.id.video_fullscreen_controls)
                assertEquals(View.GONE, topBar.visibility)
                assertEquals(View.GONE, bottomBar.visibility)

                val media = VideoMedia("title-test", "file:///sample.mp4", title = "全屏视频标题")
                fullscreen.setMedia(media)
                fullscreen.panel.toggleControls()
                val title = fullscreen.findViewById<TextView>(R.id.video_eye_title)
                assertEquals(media.title, title.text.toString())
                assertEquals(View.VISIBLE, topBar.visibility)
                assertEquals(View.VISIBLE, bottomBar.visibility)

                fullscreen.setMedia(media.copy(title = "更新后的视频标题"))
                assertEquals("更新后的视频标题", title.text.toString())
                fullscreen.panel.toggleControls()
                assertEquals(View.GONE, topBar.visibility)
                assertEquals(View.GONE, bottomBar.visibility)
                fullscreen.panel.toggleControls()
            }
            SystemClock.sleep(4_200)
            scenario.onActivity {
                assertEquals(View.GONE, topBar.visibility)
                assertEquals(View.GONE, bottomBar.visibility)
            }
        }
    }

    @Test
    fun 顶栏自定义操作按顺序插入更多按钮之前() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync {
            val context = instrumentation.targetContext
            val first = View(context)
            val second = View(context)
            val panel = object : BaseEyeVideoControlPanel(context, Color.WHITE, R.id.video_embedded_controls) {
                init {
                    addTopAction(first)
                    addTopAction(second)
                }
            }
            panel.toggleControls()
            val bar = panel.findViewById<ViewGroup>(R.id.video_eye_top_bar)
            val back = panel.findAction(R.string.video_back)
            val title = panel.findViewById<TextView>(R.id.video_eye_title)
            val more = panel.findAction(R.string.video_more)
            assertEquals(listOf(back, title, first, second, more), List(bar.childCount, bar::getChildAt))
            var clickAnchor: View? = null
            panel.onMoreClick = { clickAnchor = it }
            assertTrue(more.performClick())
            assertEquals(more, clickAnchor)
            panel.hideControls()
        }
    }

    @Test
    fun 左右竖滑应直接交给控制面板() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync {
            val player = EyeDetailVideoPlayerView(instrumentation.targetContext)
            val brightness = mutableListOf<Pair<Float, VideoGesturePhase>>()
            val volume = mutableListOf<Pair<Float, VideoGesturePhase>>()
            player.panel.onBrightnessGesture = { delta, phase ->
                brightness.add(delta to phase)
                0.75f
            }
            player.panel.onVolumeGesture = { delta, phase ->
                volume.add(delta to phase)
                0.25f
            }
            player.measure(
                View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(200, View.MeasureSpec.EXACTLY),
            )
            player.layout(0, 0, 400, 200)

            dispatchVerticalGesture(player, x = 80f, targetY = 50f, finishAction = MotionEvent.ACTION_UP)
            assertEquals(View.VISIBLE, player.findViewById<View>(R.id.video_adjustment).visibility)
            assertEquals(75, player.findViewById<ProgressBar>(R.id.video_adjustment_progress).progress)
            assertEquals(
                player.context.getString(R.string.video_adjustment_brightness),
                player.findViewById<TextView>(R.id.video_adjustment_label).text.toString(),
            )
            dispatchVerticalGesture(player, x = 320f, targetY = 150f, finishAction = MotionEvent.ACTION_CANCEL)

            assertEquals(listOf(0.25f to VideoGesturePhase.UPDATE, 0.25f to VideoGesturePhase.END), brightness)
            assertEquals(listOf(-0.25f to VideoGesturePhase.UPDATE, -0.25f to VideoGesturePhase.CANCEL), volume)
            assertEquals(View.GONE, player.findViewById<View>(R.id.video_adjustment).visibility)
        }
    }

    @Test
    fun 新的调节更新会取消之前的隐藏计时() {
        ActivityScenario.launch(VideoPlayerViewTestActivity::class.java).use { scenario ->
            lateinit var adjustment: VideoAdjustmentView
            scenario.onActivity { activity ->
                adjustment = VideoAdjustmentView(activity, Color.MAGENTA)
                activity.setContentView(adjustment)
                adjustment.showBrightness(0.75f)
                adjustment.showVolume(0.4f, autoHide = false)
            }
            SystemClock.sleep(750)
            scenario.onActivity {
                assertEquals(View.VISIBLE, adjustment.visibility)
                assertEquals(40, adjustment.findViewById<ProgressBar>(R.id.video_adjustment_progress).progress)
                adjustment.showVolume(0.4f)
            }
            SystemClock.sleep(750)
            scenario.onActivity {
                assertEquals(View.GONE, adjustment.visibility)
            }
        }
    }

    @Test
    fun 底栏超时隐藏且常驻进度只显示实际位置() {
        ActivityScenario.launch(VideoPlayerViewTestActivity::class.java).use { scenario ->
            lateinit var panel: EyeDetailVideoControlPanel
            scenario.onActivity { activity ->
                panel = EyeDetailVideoControlPanel(activity, Color.MAGENTA)
                activity.setContentView(panel)
                panel.render(
                    VideoPlaybackState(
                        progress = VideoPlaybackProgress(positionMs = 5_000L, durationMs = 10_000L),
                    ),
                    hasMedia = true,
                )
                assertEquals(View.GONE, panel.findViewById<View>(R.id.video_embedded_controls).visibility)
                assertNull(panel.findViewById<View>(R.id.video_play_action))
                val line = panel.findViewById<View>(R.id.video_eye_detail_progress_line)
                assertEquals(5_000, line.background.level)
                assertFalse(line.isClickable)
                assertFalse(line.isFocusable)
                panel.toggleControls()
                assertEquals(View.VISIBLE, panel.findViewById<View>(R.id.video_embedded_controls).visibility)
                panel.toggleControls()
                assertEquals(View.GONE, panel.findViewById<View>(R.id.video_embedded_controls).visibility)
                panel.onGesture(VideoGestureEvent.SeekPreview(8_000L, 10_000L))
                assertEquals(800, panel.findViewById<SeekBar>(R.id.video_progress).progress)
                assertEquals(5_000, line.background.level)
            }
            SystemClock.sleep(4_200)
            scenario.onActivity {
                assertEquals(View.VISIBLE, panel.findViewById<View>(R.id.video_embedded_controls).visibility)
                panel.onGesture(VideoGestureEvent.SeekPreviewEnd(8_000L))
            }
            SystemClock.sleep(4_200)
            scenario.onActivity {
                assertEquals(View.GONE, panel.findViewById<View>(R.id.video_embedded_controls).visibility)
                assertEquals(View.VISIBLE, panel.findViewById<View>(R.id.video_eye_detail_progress_line).visibility)
            }
        }
    }

    private fun dispatchVerticalGesture(view: View, x: Float, targetY: Float, finishAction: Int) {
        val downTime = SystemClock.uptimeMillis()
        val actions = listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE, finishAction)
        actions.forEachIndexed { index, action ->
            val y = if (index == 0) 100f else targetY
            val event = MotionEvent.obtain(downTime, downTime + index * 10L, action, x, y, 0)
            view.dispatchTouchEvent(event)
            event.recycle()
        }
    }

    private fun View.findAction(description: Int): View {
        val matches = arrayListOf<View>()
        findViewsWithText(matches, context.getString(description), View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION)
        return matches.single()
    }
}
