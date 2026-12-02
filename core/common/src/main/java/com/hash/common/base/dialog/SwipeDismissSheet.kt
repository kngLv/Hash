package com.hash.common.base.dialog

import android.content.Context
import android.view.Gravity
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.FrameLayout
import androidx.coordinatorlayout.widget.CoordinatorLayout
import com.google.android.material.bottomsheet.BottomSheetBehavior
import kotlin.math.abs

/** 为底部弹窗提供可拖动的内容区域与可点击的遮罩区域。 */
internal class SwipeDismissSheet(
    context: Context,
    height: Int,
    private val onOutsideClick: () -> Unit,
    private val onHidden: () -> Unit,
) : CoordinatorLayout(context) {

    private val outside = View(context).apply {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        setOnClickListener { onOutsideClick() }
    }
    private val sheet = FrameLayout(context).apply {
        // 内容区的空白也属于弹窗，点击时应由它消费。
        isClickable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    var content: View? = null
        set(value) {
            if (field === value) return
            sheet.removeAllViews()
            field = value
            value?.let { sheet.addView(it, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)) }
        }

    var cancelable: Boolean = true
        set(value) {
            field = value
            behavior?.isHideable = value
            behavior?.isDraggable = value
        }

    private var behavior: BottomSheetBehavior<FrameLayout>? = null
    private var velocityTracker: VelocityTracker? = null
    private val callback = object : BottomSheetBehavior.BottomSheetCallback() {
        override fun onStateChanged(bottomSheet: View, newState: Int) {
            if (newState == BottomSheetBehavior.STATE_HIDDEN && cancelable) onHidden()
        }

        override fun onSlide(bottomSheet: View, slideOffset: Float) = Unit
    }

    init {
        addView(outside, LayoutParams(MATCH_PARENT, MATCH_PARENT))
        // Behavior 会自己加上展开偏移量，基准位置应从顶部开始。
        addView(sheet, LayoutParams(MATCH_PARENT, height).apply { gravity = Gravity.TOP })
    }

    fun setSheetHeight(height: Int) {
        val params = sheet.layoutParams
        params.height = height
        sheet.layoutParams = params
    }

    fun prepareToShow() {
        val params = sheet.layoutParams as LayoutParams
        val next = object : BottomSheetBehavior<FrameLayout>() {
            override fun onLayoutChild(parent: CoordinatorLayout, child: FrameLayout, layoutDirection: Int): Boolean {
                // 让收起位置与展开位置重合，短距离拖动会回弹，足够的下拉才会关闭。
                peekHeight = child.measuredHeight
                return super.onLayoutChild(parent, child, layoutDirection)
            }
        }.apply {
            isHideable = cancelable
            isDraggable = cancelable
            state = BottomSheetBehavior.STATE_EXPANDED
            addBottomSheetCallback(callback)
        }
        behavior = next
        params.behavior = next
        sheet.layoutParams = params
    }

    fun stop() {
        behavior?.removeBottomSheetCallback(callback)
        behavior = null
        clearVelocityTracker()
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        val current = behavior
        if (!cancelable || current == null) return super.dispatchTouchEvent(event)

        val action = event.actionMasked
        if (action == MotionEvent.ACTION_DOWN) {
            clearVelocityTracker()
            velocityTracker = VelocityTracker.obtain()
        }
        velocityTracker?.addMovement(event)
        val shouldClose = action == MotionEvent.ACTION_UP && shouldCloseOnRelease(current)
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) clearVelocityTracker()

        val handled = super.dispatchTouchEvent(event)
        // 先让滚动容器结束手势，再提交最终状态，避免嵌套滚动覆盖关闭动作。
        if (shouldClose && behavior === current && cancelable) {
            current.state = BottomSheetBehavior.STATE_HIDDEN
        }
        return handled
    }

    private fun shouldCloseOnRelease(current: BottomSheetBehavior<FrameLayout>): Boolean {
        if (current.state != BottomSheetBehavior.STATE_DRAGGING) return false
        val distance = sheet.top - current.expandedOffset
        val density = resources.displayMetrics.density
        if (distance >= minOf(sheet.height * 0.25f, 88f * density)) return true
        if (distance < 12f * density) return false

        val tracker = velocityTracker ?: return false
        tracker.computeCurrentVelocity(1000)
        return tracker.yVelocity >= 850f * density && tracker.yVelocity > abs(tracker.xVelocity)
    }

    private fun clearVelocityTracker() {
        velocityTracker?.recycle()
        velocityTracker = null
    }
}
