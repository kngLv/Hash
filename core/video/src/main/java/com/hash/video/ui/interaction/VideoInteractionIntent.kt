package com.hash.video.ui.interaction

/** 交互协调器输出的用户意图；实际执行始终由播放器宿主统一完成。 */
sealed interface VideoInteractionIntent {
    /** 播放器空白区域被单击，用于通知外部处理点击事件。 */
    data object PlayerClicked : VideoInteractionIntent

    /** 请求切换当前 View 绑定媒体的播放或暂停状态。 */
    data object TogglePlayback : VideoInteractionIntent

    /** 请求跳转当前 View 绑定媒体的播放位置。 */
    data class SeekTo(val positionMs: Long) : VideoInteractionIntent

    /** 请求临时提高当前视频的播放速度。 */
    data class SpeedBoostStart(val speed: Float) : VideoInteractionIntent

    /** 松手或取消手势时，请求恢复当前会话的常驻倍速。 */
    data object SpeedBoostEnd : VideoInteractionIntent

    /** 请求从系统悬浮窗返回应用详情页。 */
    data object RestoreFromOverlay : VideoInteractionIntent

    /** 请求关闭系统悬浮窗并结束播放会话。 */
    data object CloseOverlay : VideoInteractionIntent
}
