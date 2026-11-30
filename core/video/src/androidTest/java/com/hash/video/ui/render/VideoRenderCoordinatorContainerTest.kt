package com.hash.video.ui.render

import android.widget.FrameLayout
import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hash.video.player.VideoPlayerEngine
import com.hash.video.api.VideoPlaybackControlToken
import com.hash.video.api.VideoMedia
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VideoRenderCoordinatorContainerTest {

    @Test
    fun 推荐页接管画面并释放后上一页仍能从原进度播放() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync {
            val context = instrumentation.targetContext
            val application = context.applicationContext as Application
            val firstToken = VideoPlaybackControlToken()
            val secondToken = VideoPlaybackControlToken()
            val firstContainer = FrameLayout(context)
            val secondContainer = FrameLayout(context)
            val first = VideoMedia("first", "asset:///first.mp4")
            val second = VideoMedia("second", "asset:///second.mp4")
            val positionMs = 4_000L

            VideoPlayerEngine.release(application)
            try {
                VideoPlayerEngine.play(application, firstToken, first, false, false, firstContainer)
                VideoPlayerEngine.get(application).seekTo(positionMs)
                VideoPlayerEngine.pause(firstToken)
                VideoPlayerEngine.play(application, secondToken, second, false, false, secondContainer)

                assertEquals(0, firstContainer.childCount)
                assertEquals(1, secondContainer.childCount)
                assertEquals(positionMs, VideoPlayerEngine.progressFor(first)?.positionMs)

                VideoPlayerEngine.release(application, secondToken, retainPlaybackHistory = true)
                assertEquals(0, secondContainer.childCount)

                VideoPlayerEngine.play(application, firstToken, first, false, false, firstContainer)
                assertEquals(1, firstContainer.childCount)
                assertEquals(positionMs, VideoPlayerEngine.get(application).currentPosition)
            } finally {
                VideoPlayerEngine.release(application)
            }
        }
    }

    @Test
    fun 旧页面凭证不能释放当前页面的画面() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync {
            val context = instrumentation.targetContext
            val application = context.applicationContext as Application
            val currentToken = VideoPlaybackControlToken()
            val oldToken = VideoPlaybackControlToken()
            val container = FrameLayout(context)

            VideoPlayerEngine.release(application)
            VideoPlayerEngine.attachRenderTo(application, currentToken, container)
            VideoPlayerEngine.release(application, oldToken)

            assertEquals(1, container.childCount)
            VideoPlayerEngine.release(application, currentToken)
            assertEquals(0, container.childCount)
        }
    }

    @Test
    fun 新容器接管画面后旧容器应自动移除画面() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync {
            val application = instrumentation.targetContext.applicationContext as Application
            val token = VideoPlaybackControlToken()
            VideoPlayerEngine.release(application)
            val firstContainer = FrameLayout(instrumentation.targetContext)
            val secondContainer = FrameLayout(instrumentation.targetContext)

            VideoPlayerEngine.attachRenderTo(application, token, firstContainer)
            VideoPlayerEngine.attachRenderTo(application, token, secondContainer)

            assertEquals(0, firstContainer.childCount)
            assertEquals(1, secondContainer.childCount)
            assertFalse(VideoPlayerEngine.detachRenderFrom(token, firstContainer))
            assertTrue(VideoPlayerEngine.detachRenderFrom(token, secondContainer))
            assertEquals(0, secondContainer.childCount)
            VideoPlayerEngine.release(application)
        }
    }
}
