package com.scrollsync.demo

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.fragment.app.Fragment
import com.google.android.material.appbar.AppBarLayout
import com.scrollsync.demo.databinding.FragmentPageBinding
import com.scwang.smart.refresh.layout.api.RefreshLayout

class PageFragment : Fragment() {
    private var _binding: FragmentPageBinding? = null
    private val binding get() = _binding!!
    
    private lateinit var childFragment: ChildFragment
    private var outerAppBarLayout: AppBarLayout? = null
    
    // 标记内层AppBarLayout是否完全折叠
    private var isInnerAppBarCollapsed = false

    companion object {
        private const val ARG_POSITION = "position"
        
        fun newInstance(position: Int): PageFragment {
            val fragment = PageFragment()
            val args = Bundle()
            args.putInt(ARG_POSITION, position)
            fragment.arguments = args
            return fragment
        }
    }
    
    /**
     * 获取内部的ChildFragment
     */
    fun getChildFragment(): ChildFragment? {
        return if (::childFragment.isInitialized) childFragment else null
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPageBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        // 添加子Fragment
        childFragment = ChildFragment()
        childFragmentManager.beginTransaction()
            .replace(R.id.frameLayout, childFragment, "ChildFragment")
            .commit()

        // 延迟初始化，等待Fragment加载完成
        binding.frameLayout.post {
            setupRefresh()
            setupNestedScrolling()
            setupSmartRefreshBehavior()
            // 初始化下拉刷新状态
            updateRefreshEnabled()
        }
    }

    fun setOuterAppBarLayout(appBarLayout: AppBarLayout) {
        this.outerAppBarLayout = appBarLayout
        if (::childFragment.isInitialized) {
            childFragment.setOuterAppBarLayout(appBarLayout)
        }
    }
    
    private fun setupSmartRefreshBehavior() {
        // 给SmartRefreshLayout设置自定义Behavior
        val refreshParams = binding.smartRefreshLayout.layoutParams as? CoordinatorLayout.LayoutParams
        if (refreshParams != null) {
            val refreshBehavior = SmartRefreshBehavior()
            refreshBehavior.setChildFragment(childFragment)
            refreshParams.behavior = refreshBehavior
            binding.smartRefreshLayout.layoutParams = refreshParams
        }
    }

    private fun setupNestedScrolling() {
        // 监听Fragment内部AppBarLayout的折叠状态
        childFragment.setOnAppBarOffsetChangedListener { totalScrollRange, verticalOffset ->
            val isCollapsed = kotlin.math.abs(verticalOffset) >= totalScrollRange
            isInnerAppBarCollapsed = isCollapsed
            Log.d("PageFragment", "内层AppBar折叠状态: $isCollapsed, offset: $verticalOffset, total: $totalScrollRange")
            
            // 更新下拉刷新的启用状态
            updateRefreshEnabled()
        }
    }
    
    /**
     * 更新下拉刷新的启用状态
     * 只有当外层和内层AppBar都完全展开时，才允许下拉刷新
     */
    fun updateRefreshEnabled() {
        if (!::childFragment.isInitialized || _binding == null) return
        val outerExpanded = outerAppBarLayout?.top?.let { it >= 0 } ?: true
        val innerExpanded = childFragment.isAppBarFullyExpanded()
        val canRefresh = outerExpanded && innerExpanded
        
        binding.smartRefreshLayout.setEnableRefresh(canRefresh)
        Log.d("PageFragment", "下拉刷新状态: $canRefresh (外层展开: $outerExpanded, 内层展开: $innerExpanded)")
    }

    private fun setupRefresh() {
        binding.smartRefreshLayout.setEnableNestedScroll(true)
        binding.smartRefreshLayout.setEnableLoadMore(false)
        // 初始状态为禁用，等待AppBar展开后才启用
        binding.smartRefreshLayout.setEnableRefresh(false)

        binding.smartRefreshLayout.setOnRefreshListener { layout: RefreshLayout ->
            // 模拟刷新：重置数据
            childFragment.items.clear()
            repeat(20) { index -> childFragment.items.add("刷新后项 #$index") }
            childFragment.resetLoadMoreState()
            childFragment.getAdapter().notifyDataSetChanged()
            layout.finishRefresh(300)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

