package com.hash.video.ui.gesture

import kotlin.math.abs

/**
 * 不依赖 Android View 的视频画面手势计算器。
 *
 * 只完成触点、方向和时间的判断；View 层负责将 MotionEvent 转成这里的输入，并执行最终命令。
 */
internal class VideoGestureDetector(
    private val touchSlopPx: Float,
    private val doubleTapSlopPx: Float = touchSlopPx * DEFAULT_DOUBLE_TAP_SLOP_MULTIPLIER,
    private val doubleTapTimeoutMs: Long = DOUBLE_TAP_TIMEOUT_MS,
) {
    private var downX = 0f
    private var downY = 0f
    private var viewWidth = 0
    private var viewHeight = 0
    private var initialPositionMs = 0L
    private var durationMs = 0L
    private var direction = VideoGestureDirection.NONE
    private var cancelled = false
    private var lastTapTimeMs: Long? = null
    private var lastTapX = 0f
    private var lastTapY = 0f
    private var latestY = 0f

    /** 记录本次触摸起点和播放信息，为后续手势计算初始化状态。 */
    fun onDown(
        x: Float,
        y: Float,
        viewWidth: Int,
        viewHeight: Int,
        currentPositionMs: Long,
        durationMs: Long,
    ) {
        downX = x
        downY = y
        latestY = y
        this.viewWidth = viewWidth
        this.viewHeight = viewHeight
        initialPositionMs = currentPositionMs
        this.durationMs = durationMs
        direction = VideoGestureDirection.NONE
        cancelled = false
    }

    /** 根据移动方向生成进度预览或竖滑调节事件。 */
    fun onMove(
        x: Float,
        y: Float,
        pointerCount: Int,
        config: VideoGestureConfig
    ): VideoGestureEvent? {
        if (pointerCount != 1) return cancel(config)
        if (cancelled) return null

        latestY = y
        lockDirectionIfNeeded(x, y, config)
        return when (direction) {
            VideoGestureDirection.HORIZONTAL -> if (config.seekEnabled && durationMs > 0L) {
                VideoGestureEvent.SeekPreview(targetPositionMs(x), durationMs)
            } else null

            VideoGestureDirection.BRIGHTNESS, VideoGestureDirection.VOLUME ->
                verticalAdjustment(y, VideoGesturePhase.UPDATE)

            VideoGestureDirection.VERTICAL, VideoGestureDirection.NONE -> null
        }
    }

    /** 结束当前手势：提交调节结果，或识别单击、双击。 */
    fun onUp(
        x: Float,
        y: Float,
        eventTimeMs: Long,
        config: VideoGestureConfig
    ): VideoGestureEvent? {
        if (cancelled) return null

        lockDirectionIfNeeded(x, y, config)
        when (direction) {
            VideoGestureDirection.HORIZONTAL -> return if (config.seekEnabled && durationMs > 0L) {
                VideoGestureEvent.SeekPreviewEnd(targetPositionMs(x))
            } else {
                null
            }

            VideoGestureDirection.BRIGHTNESS, VideoGestureDirection.VOLUME ->
                return verticalAdjustment(y, VideoGesturePhase.END).also {
                    direction = VideoGestureDirection.NONE
                }

            VideoGestureDirection.VERTICAL -> return null
            VideoGestureDirection.NONE -> Unit
        }

        val previousTapTimeMs = lastTapTimeMs
        val isWithinDoubleTapArea = previousTapTimeMs != null &&
                (x - lastTapX) * (x - lastTapX) + (y - lastTapY) * (y - lastTapY) <=
                doubleTapSlopPx * doubleTapSlopPx
        lastTapTimeMs = eventTimeMs
        lastTapX = x
        lastTapY = y
        if (
            config.doubleTapEnabled &&
            previousTapTimeMs != null &&
            eventTimeMs - previousTapTimeMs <= doubleTapTimeoutMs &&
            isWithinDoubleTapArea
        ) {
            lastTapTimeMs = null
            return VideoGestureEvent.DoubleClick
        }
        return VideoGestureEvent.Click.takeIf { config.singleTapEnabled }
    }

    /** 取消当前手势，并返回界面需要收尾的取消事件。 */
    fun cancel(config: VideoGestureConfig): VideoGestureEvent? {
        val cancelEvent = when (direction) {
            VideoGestureDirection.HORIZONTAL -> VideoGestureEvent.SeekPreviewCancel.takeIf { config.seekEnabled }
            VideoGestureDirection.BRIGHTNESS, VideoGestureDirection.VOLUME ->
                verticalAdjustment(latestY, VideoGesturePhase.CANCEL)

            VideoGestureDirection.VERTICAL, VideoGestureDirection.NONE -> null
        }
        cancelled = true
        direction = VideoGestureDirection.NONE
        lastTapTimeMs = null
        return cancelEvent
    }

    /** 当前已锁定的移动方向；尚未超过触摸阈值时为 [VideoGestureDirection.NONE]。 */
    fun currentDirection(): VideoGestureDirection = direction

    /** 首次超过触摸阈值时锁定横向或纵向手势方向。 */
    private fun lockDirectionIfNeeded(x: Float, y: Float, config: VideoGestureConfig) {
        if (direction != VideoGestureDirection.NONE) return
        val deltaX = x - downX
        val deltaY = y - downY
        if (maxOf(abs(deltaX), abs(deltaY)) < touchSlopPx) return
        direction = when {
            abs(deltaX) >= abs(deltaY) -> VideoGestureDirection.HORIZONTAL
            viewWidth <= 0 || viewHeight <= 0 -> VideoGestureDirection.VERTICAL
            downX < viewWidth / 2f && config.brightnessEnabled -> VideoGestureDirection.BRIGHTNESS
            downX >= viewWidth / 2f && config.volumeEnabled -> VideoGestureDirection.VOLUME
            else -> VideoGestureDirection.VERTICAL
        }
        lastTapTimeMs = null
    }

    private fun verticalAdjustment(y: Float, phase: VideoGesturePhase): VideoGestureEvent.VerticalAdjustment {
        val delta = ((downY - y) / viewHeight).coerceIn(-1f, 1f)
        return if (direction == VideoGestureDirection.BRIGHTNESS) {
            VideoGestureEvent.BrightnessAdjustment(delta, phase)
        } else {
            VideoGestureEvent.VolumeAdjustment(delta, phase)
        }
    }

    /** 将横向滑动距离换算为限定范围内的目标播放进度。 */
    private fun targetPositionMs(x: Float): Long {
        if (viewWidth <= 0 || durationMs <= 0L) return initialPositionMs
        val deltaMs = ((x - downX) / viewWidth * durationMs).toLong()
        return (initialPositionMs + deltaMs).coerceIn(0L, durationMs)
    }

    companion object {
        /** 第一次点击在此时间内等到第二击时，两个点击会被识别为一次双击。 */
        const val DOUBLE_TAP_TIMEOUT_MS = 200L
        private const val DEFAULT_DOUBLE_TAP_SLOP_MULTIPLIER = 4f
    }
}

/** 已超过触摸阈值时的手势方向，供 View 与可滚动父容器协商事件归属。 */
internal enum class VideoGestureDirection {
    NONE,
    HORIZONTAL,
    VERTICAL,
    BRIGHTNESS,
    VOLUME,
}
