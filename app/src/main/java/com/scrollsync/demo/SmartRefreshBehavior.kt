package com.scrollsync.demo

import android.content.Context
import android.util.AttributeSet
import android.view.View
import androidx.coordinatorlayout.widget.CoordinatorLayout
import com.google.android.material.appbar.AppBarLayout

/**
 * SmartRefreshLayout的自定义Behavior
 * 确保嵌套滚动事件能够正确传递到外层AppBarLayout
 */
class SmartRefreshBehavior : AppBarLayout.ScrollingViewBehavior {
    
    private var childFragment: ChildFragment? = null
    
    constructor() : super()
    
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs)
    
    fun setChildFragment(fragment: ChildFragment) {
        this.childFragment = fragment
    }
    
    override fun onStartNestedScroll(
        coordinatorLayout: CoordinatorLayout,
        child: View,
        directTargetChild: View,
        target: View,
        axes: Int,
        type: Int
    ): Boolean {
        // 接受嵌套滚动
        return super.onStartNestedScroll(coordinatorLayout, child, directTargetChild, target, axes, type)
    }
    
    override fun onNestedPreScroll(
        coordinatorLayout: CoordinatorLayout,
        child: View,
        target: View,
        dx: Int,
        dy: Int,
        consumed: IntArray,
        type: Int
    ) {
        // 检查内层AppBarLayout是否完全折叠
        val isInnerCollapsed = childFragment?.isAppBarFullyCollapsed() ?: false
        
        if (!isInnerCollapsed && dy > 0) {
            // 内层未折叠且向上滑动，不让SmartRefreshBehavior消费，让AppBarLayout处理
            // 不调用super，直接返回
            return
        }
        
        // 其他情况正常处理
        super.onNestedPreScroll(coordinatorLayout, child, target, dx, dy, consumed, type)
    }
    
    override fun onNestedScroll(
        coordinatorLayout: CoordinatorLayout,
        child: View,
        target: View,
        dxConsumed: Int,
        dyConsumed: Int,
        dxUnconsumed: Int,
        dyUnconsumed: Int,
        type: Int,
        consumed: IntArray
    ) {
        super.onNestedScroll(coordinatorLayout, child, target, dxConsumed, dyConsumed, dxUnconsumed, dyUnconsumed, type, consumed)
    }
}

