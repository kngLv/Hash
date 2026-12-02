package com.hash.video.player

import android.app.Application
import android.widget.FrameLayout
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hash.video.api.VideoMedia
import com.hash.video.api.VideoPlaybackControlToken
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VideoPlayerEngineTest {

    @Test
    fun `释放后下次使用应创建新的播放器`() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val application = instrumentation.targetContext.applicationContext as Application
        instrumentation.runOnMainSync {
            val previousPlayer = VideoPlayerEngine.get(application)
            VideoPlayerEngine.release(application)
            val newPlayer = VideoPlayerEngine.get(application)
            assertNotSame(previousPlayer, newPlayer)
            VideoPlayerEngine.release(application)
        }
    }

    @Test
    fun `后台线程调用播放引擎会明确失败`() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val application = instrumentation.targetContext.applicationContext as Application
        instrumentation.runOnMainSync { VideoPlayerEngine.get(application) }
        val error = AtomicReference<Throwable?>()

        thread {
            runCatching { VideoPlayerEngine.release(application) }.onFailure(error::set)
        }.join()

        assertNotNull(error.get())
        instrumentation.runOnMainSync { VideoPlayerEngine.release(application) }
    }

    @Test
    fun `队列按指定索引启动时同步当前媒体和队列位置`() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val application = instrumentation.targetContext.applicationContext as Application
        val token = VideoPlaybackControlToken()
        val first = VideoMedia("first", "https://example.com/first.mp4")
        val second = VideoMedia("second", "https://example.com/second.mp4")

        instrumentation.runOnMainSync {
            VideoPlayerEngine.release(application)
            VideoPlayerEngine.setPlaybackQueue(token, listOf(first, second))
            VideoPlayerEngine.playQueueAt(
                application = application,
                token = token,
                index = 1,
                showNotification = false,
                showNotificationArtwork = false,
            )

            val state = VideoPlayerEngine.playbackState.value
            assertEquals(second, state.media)
            assertEquals(1, state.playlistIndex)
            assertEquals(2, state.playlistSize)
            VideoPlayerEngine.release(application, token)
        }
    }

    @Test
    fun `已加载队列替换为单项队列时应清空旧列表`() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val application = instrumentation.targetContext.applicationContext as Application
        val token = VideoPlaybackControlToken()
        val first = VideoMedia("first", "https://example.com/first.mp4")
        val second = VideoMedia("second", "https://example.com/second.mp4")
        val only = VideoMedia("only", "https://example.com/only.mp4")

        instrumentation.runOnMainSync {
            VideoPlayerEngine.release(application)
            VideoPlayerEngine.setPlaybackQueue(token, listOf(first, second))
            VideoPlayerEngine.playQueueAt(application, token, 0, false, false)

            VideoPlayerEngine.setPlaybackQueue(token, listOf(only))
            assertEquals(null, VideoPlayerEngine.playbackState.value.media)

            VideoPlayerEngine.playQueueAt(application, token, 0, false, false)
            val state = VideoPlayerEngine.playbackState.value
            assertEquals(only, state.media)
            assertEquals(0, state.playlistIndex)
            assertEquals(1, state.playlistSize)
            VideoPlayerEngine.release(application, token)
        }
    }

    @Test
    fun `悬浮窗恢复时应先解除渲染容器再转交凭证`() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val application = instrumentation.targetContext.applicationContext as Application
        val sourceToken = VideoPlaybackControlToken()
        val targetToken = VideoPlaybackControlToken()

        instrumentation.runOnMainSync {
            VideoPlayerEngine.release(application)
            val overlayContainer = FrameLayout(application)
            VideoPlayerEngine.attachRenderTo(application, sourceToken, overlayContainer)
            val session = VideoPlayerEngine.enterSystemOverlay(sourceToken)
            assertNotNull(session)

            assertTrue(
                VideoPlayerEngine.restoreSystemOverlay(
                    session = requireNotNull(session),
                    targetToken = targetToken,
                    overlayContainer = overlayContainer,
                ),
            )
            assertFalse(VideoPlayerEngine.hasAttachedRender())
            VideoPlayerEngine.release(application, targetToken)
        }
    }

    @Test
    fun `常驻倍速在同凭证换集和迁移画面时保留并在新凭证接管时切换`() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val application = instrumentation.targetContext.applicationContext as Application
        val episodes = VideoPlaybackControlToken()
        val detail = VideoPlaybackControlToken()
        val first = VideoMedia("first", "https://example.com/first.mp4")
        val second = VideoMedia("second", "https://example.com/second.mp4")

        instrumentation.runOnMainSync {
            VideoPlayerEngine.release(application)
            try {
                VideoPlayerEngine.setPlaybackSpeed(episodes, 3f)
                VideoPlayerEngine.setPlaybackQueue(episodes, listOf(first, second))
                VideoPlayerEngine.playQueueAt(application, episodes, 0, false, false)
                val player = VideoPlayerEngine.get(application)
                assertEquals(3f, player.playbackParameters.speed, 0f)

                VideoPlayerEngine.playQueueAt(application, episodes, 1, false, false)
                VideoPlayerEngine.attachRenderTo(application, episodes, FrameLayout(application), second)
                assertEquals(3f, player.playbackParameters.speed, 0f)

                VideoPlayerEngine.play(application, detail, first, false, false)
                assertEquals(1f, player.playbackParameters.speed, 0f)
                VideoPlayerEngine.setPlaybackSpeed(episodes, 2f)
                assertEquals(1f, player.playbackParameters.speed, 0f)
                VideoPlayerEngine.play(application, episodes, second, false, false)
                assertEquals(2f, player.playbackParameters.speed, 0f)
                VideoPlayerEngine.resetPlaybackSpeed(episodes)
                assertEquals(1f, player.playbackParameters.speed, 0f)
            } finally {
                VideoPlayerEngine.release(application)
            }
        }
    }
}
