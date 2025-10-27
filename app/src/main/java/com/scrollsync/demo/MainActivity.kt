package com.scrollsync.demo

import android.os.Bundle
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.scrollsync.demo.databinding.ActivityParentBinding

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityParentBinding
    private val tabTitles = listOf("推荐", "视频", "热点", "娱乐", "体育", "科技")
    private var currentPageFragment: PageFragment? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityParentBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)
        
        setupViewPager()
        setupOuterAppBarBehavior()
    }
    
    private fun setupViewPager() {
        // 设置ViewPager的Adapter
        val adapter = ViewPagerAdapter(this, tabTitles.size)
        binding.viewPager.adapter = adapter
        
        // 将TabLayout与ViewPager2绑定
        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            tab.text = tabTitles[position]
        }.attach()
        
        // 监听ViewPager页面切换
        binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                // 延迟获取Fragment，确保已经创建
                binding.viewPager.post {
                    updateCurrentFragment()
                }
            }
        })
        
        // 初始化第一个Fragment
        binding.viewPager.post {
            updateCurrentFragment()
        }
    }
    
    private fun setupOuterAppBarBehavior() {
        // 延迟设置Behavior，等待第一个Fragment加载
        binding.appBarLayout.post {
            val appBarParams = binding.appBarLayout.layoutParams as CoordinatorLayout.LayoutParams
            // 创建OuterAppBarBehavior，传入获取当前ChildFragment的lambda
            appBarParams.behavior = OuterAppBarBehavior(this) {
                currentPageFragment?.getChildFragment()
            }
            binding.appBarLayout.layoutParams = appBarParams
            
            // 监听外层AppBarLayout的状态
            binding.appBarLayout.addOnOffsetChangedListener(AppBarLayout.OnOffsetChangedListener { _, _ ->
                currentPageFragment?.updateRefreshEnabled()
            })
        }
    }
    
    private fun updateCurrentFragment() {
        // ViewPager2中Fragment的tag格式为 "f{position}"
        val currentFragment = supportFragmentManager.findFragmentByTag("f${binding.viewPager.currentItem}")
        if (currentFragment is PageFragment) {
            currentPageFragment = currentFragment
            currentPageFragment?.setOuterAppBarLayout(binding.appBarLayout)
            Log.d("MainActivity", "切换到Fragment: ${binding.viewPager.currentItem}")
        }
    }
}