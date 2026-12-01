package com.hash.video.ui.player

import android.graphics.Color
import android.os.SystemClock
import android.view.View
import android.widget.SeekBar
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hash.video.R
import com.hash.video.api.VideoPlaybackProgress
import com.hash.video.api.VideoPlaybackState
import com.hash.video.ui.gesture.VideoGestureEvent
import com.hash.video.ui.panel.EyeDetailVideoControlPanel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EyeDetailVideoControlPanelTest {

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
}
