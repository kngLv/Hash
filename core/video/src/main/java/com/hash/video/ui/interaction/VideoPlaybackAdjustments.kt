package com.hash.video.ui.interaction

import android.app.Activity
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import com.hash.video.ui.gesture.VideoGesturePhase
import kotlin.math.roundToInt

/**
 * 为一组播放器手势维护调节起点，调整当前窗口亮度和系统媒体音量。
 * 实例由页面或播放器视图持有，生命周期随宿主 [activity]。
 */
class VideoPlaybackAdjustments(private val activity: Activity) {
    private val audioManager by lazy { activity.getSystemService(AudioManager::class.java) }
    private var initialBrightness: Float? = null
    private var volumeDrag: VolumeDrag? = null

    /** 根据相对手势起点的归一化位移调整窗口亮度，返回当前亮度比例，取消时返回 null。 */
    fun adjustBrightness(delta: Float, phase: VideoGesturePhase): Float? {
        if (phase == VideoGesturePhase.CANCEL) {
            initialBrightness = null
            return null
        }
        val window = activity.window
        val attributes = window.attributes
        val start = initialBrightness ?: readBrightness(attributes.screenBrightness).also {
            initialBrightness = it
        }
        val level = (start + delta).coerceIn(0.02f, 1f)
        if (attributes.screenBrightness != level) {
            attributes.screenBrightness = level
            window.attributes = attributes
        }
        if (phase == VideoGesturePhase.END) initialBrightness = null
        return level
    }

    /** 根据相对手势起点的归一化位移调整媒体音量，返回实际音量比例，取消或无法调节时返回 null。 */
    fun adjustVolume(delta: Float, phase: VideoGesturePhase): Float? {
        if (phase == VideoGesturePhase.CANCEL) {
            volumeDrag = null
            return null
        }
        val audio = audioManager ?: return null
        val drag = volumeDrag ?: run {
            if (audio.isVolumeFixed) return null
            val minimum = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                audio.getStreamMinVolume(AudioManager.STREAM_MUSIC)
            } else {
                0
            }
            val maximum = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            if (maximum <= minimum) return null
            VolumeDrag(audio.getStreamVolume(AudioManager.STREAM_MUSIC), minimum, maximum)
                .also { volumeDrag = it }
        }
        val range = drag.maximum - drag.minimum
        val requested = (drag.start + delta * range).roundToInt().coerceIn(drag.minimum, drag.maximum)
        if (requested != drag.lastRequested) {
            try {
                // 使用自定义反馈，避免系统音量面板和视频提示同时弹出。
                audio.setStreamVolume(AudioManager.STREAM_MUSIC, requested, 0)
            } catch (_: SecurityException) {
                // 系统拒绝时继续显示实际音量。
            }
            drag.lastRequested = requested
            drag.level = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        }
        if (phase == VideoGesturePhase.END) volumeDrag = null
        return ((drag.level - drag.minimum).toFloat() / range).coerceIn(0f, 1f)
    }

    private fun readBrightness(windowBrightness: Float): Float =
        if (windowBrightness >= 0f) windowBrightness else {
            Settings.System.getInt(activity.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128) / 255f
        }

    private class VolumeDrag(val start: Int, val minimum: Int, val maximum: Int) {
        var lastRequested = start
        var level = start
    }
}
