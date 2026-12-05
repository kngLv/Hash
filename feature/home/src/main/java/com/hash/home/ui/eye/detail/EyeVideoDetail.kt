package com.hash.home.ui.eye.detail

import android.net.Uri
import android.os.Bundle
import androidx.core.os.bundleOf
import com.hash.home.ui.eye.model.EyeVideo
import com.hash.video.api.VideoMedia

/** 详情首屏的轻量数据，可随页面跳转传递。 */
internal data class EyeVideoDetail(
    val id: Long,
    val title: String,
    val description: String,
    val coverUrl: String?,
    val playUrl: String?,
    val author: String?,
    val authorAvatar: String?,
    val width: Int?,
    val height: Int?,
    val shareUrl: String?,
) {
    val shareText: String
        get() = listOfNotNull(title.trim().takeIf(String::isNotEmpty), shareUrl).joinToString("\n")

    fun toMedia(): VideoMedia? = playUrl?.let { url ->
        VideoMedia(
            id = "eye:$id",
            url = url,
            title = title,
            coverUrl = coverUrl,
            coverWidth = width,
            coverHeight = height,
            subtitle = author.orEmpty(),
            contentKey = "eye:$id",
        )
    }

    fun toBundle() = bundleOf(
        "id" to id, "title" to title, "description" to description, "coverUrl" to coverUrl,
        "playUrl" to playUrl,
        "author" to author, "authorAvatar" to authorAvatar, "width" to width, "height" to height,
        "shareUrl" to shareUrl,
    )

    companion object {
        fun fromBundle(bundle: Bundle): EyeVideoDetail = with(bundle) {
            EyeVideoDetail(
                id = getLong("id"),
                title = getString("title").orEmpty(),
                description = getString("description").orEmpty(),
                coverUrl = getString("coverUrl"),
                playUrl = getString("playUrl"),
                author = getString("author"),
                authorAvatar = getString("authorAvatar"),
                width = getInt("width").takeIf { it > 0 },
                height = getInt("height").takeIf { it > 0 },
                shareUrl = getString("shareUrl").toPublicShareUrl(),
            )
        }
    }
}

internal fun EyeVideo.toDetail(): EyeVideoDetail {
    val firstTrack = playInfo.firstOrNull { it.width > 0 && it.height > 0 }
    return EyeVideoDetail(
        id = id,
        title = title,
        description = editorDescription?.takeIf(String::isNotBlank) ?: description,
        coverUrl = cover.detail?.takeIf(String::isNotBlank) ?: cover.feed?.takeIf(String::isNotBlank),
        playUrl = playUrl?.takeIf(String::isNotBlank) ?: playInfo.firstNotNullOfOrNull { track ->
            track.url?.takeIf(String::isNotBlank)
                ?: track.sources.firstNotNullOfOrNull { it.url?.takeIf(String::isNotBlank) }
        },
        author = author?.name,
        authorAvatar = author?.avatarUrl,
        width = firstTrack?.width,
        height = firstTrack?.height,
        shareUrl = webUrl?.raw.toPublicShareUrl() ?: webUrl?.forWeibo.toPublicShareUrl(),
    )
}

private fun String?.toPublicShareUrl(): String? {
    val url = this?.trim()?.takeIf(String::isNotEmpty) ?: return null
    val uri = Uri.parse(url)
    return url.takeIf {
        (uri.scheme.equals("https", ignoreCase = true) || uri.scheme.equals("http", ignoreCase = true)) &&
            !uri.host.isNullOrBlank()
    }
}
