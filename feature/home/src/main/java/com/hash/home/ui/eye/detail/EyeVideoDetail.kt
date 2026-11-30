package com.hash.home.ui.eye.detail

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
    val durationSeconds: Long,
    val category: String?,
    val author: String?,
    val authorAvatar: String?,
    val width: Int?,
    val height: Int?,
) {
    fun toMedia(): VideoMedia? = playUrl?.let { url ->
        VideoMedia(
            id = "eye:$id",
            url = url,
            title = title,
            coverUrl = coverUrl,
            coverWidth = width,
            coverHeight = height,
            subtitle = author.orEmpty(),
        )
    }

    fun toBundle() = bundleOf(
        "id" to id, "title" to title, "description" to description, "coverUrl" to coverUrl,
        "playUrl" to playUrl, "duration" to durationSeconds, "category" to category,
        "author" to author, "authorAvatar" to authorAvatar, "width" to width, "height" to height,
    )

    companion object {
        fun fromBundle(bundle: Bundle): EyeVideoDetail = with(bundle) {
            EyeVideoDetail(
                id = getLong("id"),
                title = getString("title").orEmpty(),
                description = getString("description").orEmpty(),
                coverUrl = getString("coverUrl"),
                playUrl = getString("playUrl"),
                durationSeconds = getLong("duration"),
                category = getString("category"),
                author = getString("author"),
                authorAvatar = getString("authorAvatar"),
                width = getInt("width").takeIf { it > 0 },
                height = getInt("height").takeIf { it > 0 },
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
        coverUrl = cover.detail ?: cover.feed,
        playUrl = playUrl?.takeIf(String::isNotBlank) ?: playInfo.firstNotNullOfOrNull { track ->
            track.url?.takeIf(String::isNotBlank)
                ?: track.sources.firstNotNullOfOrNull { it.url?.takeIf(String::isNotBlank) }
        },
        durationSeconds = durationSeconds,
        category = category,
        author = author?.name,
        authorAvatar = author?.avatarUrl,
        width = firstTrack?.width,
        height = firstTrack?.height,
    )
}
