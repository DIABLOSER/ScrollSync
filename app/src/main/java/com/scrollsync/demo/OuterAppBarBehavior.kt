package com.scrollsync.demo

import android.animation.ValueAnimator
import android.content.Context
import android.util.Log
import android.view.View
import androidx.coordinatorlayout.widget.CoordinatorLayout
import com.google.android.material.appbar.AppBarLayout

/**
 * 外层AppBarLayout的自定义Behavior
 * 只有当内层AppBarLayout完全折叠后，外层AppBarLayout才开始折叠
 * 支持自动展开/收起：折叠超过一半自动收起，否则自动展开
 */
class OuterAppBarBehavior(
    context: Context,
    private val getChildFragment: () -> ChildFragment?
) : AppBarLayout.Behavior(context, null) {
    
    private var isAnimating = false
    
    override fun onStartNestedScroll(
        parent: CoordinatorLayout,
        child: AppBarLayout,
        directTargetChild: View,
        target: View,
        nestedScrollAxes: Int,
        type: Int
    ): Boolean {
        // 始终接受嵌套滚动
        return super.onStartNestedScroll(parent, child, directTargetChild, target, nestedScrollAxes, type)
    }
    
    override fun onNestedPreScroll(
        coordinatorLayout: CoordinatorLayout,
        child: AppBarLayout,
        target: View,
        dx: Int,
        dy: Int,
        consumed: IntArray,
        type: Int
    ) {
        // 如果正在执行自动展开/收起动画，阻止滚动
        if (isAnimating) {
            return
        }
        
        // 检查内层AppBarLayout是否完全折叠
        val isInnerCollapsed = getChildFragment()?.isAppBarFullyCollapsed() ?: false
        
        android.util.Log.d("OuterAppBarBehavior", "onNestedPreScroll - dy: $dy, isInnerCollapsed: $isInnerCollapsed, consumed: [${consumed[0]}, ${consumed[1]}]")
        
        if (dy > 0) {
            // 向上滑动（折叠）：只有当内层AppBarLayout完全折叠时，外层才开始折叠
            if (isInnerCollapsed) {
                super.onNestedPreScroll(coordinatorLayout, child, target, dx, dy, consumed, type)
                Log.d("OuterAppBarBehavior", "外层AppBar消费了向上滚动，consumed after: [${consumed[0]}, ${consumed[1]}]")
            }
        } else {
            // 向下滑动（展开）：外层AppBar总是优先展开
            super.onNestedPreScroll(coordinatorLayout, child, target, dx, dy, consumed, type)
            Log.d("OuterAppBarBehavior", "外层AppBar消费了向下滚动，consumed after: [${consumed[0]}, ${consumed[1]}]")
        }
    }
    
    override fun onNestedScroll(
        coordinatorLayout: CoordinatorLayout,
        child: AppBarLayout,
        target: View,
        dxConsumed: Int,
        dyConsumed: Int,
        dxUnconsumed: Int,
        dyUnconsumed: Int,
        type: Int,
        consumed: IntArray
    ) {
        // 检查内层AppBarLayout是否完全折叠
        val isInnerCollapsed = getChildFragment()?.isAppBarFullyCollapsed() ?: false
        
        if (dyUnconsumed < 0) {
            // 向下滑动的未消费滚动，外层AppBar优先处理
            super.onNestedScroll(coordinatorLayout, child, target, dxConsumed, dyConsumed, dxUnconsumed, dyUnconsumed, type, consumed)
            Log.d("OuterAppBarBehavior", "onNestedScroll - 向下未消费滚动，外层处理")
        } else if (dyUnconsumed > 0) {
            // 向上滑动的未消费滚动，只有内层完全折叠时才处理
            if (isInnerCollapsed) {
                super.onNestedScroll(coordinatorLayout, child, target, dxConsumed, dyConsumed, dxUnconsumed, dyUnconsumed, type, consumed)
                Log.d("OuterAppBarBehavior", "onNestedScroll - 向上未消费滚动，内层已折叠，外层处理")
            }
        }
    }
    
    override fun onStopNestedScroll(
        coordinatorLayout: CoordinatorLayout,
        abl: AppBarLayout,
        target: View,
        type: Int
    ) {
        super.onStopNestedScroll(coordinatorLayout, abl, target, type)
        
        // 滑动停止时，检查搜索框的折叠状态，决定是否自动展开或收起
        snapAppBarIfNeeded(coordinatorLayout, abl)
    }
    
    /**
     * 根据AppBarLayout的折叠状态自动展开或收起
     * 折叠超过一半：自动收起
     * 折叠不到一半：自动展开
     */
    private fun snapAppBarIfNeeded(coordinatorLayout: CoordinatorLayout, appBarLayout: AppBarLayout) {
        if (isAnimating) return
        
        val totalScrollRange = appBarLayout.totalScrollRange
        if (totalScrollRange == 0) return
        
        val currentOffset = appBarLayout.top
        val absOffset = kotlin.math.abs(currentOffset)
        
        // 计算折叠百分比
        val collapsedPercentage = absOffset.toFloat() / totalScrollRange.toFloat()
        
        Log.d("OuterAppBarBehavior", "snapAppBarIfNeeded - offset: $currentOffset, total: $totalScrollRange, percentage: $collapsedPercentage")
        
        // 如果已经完全展开或完全折叠，不需要动画
        if (absOffset == 0 || absOffset == totalScrollRange) {
            return
        }
        
        // 根据折叠百分比决定目标位置
        val targetOffset = if (collapsedPercentage > 0.5f) {
            // 折叠超过一半，自动完全收起
            -totalScrollRange
        } else {
            // 折叠不到一半，自动完全展开
            0
        }
        
        animateAppBarTo(coordinatorLayout, appBarLayout, targetOffset)
    }
    
    /**
     * 使用动画将AppBarLayout移动到目标位置
     */
    private fun animateAppBarTo(
        coordinatorLayout: CoordinatorLayout,
        appBarLayout: AppBarLayout,
        targetOffset: Int
    ) {
        isAnimating = true
        
        val currentOffset = topAndBottomOffset
        val animator = ValueAnimator.ofInt(currentOffset, targetOffset)
        
        animator.addUpdateListener { animation ->
            val value = animation.animatedValue as Int
            // 直接设置topAndBottomOffset，然后触发layout更新
            topAndBottomOffset = value
            // 通知CoordinatorLayout依赖视图已改变
            coordinatorLayout.dispatchDependentViewsChanged(appBarLayout)
        }
        
        animator.addListener(object : android.animation.Animator.AnimatorListener {
            override fun onAnimationStart(animation: android.animation.Animator) {}
            override fun onAnimationEnd(animation: android.animation.Animator) {
                isAnimating = false
                Log.d("OuterAppBarBehavior", "动画完成 - 最终offset: $topAndBottomOffset")
            }
            override fun onAnimationCancel(animation: android.animation.Animator) {
                isAnimating = false
            }
            override fun onAnimationRepeat(animation: android.animation.Animator) {}
        })
        
        animator.duration = 200 // 动画时长200ms
        animator.start()
        
        Log.d("OuterAppBarBehavior", "开始动画 - 从 $currentOffset 到 $targetOffset")
    }
}

