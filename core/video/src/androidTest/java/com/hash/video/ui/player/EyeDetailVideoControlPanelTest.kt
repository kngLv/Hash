package com.hash.video.ui.player

import android.graphics.Color
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.widget.ProgressBar
import android.widget.SeekBar
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hash.video.R
import com.hash.video.api.VideoPlaybackProgress
import com.hash.video.api.VideoPlaybackState
import com.hash.video.ui.gesture.VideoGestureEvent
import com.hash.video.ui.gesture.VideoGesturePhase
import com.hash.video.ui.panel.EyeDetailVideoControlPanel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EyeDetailVideoControlPanelTest {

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
}
