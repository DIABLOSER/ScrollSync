package com.scrollsync.demo

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.AppBarLayout
import com.scrollsync.demo.databinding.FragmentChildBinding

/**
 *作者：daboluo on 2025/10/23 01:06
 *Email:daboluo719@gmail.com
 */
class ChildFragment:Fragment() {
    private lateinit var binding: FragmentChildBinding
    private lateinit var adapter: ItemsAdapter
    val items = mutableListOf<String>()
    
    private var scrollListener: ((Int, Int, Float) -> Unit)? = null
    private var appBarOffsetListener: ((Int, Int) -> Unit)? = null
    private var totalScrollY = 0f
    
    private var isLoading = false
    private var hasMore = true
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentChildBinding.inflate(inflater,container,false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        setupAppBarListener()
        setupRecyclerViewScrollListener()
    }

    private fun setupRecyclerView() {
        binding.recyclerView.layoutManager = LinearLayoutManager(requireActivity())
        // 启用RecyclerView的嵌套滚动
        binding.recyclerView.isNestedScrollingEnabled = true
        
        // 优化RecyclerView性能
        binding.recyclerView.setHasFixedSize(false)  // 因为有loading footer，高度会变化
        binding.recyclerView.setItemViewCacheSize(20)  // 增加缓存
        // 禁用item动画，减少抖动
        binding.recyclerView.itemAnimator = null
        
        if (items.isEmpty()) {
            repeat(20) { index -> items.add("内容区列表项 #$index") }
        }
        adapter = ItemsAdapter(items, hasMore) { 
            // 加载更多的回调
            loadMoreData()
        }
        binding.recyclerView.adapter = adapter
    }
    
    private fun loadMoreData() {
        if (isLoading || !hasMore) return
        
        isLoading = true
        
        // 模拟网络请求延迟
        binding.recyclerView.postDelayed({
            val startIndex = items.size
            repeat(10) { index ->
                items.add("加载更多项 #${startIndex + index}")
            }
            
            // 模拟数据加载完的情况（比如加载3次后没有更多数据）
            if (items.size >= 50) {
                hasMore = false
            }
            
            isLoading = false
            adapter.updateLoadingState(hasMore)
            // 使用精确的notify方法，避免整体刷新导致抖动
            adapter.notifyItemRangeInserted(startIndex, 10)
            // 如果状态改变，刷新footer
            if (!hasMore) {
                adapter.notifyItemChanged(items.size)
            }
        }, 1000)
    }

    private fun setupAppBarListener() {
        binding.appBarLayout.addOnOffsetChangedListener(
            AppBarLayout.OnOffsetChangedListener { appBarLayout, verticalOffset ->
                val totalScrollRange = appBarLayout.totalScrollRange
                
                // 计算额外滚动量（当AppBarLayout完全折叠后）
                val extraScroll = if (kotlin.math.abs(verticalOffset) >= totalScrollRange && totalScrollRange > 0) {
                    totalScrollY
                } else {
                    0f
                }
                
                // 通知Activity滚动状态
                scrollListener?.invoke(totalScrollRange, verticalOffset, extraScroll)
                
                // 通知Activity AppBarLayout的折叠状态
                appBarOffsetListener?.invoke(totalScrollRange, verticalOffset)
            }
        )
    }

    private fun setupRecyclerViewScrollListener() {
        binding.recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)
                
                val totalScrollRange = binding.appBarLayout.totalScrollRange
                val appBarOffset = kotlin.math.abs(binding.appBarLayout.top)
                
                // 当AppBarLayout完全折叠后，累计额外的滚动距离
                if (appBarOffset >= totalScrollRange && totalScrollRange > 0) {
                    totalScrollY += dy
                    // 限制最大滚动距离（避免无限累加）
                    totalScrollY = kotlin.math.max(0f, totalScrollY)
                } else {
                    // AppBarLayout未完全折叠时，重置额外滚动
                    if (dy < 0) {
                        totalScrollY += dy
                        totalScrollY = kotlin.math.max(0f, totalScrollY)
                    } else {
                        totalScrollY = 0f
                    }
                }
                
