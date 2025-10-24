# Android 嵌套滚动折叠效果示例

这是一个展示复杂嵌套滚动和AppBar折叠效果的Android Demo项目，实现了类似主流App的多层级滚动交互体验。

# 演示效果
![演示效果](https://github.com/DIABLOSER/NineGridImageView/blob/main/demonstrate.gif)

## 📱 功能特性

### 1. 两阶段折叠效果
- **第一阶段**：上滑时优先折叠Fragment内部的金刚区
- **第二阶段**：金刚区完全折叠后，继续折叠Activity的搜索框
- **Tab吸顶**：滚动过程中Tab栏始终吸顶显示

### 2. 双向滚动顺序控制
- **向上滑动**（折叠）：金刚区 → 搜索框
- **向下滑动**（展开）：搜索框 → 金刚区

### 3. 搜索框智能吸附
- 折叠超过50%时：自动完全收起
- 折叠不到50%时：自动完全展开
- 平滑的200ms动画过渡

### 4. 智能下拉刷新
- 只有当外层和内层AppBar都完全展开时才允许下拉刷新
- 避免在展开AppBar过程中误触发刷新

### 5. RecyclerView加载更多
- 滚动到底部自动加载更多数据
- 支持加载中、没有更多数据等状态显示

## 🏗️ 技术架构

### 核心自定义组件

#### 1. NestedCoordinatorLayout
```kotlin
// Fragment中使用的自定义CoordinatorLayout
// 功能：
// - 向上滑动时，先处理内部AppBar，折叠完成后将滚动传递给外层
// - 向下滑动时，检测外层AppBar状态，只有外层完全展开后才处理内层展开
```

#### 2. NestedScrollFrameLayout
```kotlin
// 支持嵌套滚动的FrameLayout
// 功能：
// - 同时实现NestedScrollingParent3和NestedScrollingChild3
// - 接收Fragment的滚动并传递给外层CoordinatorLayout
```

#### 3. OuterAppBarBehavior
```kotlin
// 外层AppBarLayout的自定义Behavior
// 功能：
// - 控制外层AppBar的折叠时机（只有内层完全折叠后才开始）
// - 实现搜索框的自动吸附效果
// - 向下滑动时优先展开外层AppBar
```

#### 4. SmartRefreshBehavior
```kotlin
// SmartRefreshLayout的自定义Behavior
// 功能：
// - 确保嵌套滚动事件正确传递
// - 配合MainActivity控制下拉刷新的启用状态
```

## 📂 项目结构

```
app/src/main/
├── java/com/example/demo/
│   ├── MainActivity.kt                    # 主Activity，控制外层AppBar和下拉刷新
│   ├── ChildFragment.kt                   # 子Fragment，包含RecyclerView和内层AppBar
│   ├── NestedCoordinatorLayout.kt         # 自定义CoordinatorLayout
│   ├── NestedScrollFrameLayout.kt         # 支持嵌套滚动的FrameLayout
│   ├── OuterAppBarBehavior.kt             # 外层AppBar的Behavior
│   └── SmartRefreshBehavior.kt            # SmartRefreshLayout的Behavior
│
└── res/layout/
    ├── activity_parent.xml                # 主Activity布局
    ├── fragment_child.xml                 # Fragment布局
    ├── item_content.xml                   # RecyclerView内容项
    ├── item_loading.xml                   # 加载中Footer
    └── item_no_more.xml                   # 没有更多Footer
```

## 🎯 实现原理

### 滚动事件传递链

```
用户滑动RecyclerView
    ↓
Fragment的AppBarLayout (第一阶段)
    ↓
NestedCoordinatorLayout (检测内层AppBar状态)
    ↓
NestedScrollFrameLayout (中转层)
    ↓
SmartRefreshLayout
    ↓
外层CoordinatorLayout
    ↓
外层AppBarLayout (第二阶段，OuterAppBarBehavior控制)
```

### 关键机制

#### 1. 两阶段折叠控制

**NestedCoordinatorLayout.onNestedPreScroll():**
```kotlin
// 向上滑动（折叠）
if (dy > 0) {
    // 先让外层处理（检测是否需要折叠）
    dispatchNestedPreScroll(dx, dy, parentConsumed, null, type)
    // 内层正常处理剩余滚动
    super.onNestedPreScroll(target, dx - parentConsumed[0], dy - parentConsumed[1], consumed, type)
}

// 向下滑动（展开）
if (dy < 0) {
    if (!isOuterAppBarFullyExpanded()) {
        // 外层未展开，只传递给外层，内层不处理
        dispatchNestedPreScroll(dx, dy, parentConsumed, null, type)
        return // 阻止内层展开
    } else {
        // 外层已展开，内层正常处理
        super.onNestedPreScroll(target, dx, dy, consumed, type)
    }
}
```

**OuterAppBarBehavior.onNestedPreScroll():**
```kotlin
// 向上滑动（折叠）
if (dy > 0) {
    if (isInnerCollapsed) {
        // 只有内层完全折叠后才消费滚动
        super.onNestedPreScroll(...)
    }
}

// 向下滑动（展开）
if (dy < 0) {
    // 总是优先展开外层
    super.onNestedPreScroll(...)
}
```

#### 2. 自动吸附实现

**OuterAppBarBehavior.onStopNestedScroll():**
```kotlin
override fun onStopNestedScroll(...) {
    super.onStopNestedScroll(...)
    snapAppBarIfNeeded(coordinatorLayout, abl)
}

private fun snapAppBarIfNeeded(...) {
    val collapsedPercentage = absOffset.toFloat() / totalScrollRange.toFloat()
    
    val targetOffset = if (collapsedPercentage > 0.5f) {
        -totalScrollRange  // 折叠超过50%，自动收起
    } else {
        0  // 否则自动展开
    }
    
    animateAppBarTo(coordinatorLayout, appBarLayout, targetOffset)
}
```

#### 3. 智能下拉刷新

**MainActivity.updateRefreshEnabled():**
```kotlin
private fun updateRefreshEnabled() {
    val outerExpanded = binding.appBarLayout.top >= 0
    val innerExpanded = childFragment.isAppBarFullyExpanded()
    val canRefresh = outerExpanded && innerExpanded
    
    binding.smartRefreshLayout.setEnableRefresh(canRefresh)
}
```

## 🔧 使用方法

### 1. 添加依赖

在 `build.gradle.kts` 中添加：

```kotlin
dependencies {
    // Material Design
    implementation("com.google.android.material:material:1.10.0")
    
    // SmartRefreshLayout
    implementation("io.github.scwang90:refresh-layout-kernel:2.1.0")
    implementation("io.github.scwang90:refresh-header-classics:2.1.0")
}
```

### 2. 布局结构

**Activity布局 (activity_parent.xml):**
```xml
<androidx.coordinatorlayout.widget.CoordinatorLayout>
    
    <com.google.android.material.appbar.AppBarLayout>
        <TextView />  <!-- 搜索框，可折叠 -->
        <TextView />  <!-- Android大Tab，吸顶 -->
    </com.google.android.material.appbar.AppBarLayout>
    
    <SmartRefreshLayout app:layout_behavior="@string/appbar_scrolling_view_behavior">
        <com.example.demo.NestedScrollFrameLayout>
            <!-- Fragment容器 -->
        </com.example.demo.NestedScrollFrameLayout>
    </SmartRefreshLayout>
    
</androidx.coordinatorlayout.widget.CoordinatorLayout>
```

**Fragment布局 (fragment_child.xml):**
```xml
<com.example.demo.NestedCoordinatorLayout>
    
    <com.google.android.material.appbar.AppBarLayout>
        <TextView app:layout_scrollFlags="scroll|exitUntilCollapsed" />  <!-- 金刚区 -->
        <TextView />  <!-- Tab，吸顶 -->
    </com.google.android.material.appbar.AppBarLayout>
    
    <FrameLayout app:layout_behavior="@string/appbar_scrolling_view_behavior">
        <RecyclerView />
    </FrameLayout>
    
</com.example.demo.NestedCoordinatorLayout>
```

### 3. 代码配置

**MainActivity:**
```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    // ...
    
    // 设置自定义Behavior
    val appBarParams = binding.appBarLayout.layoutParams as CoordinatorLayout.LayoutParams
    appBarParams.behavior = OuterAppBarBehavior(this, childFragment)
    
    // 监听AppBar状态，控制下拉刷新
    childFragment.setOnAppBarOffsetChangedListener { _, _ ->
        updateRefreshEnabled()
    }
}
```

**ChildFragment:**
```kotlin
override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    // 设置外层AppBarLayout引用
    // 在MainActivity中调用：
    // childFragment.setOuterAppBarLayout(binding.appBarLayout)
}
```

## 📝 关键配置说明

### AppBarLayout scrollFlags

- **可折叠视图**: `app:layout_scrollFlags="scroll|exitUntilCollapsed"`
- **吸顶视图**: 不设置 `layout_scrollFlags`

### Behavior配置

- **外层AppBarLayout**: 使用 `OuterAppBarBehavior`
- **SmartRefreshLayout**: 使用 `SmartRefreshBehavior` + `app:layout_behavior`
- **RecyclerView**: 默认的 `@string/appbar_scrolling_view_behavior`

## 🐛 常见问题

### 1. 滑动冲突问题
- 确保 `NestedScrollFrameLayout` 正确实现了 `NestedScrollingParent3` 和 `NestedScrollingChild3`
- 检查 `SmartRefreshLayout.setEnableNestedScroll(true)` 是否已设置

### 2. AppBar不折叠
- 检查 `scrollFlags` 是否正确设置
- 确认 `layout_behavior` 已添加到正确的视图上

### 3. 下拉刷新误触发
- 确保在 `MainActivity` 中正确监听了两层AppBar的状态
- 检查 `updateRefreshEnabled()` 的逻辑

### 4. 动画不流畅
- 调整 `OuterAppBarBehavior` 中的动画时长（默认200ms）
- 检查是否有过多的日志输出影响性能

## 📊 性能优化

1. **RecyclerView优化**
   - 设置 `setItemViewCacheSize(20)` 增加缓存
   - 禁用 `itemAnimator` 减少抖动
   - 使用 `notifyItemRangeInserted()` 而非 `notifyDataSetChanged()`

2. **减少重复计算**
   - 缓存AppBar状态，避免频繁调用
   - 使用标志位避免重复的状态更新

3. **日志管理**
   - 生产环境移除调试日志
   - 使用条件编译控制日志输出

## 📄 License

MIT License

## 👨‍💻 作者

Demo Project

## 🙏 致谢

感谢以下开源项目：
- [Material Design Components](https://github.com/material-components/material-components-android)
- [SmartRefreshLayout](https://github.com/scwang90/SmartRefreshLayout)

