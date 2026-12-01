package com.hash.router

/**
 * @name RouterActivityPath
 * @package com.hash.router
 * @author 345 QQ:1831712732
 * @time 2024/12/15 20:04
 * @description
 */
class RouterActivityPath {
    object Home {
        private const val ROOT = "/home"

        /** 新闻详情 */
        const val NEWS_DETAIL = "${ROOT}/news_detail"

        /** 视频新闻的播放场景选择页。 */
        const val NEWS_VIDEO_TYPE = "${ROOT}/news_video_type"

        /** 开眼视频详情。 */
        const val EYE_VIDEO_DETAIL = "${ROOT}/eye_video_detail"
    }

    object Main {
        private const val ROOT = "/main"

        /** 主页 */
        const val MAIN = "${ROOT}/main"

    }


    object Release {
        private const val ROOT = "/release"
        /** 发布 */
        const val RELEASE = "${ROOT}/release"
    }

    object Login {
        private const val ROOT = "/login"
        /** 登录 */
        const val LOGIN = "${ROOT}/account_login"
    }

    object Mine {
        const val SETTINGS = "/mine/settings"
        const val CRASH_LOGS = "/mine/crash_logs"
    }

    object Floorplan {
        private const val ROOT = "/floorplan"

        /** 户型编辑器 */
        const val EDITOR = "${ROOT}/editor"
    }
}
