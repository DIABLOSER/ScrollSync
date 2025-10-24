package com.scrollsync.demo

import android.os.Bundle
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.coordinatorlayout.widget.CoordinatorLayout
import com.google.android.material.appbar.AppBarLayout
import com.scrollsync.demo.databinding.ActivityParentBinding
import com.scwang.smart.refresh.layout.api.RefreshLayout

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityParentBinding
    private lateinit var childFragment: ChildFragment
    
    // 标记内层AppBarLayout是否完全折叠
    private var isInnerAppBarCollapsed = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityParentBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)
        
        // 添加子Fragment
        childFragment = ChildFragment()
        supportFragmentManager.beginTransaction()
            .add(R.id.frameLayout, childFragment, "ChildFragment")
            .commit()

        // 延迟初始化，等待Fragment加载完成
        binding.frameLayout.post {
            setupRefresh()
            setupNestedScrolling()
            // 初始化下拉刷新状态
            updateRefreshEnabled()
        }
    }
    
    private fun setupNestedScrolling() {
        // 给外层AppBarLayout设置自定义Behavior
        val appBarParams = binding.appBarLayout.layoutParams as CoordinatorLayout.LayoutParams
        appBarParams.behavior = OuterAppBarBehavior(this, childFragment)
        binding.appBarLayout.layoutParams = appBarParams
        
        // 给SmartRefreshLayout设置自定义Behavior
        val refreshParams = binding.smartRefreshLayout.layoutParams as CoordinatorLayout.LayoutParams
        val refreshBehavior = SmartRefreshBehavior()
        refreshBehavior.setChildFragment(childFragment)
        refreshParams.behavior = refreshBehavior
        binding.smartRefreshLayout.layoutParams = refreshParams
        
        // 将外层AppBarLayout的引用传递给Fragment的CoordinatorLayout
        childFragment.setOuterAppBarLayout(binding.appBarLayout)
        
        // 监听外层AppBarLayout的状态
        binding.appBarLayout.addOnOffsetChangedListener(AppBarLayout.OnOffsetChangedListener { _, verticalOffset ->
            updateRefreshEnabled()
        })
        
        // 监听Fragment内部AppBarLayout的折叠状态
        childFragment.setOnAppBarOffsetChangedListener { totalScrollRange, verticalOffset ->
            val isCollapsed = kotlin.math.abs(verticalOffset) >= totalScrollRange
            isInnerAppBarCollapsed = isCollapsed
            Log.d("MainActivity", "内层AppBar折叠状态: $isCollapsed, offset: $verticalOffset, total: $totalScrollRange")
            
            // 更新下拉刷新的启用状态
            updateRefreshEnabled()
        }
    }
    
    /**
     * 更新下拉刷新的启用状态
     * 只有当外层和内层AppBar都完全展开时，才允许下拉刷新
     */
    private fun updateRefreshEnabled() {
        val outerExpanded = binding.appBarLayout.top >= 0
        val innerExpanded = childFragment.isAppBarFullyExpanded()
        val canRefresh = outerExpanded && innerExpanded
        
        binding.smartRefreshLayout.setEnableRefresh(canRefresh)
        Log.d("MainActivity", "下拉刷新状态: $canRefresh (外层展开: $outerExpanded, 内层展开: $innerExpanded)")
    }

    private fun setupRefresh() {
        binding.smartRefreshLayout.setEnableNestedScroll(true)// 启用嵌套滚动如果鱼泡是自己封装的下拉刷新组件可能需要解决冲突
        binding.smartRefreshLayout.setEnableLoadMore(false)  // 禁用SmartRefreshLayout的上拉加载
        // 初始状态为禁用，等待AppBar展开后才启用
        binding.smartRefreshLayout.setEnableRefresh(false)

        binding.smartRefreshLayout.setOnRefreshListener { layout: RefreshLayout ->
            // 模拟刷新：重置数据
            childFragment.items.clear()
            repeat(20) { index -> childFragment.items.add("刷新后项 #$index") }
            childFragment.resetLoadMoreState()  // 重置加载更多状态
            childFragment.getAdapter().notifyDataSetChanged()
            layout.finishRefresh(300)
        }
    }
}