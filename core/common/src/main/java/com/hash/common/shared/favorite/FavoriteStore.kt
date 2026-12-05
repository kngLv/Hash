package com.hash.common.shared.favorite

import com.hash.common.ext.mmkvGetTypeObject
import com.hash.common.ext.mmkvPutObject
import com.hash.common.ext.mmkvRemove
import com.hash.common.shared.storage.MMKVConst

/** 跨模块复用的本地收藏存储。新闻和开眼视频分别使用独立的 MMKV Key。 */
object FavoriteStore {

    fun saveNews(snapshot: FavoriteNewsSnapshot): Boolean {
        val normalized = snapshot.normalized()?.withSavedTime() ?: return false
        return writeNews(readNews().filterNot { it.newsId == normalized.newsId } + normalized)
    }

    fun getNews(): List<FavoriteNewsSnapshot> = readNews()

    fun removeNews(newsId: String): Boolean {
        val normalizedId = newsId.trim()
        if (normalizedId.isEmpty()) return false
        val snapshots = readNews()
        val updated = snapshots.filterNot { it.newsId == normalizedId }
        return when {
            updated.size == snapshots.size -> false
            updated.isEmpty() -> mmkvRemove(MMKVConst.KEY_FAVORITE_NEWS_SNAPSHOTS)
            else -> writeNews(updated)
        }
    }

    fun saveEyeVideo(snapshot: FavoriteEyeVideoSnapshot): Boolean {
        val normalized = snapshot.normalized()?.withSavedTime() ?: return false
        return writeEyeVideos(readEyeVideos().filterNot { it.videoId == normalized.videoId } + normalized)
    }

    fun getEyeVideos(): List<FavoriteEyeVideoSnapshot> = readEyeVideos()

    fun removeEyeVideo(videoId: Long): Boolean {
        if (videoId <= 0L) return false
        val snapshots = readEyeVideos()
        val updated = snapshots.filterNot { it.videoId == videoId }
        return when {
            updated.size == snapshots.size -> false
            updated.isEmpty() -> mmkvRemove(MMKVConst.KEY_FAVORITE_EYE_VIDEO_SNAPSHOTS)
            else -> writeEyeVideos(updated)
        }
    }

    private fun readNews(): List<FavoriteNewsSnapshot> =
        MMKVConst.KEY_FAVORITE_NEWS_SNAPSHOTS
            .mmkvGetTypeObject<List<FavoriteNewsSnapshot>>()
            .orEmpty()
            .mapNotNull { it.normalized() }
            .deduplicateNewsByNewest()

    private fun writeNews(snapshots: List<FavoriteNewsSnapshot>): Boolean =
        MMKVConst.KEY_FAVORITE_NEWS_SNAPSHOTS.mmkvPutObject(
            snapshots.mapNotNull { it.normalized() }.deduplicateNewsByNewest(),
        )

    private fun readEyeVideos(): List<FavoriteEyeVideoSnapshot> =
        MMKVConst.KEY_FAVORITE_EYE_VIDEO_SNAPSHOTS
            .mmkvGetTypeObject<List<FavoriteEyeVideoSnapshot>>()
            .orEmpty()
            .mapNotNull { it.normalized() }
            .deduplicateEyeVideosByNewest()

    private fun writeEyeVideos(snapshots: List<FavoriteEyeVideoSnapshot>): Boolean =
        MMKVConst.KEY_FAVORITE_EYE_VIDEO_SNAPSHOTS.mmkvPutObject(
            snapshots.mapNotNull { it.normalized() }.deduplicateEyeVideosByNewest(),
        )

    private fun FavoriteNewsSnapshot.normalized(): FavoriteNewsSnapshot? {
        val id = newsId.trim()
        return takeIf { id.isNotEmpty() }?.copy(
            newsId = id,
            title = title.orEmpty(),
            digest = digest.orEmpty(),
            source = source.orEmpty(),
            postTime = postTime.orEmpty(),
        )
    }

    private fun FavoriteEyeVideoSnapshot.normalized(): FavoriteEyeVideoSnapshot? =
        takeIf { videoId > 0L }?.copy(
            title = title.orEmpty(),
            description = description.orEmpty(),
        )

    private fun FavoriteNewsSnapshot.withSavedTime(): FavoriteNewsSnapshot =
        if (savedAtMillis > 0L) this else copy(savedAtMillis = System.currentTimeMillis())

    private fun FavoriteEyeVideoSnapshot.withSavedTime(): FavoriteEyeVideoSnapshot =
        if (savedAtMillis > 0L) this else copy(savedAtMillis = System.currentTimeMillis())

    private fun List<FavoriteNewsSnapshot>.deduplicateNewsByNewest(): List<FavoriteNewsSnapshot> =
        sortedByDescending(FavoriteNewsSnapshot::savedAtMillis).distinctBy(FavoriteNewsSnapshot::newsId)

    private fun List<FavoriteEyeVideoSnapshot>.deduplicateEyeVideosByNewest(): List<FavoriteEyeVideoSnapshot> =
        sortedByDescending(FavoriteEyeVideoSnapshot::savedAtMillis).distinctBy(FavoriteEyeVideoSnapshot::videoId)
}
