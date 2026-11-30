package com.hash.app

import android.view.ContextThemeWrapper
import android.view.View
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hash.home.R
import com.hash.home.data.model.EyePayload
import com.hash.home.ui.eye.adapter.item.EyeEditorCollectionItem
import com.hash.home.ui.eye.model.EyeFeedItem
import com.hash.home.ui.eye.model.EyeFeedItemMapper
import com.hash.home.ui.eye.model.EyeVideoPublisher
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EyeEditorCollectionLayoutTest {

    @Test
    fun 精选条目复用时单条铺满多条露出下一张并可横滑() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        lateinit var holder: EyeEditorCollectionItem.Holder
        lateinit var list: RecyclerView
        val publisher = EyeVideoPublisher("开眼", null, null, null)
        val videos = listOf(1L, 2L).map { id ->
            val video = requireNotNull(EyeFeedItemMapper.mapVideo(EyePayload(id = id, title = "影片 $id")))
            EyeFeedItem.FollowVideo(publisher, video)
        }

        instrumentation.runOnMainSync {
            val context = instrumentation.targetContext
            val themedContext = ContextThemeWrapper(context, context.applicationInfo.theme)
            val parent = RecyclerView(themedContext).apply {
                layoutManager = LinearLayoutManager(context)
            }
            holder = EyeEditorCollectionItem {}.onCreate(parent.context, parent, 0)
            list = holder.itemView.findViewById(R.id.videoRecycler)
            list.layoutDirection = View.LAYOUT_DIRECTION_LTR
            list.itemAnimator = null
        }

        fun bind(count: Int) {
            val changed = CountDownLatch(1)
            val observer = object : RecyclerView.AdapterDataObserver() {
                override fun onItemRangeInserted(positionStart: Int, itemCount: Int) = changed.countDown()
                override fun onItemRangeRemoved(positionStart: Int, itemCount: Int) = changed.countDown()
                override fun onChanged() = changed.countDown()
            }
            instrumentation.runOnMainSync {
                list.adapter!!.registerAdapterDataObserver(observer)
                holder.bind(EyeFeedItem.EditorCollection("编辑精选", null, null, videos.take(count)))
            }
            try {
                assertTrue("精选数据未更新", changed.await(5, TimeUnit.SECONDS))
            } finally {
                instrumentation.runOnMainSync { list.adapter!!.unregisterAdapterDataObserver(observer) }
            }
        }

        val viewport = (360 * instrumentation.targetContext.resources.displayMetrics.density).toInt()
        fun layoutAndCheck(multiple: Boolean) = instrumentation.runOnMainSync {
            val root = holder.itemView
            root.measure(View.MeasureSpec.makeMeasureSpec(viewport, View.MeasureSpec.EXACTLY), View.MeasureSpec.UNSPECIFIED)
            root.layout(0, 0, viewport, root.measuredHeight)
            val first = requireNotNull(list.layoutManager!!.findViewByPosition(0))
            val cover = first.findViewById<View>(R.id.coverView)
            assertTrue(cover.width > 0)
            assertEquals(cover.width * 9 / 16f, cover.height.toFloat(), 1f)
            val rightEdge = list.width - list.paddingRight
            if (multiple) {
                val second = requireNotNull(list.layoutManager!!.findViewByPosition(1))
                assertTrue(second.left > first.right && second.left < rightEdge && second.right > rightEdge)
                list.scrollBy(viewport, 0)
                assertEquals(rightEdge, second.right)
            } else {
                assertEquals(list.paddingLeft, first.left)
                assertEquals(rightEdge, first.right)
            }
        }

        bind(1)
        layoutAndCheck(multiple = false)
        bind(2)
        layoutAndCheck(multiple = true)
        bind(1)
        layoutAndCheck(multiple = false)
    }
}
