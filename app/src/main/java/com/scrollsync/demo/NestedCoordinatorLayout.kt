package com.scrollsync.demo

import android.content.Context
import android.util.AttributeSet
import android.util.Log
import android.view.View
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.core.view.NestedScrollingChild3
import androidx.core.view.NestedScrollingChildHelper
import androidx.core.view.ViewCompat

/**
 * 自定义CoordinatorLayout
 * 上滑：内部AppBarLayout完全折叠后，将滚动传递给父View
 * 下滑：父View的AppBarLayout完全展开后，才处理内部AppBarLayout的展开
 */
class NestedCoordinatorLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : CoordinatorLayout(context, attrs, defStyleAttr), NestedScrollingChild3 {
    
    private val childHelper = NestedScrollingChildHelper(this)
    var outerAppBarLayout: com.google.android.material.appbar.AppBarLayout? = null
    
    init {
        isNestedScrollingEnabled = true
    }
    
    /**
     * 检查外层AppBarLayout是否完全展开
     */
    private fun isOuterAppBarFullyExpanded(): Boolean {
        val outerAppBar = outerAppBarLayout ?: return true
        return outerAppBar.top >= 0
    }
    
    override fun onNestedPreScroll(target: View, dx: Int, dy: Int, consumed: IntArray, type: Int) {
        val outerExpanded = isOuterAppBarFullyExpanded()
        
        if (dy < 0) {
            // 向下滑动（展开）
            if (!outerExpanded) {
                // 外层AppBar未完全展开，优先将所有滚动传递给父View
                val parentConsumed = IntArray(2)
                dispatchNestedPreScroll(dx, dy, parentConsumed, null, type)
                consumed[0] = parentConsumed[0]
                consumed[1] = parentConsumed[1]
                Log.d("NestedCoordinatorLayout", "向下滑动 - 外层未展开，全部交给父View处理，parentConsumed: ${parentConsumed[1]}")
                // 不让内层处理任何滚动
                return
            } else {
                // 外层AppBar已完全展开，让内层处理
                super.onNestedPreScroll(target, dx, dy, consumed, type)
                Log.d("NestedCoordinatorLayout", "向下滑动 - 外层已展开，内层处理，consumed: ${consumed[1]}")
            }
        } else {
            // 向上滑动（折叠）
            // 先让父View处理
            val parentConsumed = IntArray(2)
            dispatchNestedPreScroll(dx, dy, parentConsumed, null, type)
            
            // 然后内层处理剩余的滚动
            super.onNestedPreScroll(target, dx - parentConsumed[0], dy - parentConsumed[1], consumed, type)
            
            // 合并消费量
            consumed[0] += parentConsumed[0]
            consumed[1] += parentConsumed[1]
            Log.d("NestedCoordinatorLayout", "向上滑动 - 内层处理")
        }
    }
    
    override fun onNestedScroll(
        target: View,
        dxConsumed: Int,
        dyConsumed: Int,
        dxUnconsumed: Int,
        dyUnconsumed: Int,
        type: Int,
        consumed: IntArray
    ) {
        val outerExpanded = isOuterAppBarFullyExpanded()
        
        if (dyUnconsumed < 0 && !outerExpanded) {
            // 向下滑动有未消费的滚动，且外层未展开
            // 直接将所有未消费的滚动传递给父View，不让内层AppBar展开
            dispatchNestedScroll(dxConsumed, dyConsumed, dxUnconsumed, dyUnconsumed, null, type, consumed)
            Log.d("NestedCoordinatorLayout", "onNestedScroll - 向下未消费滚动传递给父View")
        } else {
            // 其他情况正常处理
            super.onNestedScroll(target, dxConsumed, dyConsumed, dxUnconsumed, dyUnconsumed, type, consumed)
            
            // 将未消费的滚动传递给父View
            dispatchNestedScroll(dxConsumed, dyConsumed, dxUnconsumed, dyUnconsumed, null, type, consumed)
        }
    }
    
