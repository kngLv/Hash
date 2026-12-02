package com.hash.video.ui.gesture

import com.hash.video.api.VideoPlaybackProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoTouchHandlerTest {

    @Test
    fun `双击应取消待执行单击并只回调播放切换`() {
        val scheduledActions = mutableListOf<Runnable>()
        val events = mutableListOf<VideoGestureEvent>()
        val handler = VideoTouchHandler(
            touchSlopPx = 8f,
            postDelayed = { action, _ -> scheduledActions += action },
            removeCallbacks = { scheduledActions.remove(it) },
            onGesture = { events += it },
        )
        val config = VideoGestureConfig(singleTapEnabled = true, doubleTapEnabled = true)
        val progress = VideoPlaybackProgress(positionMs = 0L, durationMs = 1_000L)

        handler.handleTouchEvent(touchEvent(VideoTouchHandler.Action.DOWN, eventTimeMs = 0L), config, progress)
        handler.handleTouchEvent(touchEvent(VideoTouchHandler.Action.UP, eventTimeMs = 20L), config, progress)

        assertEquals(1, scheduledActions.size)
        assertTrue(events.isEmpty())

        handler.handleTouchEvent(touchEvent(VideoTouchHandler.Action.DOWN, eventTimeMs = 100L), config, progress)
        handler.handleTouchEvent(touchEvent(VideoTouchHandler.Action.UP, eventTimeMs = 120L), config, progress)

        assertTrue(scheduledActions.isEmpty())
        assertEquals(listOf(VideoGestureEvent.DoubleClick), events)
    }

    @Test
    fun `未开启双击时单击应立即回调`() {
        val events = mutableListOf<VideoGestureEvent>()
        val handler = VideoTouchHandler(
            touchSlopPx = 8f,
            postDelayed = { _, _ -> error("不应延迟单击") },
            removeCallbacks = {},
            onGesture = { events += it },
        )
        val config = VideoGestureConfig(singleTapEnabled = true)

        handler.handleTouchEvent(touchEvent(VideoTouchHandler.Action.DOWN, eventTimeMs = 0L), config, VideoPlaybackProgress())
        handler.handleTouchEvent(touchEvent(VideoTouchHandler.Action.UP, eventTimeMs = 20L), config, VideoPlaybackProgress())

        assertEquals(listOf(VideoGestureEvent.Click), events)
    }

    @Test
    fun `启用双击时单击应在两百毫秒后确认`() {
        var delayMs = -1L
        val handler = VideoTouchHandler(
            touchSlopPx = 8f,
            postDelayed = { _, delay -> delayMs = delay },
            removeCallbacks = {},
            onGesture = {},
        )
        val config = VideoGestureConfig(singleTapEnabled = true, doubleTapEnabled = true)

        handler.handleTouchEvent(touchEvent(VideoTouchHandler.Action.DOWN, eventTimeMs = 0L), config, VideoPlaybackProgress())
        handler.handleTouchEvent(touchEvent(VideoTouchHandler.Action.UP, eventTimeMs = 20L), config, VideoPlaybackProgress())

        assertEquals(200L, delayMs)
    }

    @Test
    fun `横向拖动收到取消事件时应通知界面结束预览`() {
        val events = mutableListOf<VideoGestureEvent>()
        val handler = VideoTouchHandler(
            touchSlopPx = 8f,
            postDelayed = { _, _ -> Unit },
            removeCallbacks = {},
            onGesture = { events += it },
        )
        val config = VideoGestureConfig(seekEnabled = true)
        val progress = VideoPlaybackProgress(positionMs = 0L, durationMs = 1_000L)

        handler.handleTouchEvent(touchEvent(VideoTouchHandler.Action.DOWN, eventTimeMs = 0L), config, progress)
        handler.handleTouchEvent(
            touchEvent(VideoTouchHandler.Action.MOVE, eventTimeMs = 20L, x = 200f),
            config,
            progress,
        )
        handler.handleTouchEvent(touchEvent(VideoTouchHandler.Action.CANCEL, eventTimeMs = 30L), config, progress)

        assertEquals(VideoGestureEvent.SeekPreviewCancel, events.last())
    }

    @Test
    fun `横向拖动应输出横向仲裁方向`() {
        val handler = newHandler()
        val config = VideoGestureConfig(seekEnabled = true)

        handler.handleTouchEvent(touchEvent(VideoTouchHandler.Action.DOWN, eventTimeMs = 0L), config, progress())
        val direction = handler.handleTouchEvent(
            touchEvent(VideoTouchHandler.Action.MOVE, eventTimeMs = 20L, x = 180f),
            config,
            progress(),
        )

        assertEquals(VideoGestureDirection.HORIZONTAL, direction)
    }

    @Test
    fun `纵向拖动应输出纵向仲裁方向`() {
        val handler = newHandler()
        val config = VideoGestureConfig(seekEnabled = true)

        handler.handleTouchEvent(touchEvent(VideoTouchHandler.Action.DOWN, eventTimeMs = 0L), config, progress())
        val direction = handler.handleTouchEvent(
            touchEvent(VideoTouchHandler.Action.MOVE, eventTimeMs = 20L, y = 180f),
            config,
            progress(),
        )

        assertEquals(VideoGestureDirection.VERTICAL, direction)
    }

    @Test
    fun `长按后移手不触发滑动且松手或取消只结束一次倍速`() {
        for (endAction in listOf(VideoTouchHandler.Action.UP, VideoTouchHandler.Action.CANCEL, VideoTouchHandler.Action.POINTER_DOWN)) {
            val scheduledActions = mutableListOf<Runnable>()
            val events = mutableListOf<VideoGestureEvent>()
            val handler = VideoTouchHandler(
                touchSlopPx = 8f,
                postDelayed = { action, delay ->
                    assertEquals(500L, delay)
                    scheduledActions += action
                },
                removeCallbacks = { scheduledActions.remove(it) },
                onGesture = { events += it },
            )
            val config = VideoGestureConfig(singleTapEnabled = true, seekEnabled = true, longPressSpeed = 1.5f)
            handler.handleTouchEvent(touchEvent(VideoTouchHandler.Action.DOWN, 0L), config, progress())
            scheduledActions.removeAt(0).run()
            // 同一宿主更新媒体绑定时，长按继续等到松手或取消。
            handler.cancel(config, keepLongPressGesture = true)
            assertEquals(listOf(VideoGestureEvent.SpeedBoostStart(1.5f)), events)
            handler.handleTouchEvent(touchEvent(VideoTouchHandler.Action.MOVE, 520L, x = 180f), config, progress())
            handler.handleTouchEvent(touchEvent(endAction, 550L, x = 180f), config, progress())
            handler.cancel(config)

            assertEquals(listOf(VideoGestureEvent.SpeedBoostStart(1.5f), VideoGestureEvent.SpeedBoostEnd), events)
            assertTrue(scheduledActions.isEmpty())
        }
    }

    @Test
    fun `抢先横滑取消待执行的长按`() {
        val scheduledActions = mutableListOf<Runnable>()
        val events = mutableListOf<VideoGestureEvent>()
        val handler = VideoTouchHandler(
            touchSlopPx = 8f,
            postDelayed = { action, _ -> scheduledActions += action },
            removeCallbacks = { scheduledActions.remove(it) },
            onGesture = { events += it },
        )
        val config = VideoGestureConfig(seekEnabled = true, longPressSpeed = 2f)
        handler.handleTouchEvent(touchEvent(VideoTouchHandler.Action.DOWN, 0L), config, progress())
        handler.handleTouchEvent(touchEvent(VideoTouchHandler.Action.MOVE, 80L, x = 180f), config, progress())

        assertTrue(scheduledActions.isEmpty())
        assertTrue(events.single() is VideoGestureEvent.SeekPreview)
    }

    private fun newHandler() = VideoTouchHandler(
        touchSlopPx = 8f,
        postDelayed = { _, _ -> Unit },
        removeCallbacks = {},
        onGesture = {},
    )

    private fun progress() = VideoPlaybackProgress(positionMs = 0L, durationMs = 1_000L)

    private fun touchEvent(
        action: VideoTouchHandler.Action,
        eventTimeMs: Long,
        x: Float = 100f,
        y: Float = 100f,
    ) = VideoTouchHandler.TouchEvent(
        action = action,
        x = x,
        y = y,
        pointerCount = 1,
        eventTimeMs = eventTimeMs,
        viewWidth = 300,
        viewHeight = 200,
    )
}