                // 通知Activity滚动状态
                val verticalOffset = binding.appBarLayout.top
                val extraScroll = if (appBarOffset >= totalScrollRange && totalScrollRange > 0) {
                    totalScrollY
                } else {
                    0f
                }
                scrollListener?.invoke(totalScrollRange, verticalOffset, extraScroll)
            }
            
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                super.onScrollStateChanged(recyclerView, newState)
                // 当滚动停止时，确保状态稳定
                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    val totalScrollRange = binding.appBarLayout.totalScrollRange
                    val verticalOffset = binding.appBarLayout.top
                    val appBarOffset = kotlin.math.abs(verticalOffset)
                    val extraScroll = if (appBarOffset >= totalScrollRange && totalScrollRange > 0) {
                        totalScrollY
                    } else {
                        0f
                    }
                    scrollListener?.invoke(totalScrollRange, verticalOffset, extraScroll)
                }
            }
        })
    }

    
    /**
     * 设置AppBarLayout折叠状态监听器
     * @param listener (totalScrollRange, verticalOffset) -> Unit
     */
    fun setOnAppBarOffsetChangedListener(listener: (Int, Int) -> Unit) {
        this.appBarOffsetListener = listener
    }
    
    /**
     * 检查内层AppBarLayout是否完全折叠
     */
    fun isAppBarFullyCollapsed(): Boolean {
        if (!::binding.isInitialized) return false
        val totalScrollRange = binding.appBarLayout.totalScrollRange
        val verticalOffset = kotlin.math.abs(binding.appBarLayout.top)
        return verticalOffset >= totalScrollRange && totalScrollRange > 0
    }
    
    /**
     * 检查内层AppBarLayout是否完全展开
     */
    fun isAppBarFullyExpanded(): Boolean {
        if (!::binding.isInitialized) return false
        return binding.appBarLayout.top >= 0
    }


    
    /**
     * 设置外层AppBarLayout引用，用于控制下滑时的展开顺序
     */
    fun setOuterAppBarLayout(outerAppBar: AppBarLayout) {
        if (::binding.isInitialized) {
            val nestedCoordinator = binding.coordinatorLayout as? NestedCoordinatorLayout
            nestedCoordinator?.outerAppBarLayout = outerAppBar
        }
    }


    fun getAdapter(): ItemsAdapter = adapter
    
    /**
     * 重置加载更多状态（用于下拉刷新后）
     */
    fun resetLoadMoreState() {
        isLoading = false
        hasMore = true
        adapter.updateLoadingState(hasMore)
    }

    class ItemsAdapter(
        private val data: List<String>,
        private var hasMore: Boolean,
        private val onLoadMore: () -> Unit
    ) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        
        companion object {
            private const val VIEW_TYPE_ITEM = 0
            private const val VIEW_TYPE_LOADING = 1
            private const val VIEW_TYPE_NO_MORE = 2
        }
        
        // 防止LoadingViewHolder重复触发加载
        private var isLoadingTriggered = false
        
        override fun getItemViewType(position: Int): Int {
            return if (position < data.size) {
                VIEW_TYPE_ITEM
            } else {
                if (hasMore) VIEW_TYPE_LOADING else VIEW_TYPE_NO_MORE
            }
        }
        
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val inflater = LayoutInflater.from(parent.context)
            return when (viewType) {
                // 内容项
                VIEW_TYPE_ITEM -> {
                    val view = inflater.inflate(R.layout.item_content, parent, false)
                    ItemsViewHolder(view)
                }
                // 加载项
                VIEW_TYPE_LOADING -> {
                    val view = inflater.inflate(R.layout.item_loading, parent, false)
                    LoadingViewHolder(view)
                }
                //
                else -> {
                    val view = inflater.inflate(R.layout.item_no_more, parent, false)
                    NoMoreViewHolder(view)
                }
            }
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when (holder) {
                is ItemsViewHolder -> {
                    val itemData = data[position]
                    holder.bind(itemData, position)
                }
                is LoadingViewHolder -> {
                    // 当加载项可见时触发加载，防止重复触发
                    if (!isLoadingTriggered) {
                        isLoadingTriggered = true
                        onLoadMore()
                    }
                }
                is NoMoreViewHolder -> {
                    // 没有更多数据，不做处理
                }
            }
        }

        override fun getItemCount(): Int {
            // 数据项 + 1个footer（加载中或没有更多项）
            return data.size + 1
        }
        
        fun updateLoadingState(hasMore: Boolean) {
            val oldHasMore = this.hasMore
            this.hasMore = hasMore
            // 重置加载触发标志
            isLoadingTriggered = false
            // 只刷新最后一项（footer）
            if (oldHasMore != hasMore && data.isNotEmpty()) {
                notifyItemChanged(data.size)
            }
        }
    }

    class ItemsViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvTitle: android.widget.TextView = itemView.findViewById(R.id.tv_title)
        private val tvContent: android.widget.TextView = itemView.findViewById(R.id.tv_content)
        private val tvTime: android.widget.TextView = itemView.findViewById(R.id.tv_time)
        
        fun bind(data: String, position: Int) {
            tvTitle.text = data
            tvContent.text = "这是第${position + 1}条数据的详细内容描述"
            tvTime.text = "2025-10-23 ${10 + position % 12}:${position % 60}"
        }
    }
    
    class LoadingViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView)
    
    class NoMoreViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView)
}