    override fun onStartNestedScroll(child: View, target: View, axes: Int, type: Int): Boolean {
        // 同时启动向上的嵌套滚动
        startNestedScroll(axes, type)
        return super.onStartNestedScroll(child, target, axes, type)
    }
    
    override fun onStopNestedScroll(target: View, type: Int) {
        super.onStopNestedScroll(target, type)
        stopNestedScroll(type)
    }
    
    // NestedScrollingChild3 接口实现
    override fun setNestedScrollingEnabled(enabled: Boolean) {
        childHelper.isNestedScrollingEnabled = enabled
    }
    
    override fun isNestedScrollingEnabled(): Boolean {
        return childHelper.isNestedScrollingEnabled
    }
    
    override fun startNestedScroll(axes: Int, type: Int): Boolean {
        return childHelper.startNestedScroll(axes, type)
    }
    
    override fun stopNestedScroll(type: Int) {
        childHelper.stopNestedScroll(type)
    }
    
    override fun hasNestedScrollingParent(type: Int): Boolean {
        return childHelper.hasNestedScrollingParent(type)
    }
    
    override fun dispatchNestedScroll(
        dxConsumed: Int,
        dyConsumed: Int,
        dxUnconsumed: Int,
        dyUnconsumed: Int,
        offsetInWindow: IntArray?,
        type: Int,
        consumed: IntArray
    ) {
        childHelper.dispatchNestedScroll(
            dxConsumed, dyConsumed, dxUnconsumed, dyUnconsumed,
            offsetInWindow, type, consumed
        )
    }
    
    override fun dispatchNestedScroll(
        dxConsumed: Int,
        dyConsumed: Int,
        dxUnconsumed: Int,
        dyUnconsumed: Int,
        offsetInWindow: IntArray?,
        type: Int
    ): Boolean {
        return childHelper.dispatchNestedScroll(
            dxConsumed, dyConsumed, dxUnconsumed, dyUnconsumed,
            offsetInWindow, type
        )
    }
    
    override fun dispatchNestedPreScroll(
        dx: Int,
        dy: Int,
        consumed: IntArray?,
        offsetInWindow: IntArray?,
        type: Int
    ): Boolean {
        return childHelper.dispatchNestedPreScroll(dx, dy, consumed, offsetInWindow, type)
    }
    
    override fun startNestedScroll(axes: Int): Boolean {
        return startNestedScroll(axes, ViewCompat.TYPE_TOUCH)
    }
    
    override fun stopNestedScroll() {
        stopNestedScroll(ViewCompat.TYPE_TOUCH)
    }
    
    override fun hasNestedScrollingParent(): Boolean {
        return hasNestedScrollingParent(ViewCompat.TYPE_TOUCH)
    }
    
    override fun dispatchNestedScroll(
        dxConsumed: Int,
        dyConsumed: Int,
        dxUnconsumed: Int,
        dyUnconsumed: Int,
        offsetInWindow: IntArray?
    ): Boolean {
        return dispatchNestedScroll(
            dxConsumed, dyConsumed, dxUnconsumed, dyUnconsumed,
            offsetInWindow, ViewCompat.TYPE_TOUCH
        )
    }
    
    override fun dispatchNestedPreScroll(
        dx: Int,
        dy: Int,
        consumed: IntArray?,
        offsetInWindow: IntArray?
    ): Boolean {
        return dispatchNestedPreScroll(dx, dy, consumed, offsetInWindow, ViewCompat.TYPE_TOUCH)
    }
    
    override fun dispatchNestedFling(
        velocityX: Float,
        velocityY: Float,
        consumed: Boolean
    ): Boolean {
        return childHelper.dispatchNestedFling(velocityX, velocityY, consumed)
    }
    
    override fun dispatchNestedPreFling(velocityX: Float, velocityY: Float): Boolean {
        return childHelper.dispatchNestedPreFling(velocityX, velocityY)
    }
}

