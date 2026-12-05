package com.hash.mine.favorite

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.alibaba.android.arouter.launcher.ARouter
import com.hash.common.shared.favorite.FavoriteStore
import com.hash.router.RouterActivityPath

/** 收藏内容列表；在恢复可见时重新读取本地数据，以反映详情页的取消收藏操作。 */
class FavoriteListFragment : Fragment() {
    private val type get() = requireArguments().getInt(ARG_TYPE)
    private lateinit var container: LinearLayout

    override fun onCreateView(inflater: android.view.LayoutInflater, parent: ViewGroup?, state: Bundle?): View {
        container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        return ScrollView(requireContext()).apply { addView(container) }
    }

    override fun onResume() { super.onResume(); render() }

    private fun render() {
        container.removeAllViews()
        if (type == TYPE_NEWS) {
            val items = FavoriteStore.getNews()
            if (items.isEmpty()) empty() else items.forEach { item -> row(item.title.ifBlank { "未命名新闻" }, item.source) {
                ARouter.getInstance().build(RouterActivityPath.Home.NEWS_DETAIL)
                    .withString("newsId", item.newsId).withString("title", item.title)
                    .withString("source", item.source).withString("postTime", item.postTime).navigation()
            } }
        } else {
            val items = FavoriteStore.getEyeVideos()
            if (items.isEmpty()) empty() else items.forEach { item -> row(item.title.ifBlank { "未命名视频" }, item.authorName.orEmpty()) {
                ARouter.getInstance().build(RouterActivityPath.Home.EYE_VIDEO_DETAIL).withLong("eyeVideoId", item.videoId).navigation()
            } }
        }
    }

    private fun empty() { container.addView(TextView(requireContext()).apply { text = "暂无收藏"; gravity = Gravity.CENTER; setPadding(0, dp(48), 0, dp(48)) }) }
    private fun row(title: String, subtitle: String, click: () -> Unit) { container.addView(TextView(requireContext()).apply { text = listOf(title, subtitle).filter { it.isNotBlank() }.joinToString("\n"); textSize = 16f; setPadding(dp(8), dp(16), dp(8), dp(16)); setOnClickListener { click() } }) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    companion object { private const val ARG_TYPE = "type"; private const val TYPE_NEWS = 0; fun newInstance(type: Int) = FavoriteListFragment().apply { arguments = Bundle().apply { putInt(ARG_TYPE, type) } } }
}
