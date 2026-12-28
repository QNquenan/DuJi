# DuJi UI 规范

Compose / miuix 相关的全部约定与踩坑约束。改 `app/src/main/java/com/quenan/duji/ui` 下任何文件之前先读本文件；
其余架构约束在仓库根的 [AGENTS.md](../AGENTS.md)。

- 改动ui之前可以进入 [示例app原代码](example/android) 下查看用法后再动工

## 图标

**Miuix 控件使用原版图标。** 设置项左侧图标、下拉菜单里的选项图标和卡片里的业务内容图标使用 [Kubai Icons](https://icons.kubai.design/zh/)。顶栏的设置按钮及设置项右侧的控件沿用 Miuix。

| 位置与用途 | 图标与尺寸 |
| --- | --- |
| 返回、搜索、设置、更多、排序和视图切换按钮 | 原版 Miuix。顶栏使用 `BackNavigationIcon` 和 `TopBarIconButton`，保留 `GlassIconButton` 与 `28.dp` 图标。弹出菜单的锚点与展开时使用同一图标。 |
| 进入箭头、下拉箭头、选中勾、添加、移除、确认、关闭 | 原版 Miuix。使用 `ArrowPreference`、`DropdownArrowEndAction`、`DayCloseButton`、`DaySheetActionButton` 等现有组件。 |
| 设置项左侧（含设置搜索结果） | 通过 Miuix 的 `startAction` 放置 `SettingsItemIcon`。使用 32 × 32 dp 的不透明纯色圆角矩形，圆角 9 dp，四周内缩 6 dp，居中显示 20 dp 的纯白 Kubai 单色图标（`kubai_mono_*`）。 |
| 下拉菜单内容 | 默认用空心线性 `kubai_line_*`。已开启的独立开关可用实心 `kubai_solid_*`，如保持亮屏。互斥选项统一用线性图标，选中状态由原版勾选标记表达。 |
| 卡片字段和图表标题 | 空心线性。电话、地址、网站、备注等字段用 `UiSpacing.cardFeatureIcon`。 |
| 卡片统计、生日标记与卡片内空状态 | 实心双色。连续天数用火焰，最长纪录用奖杯，生日用蛋糕。紧凑指标用 `cardCompactIcon`（16 dp），常规指标用 `cardMetricIcon`（18 dp），主图和生日标记用 `cardFeatureIcon`（24 dp）。 |

- **设置项图标**。按设置含义选择图标与底色，同一项在列表和搜索结果中共用配置。尺寸取自 `UiSpacing.settingsIconSize`、`settingsIconCorner` 和 `settingsIconInset`，底色取自 `StatusColors`，用 `squircleBackground` 绘制。图标用 `StatusColors.settingsIcon`，深浅主题下均为纯白。转换矢量资源时去掉半透明层，用镂空保留细节。图标跟随整行点击，`contentDescription = null`。明暗切换保留两张预览图，仅在搜索结果行显示图标。
- **菜单尺寸**。Miuix `GlassPopupItem` 的图标槽最小为 24 dp。菜单矢量图以视口中心为轴缩放至 5/6，图形按约 20 dp 展示。保留原有点击区域和菜单行高，共用资源不要重复缩放。
- **其他位置**。长按快捷按钮、外观工具栏、页面空状态、计时控制、系统通知、主页底栏及新增按钮沿用 Miuix。底栏四个标签依次使用 `MiuixIcons.Symbol.Years`、`ContactsBook`、`Ok`、`Timer`。启动图标、头像和日子自选表情沿用原资源。
- **资源与着色**。Miuix 图标传递 `VariableSymbol`，需要 `ImageVector` 时调用 `toImageVector()`。Kubai 按需从 `kubai-icons-static@0.36.0` 的 `svg-line`、`svg-duotone-mono` 转为 VectorDrawable，使用 `@DrawableRes Int`、`painterResource` 或 `ImageVector.vectorResource`。颜色跟随 Miuix 主题或 `StatusColors`。许可保留在 `app/src/main/assets/licenses/Kubai-Icons.txt`。

## 组件与布局

- 所有组件用 Miuix（其内部已用 squircle 渲染圆角）。Badge 使用 `squircleBackground(color, 3.dp)` + 9.sp Bold Monospace。顶栏弹出菜单使用 `GlassIconButton`（`.glassPopupAnchor(anchor)` + 图标上的 `.glassPopupAnchorContent(anchor)`）配合 `TopLayer { GlassIconDropdownMenu(...) }`。分段标签使用 `GlassSegmentedTabRow`。对话框和底栏弹窗优先使用 `GlassDialog` / `GlassBottomSheet` / `GlassDropdownPreference`（配合 `PageBackdropBox` 提供的 `LocalPageBackdrop`），`GlassDialog` 内输入框统一用 `GlassTextField`。

- **二级下拉菜单**：优先使用 Miuix `GlassIconDropdownMenu`；如果需要补充 Miuix 默认级联菜单没有的标题图标，必须保持 `GlassTransformPopup` + `GlassSecondaryPopup` 的原位展开、玻璃采样和返回动画，不能改成独立跳转式弹层。二级面板保留带父项图标的标题行，并在标题与选项之间使用 `GlassPopupDefaults` 的横向分隔线，二级具体选项不显示图标。一级父项的 `summary` 必须实时显示二级菜单当前选中项，避免标题和实际选项脱节；打开二级菜单时要保留父项摘要、选中状态与返回箭头。

- **自定义形状用 squircle modifier**（`top.yukonga.miuix.kmp.squircle.*`，非 miuix 组件的手搓形状不用 `RoundedCornerShape` clip/background）。按性能选：非点击纯色背景 → `squircleBackground`（无 offscreen layer，**不要 clip**）；图片/必须裁剪 → `squircleClip`（一个 offscreen layer）；可点击 → `squircleSurface` + `.clickable{}`（涟漪裁进圆角），条件可点击时退化为 `squircleBackground`。

- **页面骨架**：Scaffold + TopAppBar(scrollBehavior) + LazyColumn。LazyColumn 必须加 `.scrollEndHaptic().overScrollVertical().nestedScroll(scrollBehavior.nestedScrollConnection)`；`contentPadding` 仅设 top，不设 bottom；首个 item 是 Card/表单时加 `item { Spacer(12.dp) }`，SmallTitle / RestartRequiredHint 开头**不加**（SmallTitle 自带 8dp 上下边距）；末尾统一 `item { Spacer(Modifier.height(24.dp).navigationBarsPadding()) }`。**二级页面签名禁止 `bottomPadding: Dp` 参数**（靠末尾 Spacer 自适应）；**4 个 Pager Tab 例外**——外层 `MainPage` Scaffold 持有 bottomBar，必须接 `bottomPadding` 透传给 `contentPadding`。
- 人物表单中“爱吃的”“忌口”“爱好”等列表小标题需要避开卡片圆角，使用 `SmallTitle` 时将 `insideMargin` 的 `start` 设为 `GlassCardDefaults.CornerRadius`，保留默认的垂直间距。

- **顶栏/底栏毛玻璃**：所有页面 Scaffold 用 `BlurredBar` 包裹 `AdaptiveTopAppBar`（`GlassTopAppBar` 自带 `progressiveBlur` 与 `bandBrush`），MainPage 与每个二级页各自一份 backdrop（嵌套 layerBackdrop OK）。模式：顶层 `val backdrop = rememberBlurBackdrop()`、`blurActive = backdrop != null`、bar 色 `if (blurActive) Color.Transparent else surface`；内容区 `LazyColumn` 在 `.fillMaxSize()` 之后、`.horizontalCutoutPadding()` **之前**追加 `.then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)`——**`layerBackdrop` 绝不能放在 `horizontalCutoutPadding()`/`sidebarStartInset()` 之后**，否则横竖屏或侧边栏展开时采样层会被缩窄并向右偏移，导致顶栏模糊出现矩形截断与错位。窄屏底栏仅保留 `GlassNavigationBar` 与 `IosLiquidGlassNavigationBar`（均显示图标与文字，无固定底栏）。

- **搜索页骨架**：使用 `miuix.kmp.glass.GlassSearchOverlay` + `rememberGlassSearchBarAlpha` + `glassSearchBarTransition`。`Scaffold` 仅做 `graphicsLayer { alpha = barAlpha.value }` 与 `clearAndSetSemantics`（搜索展开时），`glassSearchBarTransition(expanded, blurEnabled) { 1f }` 只挂到 `AdaptiveTopAppBar.contentModifier`。将 `searchListState = rememberLazyListState()` 提至外层传给 `scrollOffset`，结果列表 `LazyColumn` 用匿名 `PaddingValues` 延迟计算顶部 `searchBarSpace + searchTopPadding()` 避开悬浮搜索框与渐进模糊顶带，并在 `LaunchedEffect(query)` 变动时归零滚动位置。

- **下拉刷新间距**：`PullToRefresh.contentPadding` 只偏移刷新头，不给列表补边距；顶部偏移需包含列表首项自身的顶距，避免刷新提示上方留白不足。

- **横屏屏幕缺口与侧边栏缩进**：miuix `Scaffold` 不自动 padding 内容，所有页面（含主页与二级页）的根 `LazyColumn` 均在 `layerBackdrop(backdrop)` 之后加 `Modifier.horizontalCutoutPadding()`（同时补齐水平 `displayCutout ∪ navigationBars` 与 `sidebarStartInset()`）。`AboutScreen` 的 `AdaptiveTopAppBar` 因 `defaultWindowInsetsPadding = false` 需传 `contentModifier = Modifier.horizontalCutoutPadding(applySidebarInset = false)`（避免与顶栏自带的 `topBarStartInset` 重复缩进），`AboutContent` 的头部 `Column` 与 `LazyColumn` 各自加 `.sidebarStartInset()`；`GlassSearchOverlay` 传 `horizontalInsetsModifier = Modifier.horizontalCutoutPadding()`、`searchTopPadding = LocalTopBarExtraTopInset.current`，结果 `LazyColumn` 同步加 `.horizontalCutoutPadding()`。

- **Card 间距**：水平 12.dp，每项统一 `padding(horizontal = 12.dp).padding(bottom = 12.dp)`；不用 `Arrangement.spacedBy`。**TextField 表单**不包 Card，直接同样的 padding。

- **多组件卡片拆为独立 lazy item（滚动性能）**：`LazyColumn` 里禁止 `item { Card { 多行 } }`——整卡一次性组合，行多时滚动/展开卡顿。改用 [GroupedCardItems](https://github.com/YuKongA/Mishka/tree/main/app/src/main/kotlin/top/yukonga/mishka/ui/component/GroupedCardItems.kt)：`groupedCardItems(keyPrefix, items = listOf(CardItem("k") { row() }, ...))` 每行独立 item，`CardSegment` 分角拼回视觉连续的卡片。要点：**分角背景**——有圆角的首/末段用 `squircleSurface`（fill+clip，**必须 clip**，否则段内 clickable 的方角涟漪溢出圆角），中间段纯 `background`（无 offscreen 最省），非末段直底角且不透明时通过 `drawBehind` 向下延伸 2px（`seamBleed`）防止 0.5x 降采样 RenderNode 光栅化漏出黑缝；语义对齐 miuix Card（surfaceContainer + 16.dp 圆角，preference 自带内边距故段 `insidePadding=0`）；`outerBottomPadding` 按所替换 Card 的 bottom padding 传；条件行用 `buildList`。`groupedCardItems` **不加 item 动画**（拆分是不可见的纯性能优化），需要动画自行在 item 内 `Modifier.animateItem(...)`，**placement spec 不能设 null**——否则下方各组硬跳、无展开感。

- **语义色 token**：状态/延迟/按钮/错误色统一走 `ui.theme.StatusColors`（`runState`/`delay`/`actionButton`/`danger`/`healthy`/`warning`/`neutral`/`selectedNodeContainer`/`trafficUpload`/`trafficDownload`/`usage`）。**禁止屏幕里散落 `Color(0xFF...)`**；合法颜色源仅 `MiuixTheme.colorScheme.*` 与 `StatusColors`。

- **Compose 1.13.0 API 约定**：派生状态用 `computedStateOf`，条件显隐动画用 `CapturedAnimatedVisibility`。`TextField` / `BasicTextField` 统一使用 `TextFieldState`（`rememberTextFieldState`，按 ID/UUID 重置时包 `key(...)`，单行用 `TextFieldLineLimits.SingleLine`，长度限制用 `maxLengthReject`），无捕获 `InputTransformation` 提取为文件级顶层常量避免重组期重复分配。

- 所有圆角一律使用miuix-squircle，胶囊形（pills）也不例外，平滑圆角文档在 [平滑圆角](https://compose-miuix-ui.github.io/miuix/zh_CN/guide/squircle)

- 让 UI isolate 保持在它的帧预算之内。对任何“会移动”的东西，标准是：移动过程中不掉帧，启动时最多掉一帧——从按下（press）到它的第一个移动帧，一次转场可以错过一个 vsync；从那时起，直到最后一个 bar item 在动效静止后淡入完成，任何一帧的 UI 工作时间都不得超过 120 Hz 下的 8 ms。只构建、重建、重绘发生变化的部分；无法在一帧内构建完成的首屏，要拆分到其 push 动画所占的多个帧中；把数据到达与延迟执行（deferred）的工作移出任何会移动的东西；把那些随用户数据增长、且在最大预期数据量下可能超过约 8 ms 的工作，在其算法已是线性或已缓存之后，移到 isolate 中执行。只有当手机上的 vsync 丢失超出噪声水平时，为帧率所做的改动才会被保留。

- 在编写具体页面前，先统一定义全局间距规范（如：页面水平外边距、模块垂直间距、卡片间间隙、卡片内边距），严禁在各个页面中各自使用一套独立的边距数值。

- 不同功能区域之间允许有合理的间距层级差异，但**不同页面的相同位置**（例如所有二级页面的左右边距、标题与首屏内容的距离）必须严格一致。

- 相同的组件（如信息卡片、列表项）无论出现在哪个页面，其内边距（Padding）和组件间的间距（Gap/Margin）都必须完全相同。

- **底部抽屉的滚动与按钮背景**：`GlassBottomSheet` 开启 `progressiveBlur = true`，将同一个 `LazyListState` 的实际偏移传给 `scrollOffset`，列表挂 `.nestedScroll(scrollBehavior.nestedScrollConnection)`（`rememberDaySheetScrollBehavior()`，固定顶栏折叠范围为 0，避免吞掉列表滚动）。本项目统一用 `daySheetScrollOffset(listState, scrollBehavior)` 合并列表偏移与弹性滚动偏移；`overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })` 同步弹性位移；列表不在首项时返回 `Float.MAX_VALUE`。当前 Miuix 抽屉没有 `scrollBehavior` 参数，其顶栏通过 `scrollOffset` 驱动按钮的玻璃背景，不能照搬页面顶栏的参数。`startAction` / `endAction` 使用 `DayCloseButton` / `DaySheetActionButton`，继承抽屉的玻璃 header context；不要另设 backdrop 覆盖它。抽屉回传的 `PaddingValues` 必须给实际滚动容器的 `contentPadding`，预组合与展示共用同一份列表状态。新增抽屉检查：滚动后按钮背景出现、回到顶部渐隐、重新打开仍与列表位置一致。

- **不足一屏的抽屉**：即使 `canScrollBackward = false`，也必须保留向上弹性滚动的位移；首项偏移使用 `(firstVisibleItemScrollOffset - overscrollOffset).coerceAtLeast(0f)`，不能提前返回 0，也不能使用可能残留的累计 `contentOffset`。同一个 lazy item 放多个纵向控件时必须用 `Column` 承载，避免重叠且确保列表测量完整内容高度。

- **抽屉内的下拉菜单采样**：菜单采样必须包含抽屉表面、正文和顶栏，统一使用下一条的完整场景采样；菜单通过根 Scaffold 的弹出层展示在采样宿主之外。不能直接沿用抽屉背后页面的 backdrop，也不能把弹出菜单本身包含进采样层。

- **抽屉内二级弹窗／抽屉的完整场景采样**：使用 `rememberSheetSceneBackdrop(pageBackdrop, show)` 与 `SheetSceneHost(scene)`，在根 Scaffold 弹出层中建立透明的全屏 Miuix Scaffold 采样宿主。一级抽屉在该宿主内使用 `renderInRootScaffold = false`，其表面仍采样原页面；宿主的 `layerBackdrop` 统一记录一级抽屉的整屏遮罩、玻璃表面、正文和顶栏，并通过 `onDrawUnderlay` 仅为采样补入页面背景。二级弹层与下拉菜单使用 `scene.backdrop`，继续由根 Scaffold 展示在采样宿主之外。不要把裸页面与单独面板手工叠加：漏掉一级遮罩会使面板内外色阶不同，二次模糊后出现脏色与分层色块；单独采样面板又会在二级抽屉更高时读到透明区域。宿主自身不得增加遮罩或返回处理；保留至一级抽屉关闭动画完成后调用 `scene.onDismissFinished()`，列表状态放在宿主外以保留重开位置。日子表单的日期、事件图标、时间、颜色弹层，以及人物表单的“添加更多项”和生日选择器均遵循此规则；检查一级顶栏模糊带、圆角、二级高于一级、拖动和深浅主题下是否连续采样且无透明带、硬边色块。

- **二级弹窗内部玻璃控件的采样**：每层控件采样它实际所在表面的背景。一级抽屉供二级弹窗采样；二级弹窗中的 Tab 等玻璃控件应采样二级弹窗自身的表面，不能继续复用一级抽屉的 backdrop。`GlassDialog` 未暴露独立表面采样插槽时，可用 Miuix `OverlayDialog` + `glassDialogSurface` 组合：把弹窗玻璃表面放在独立背景 Box 上记录 `layerBackdrop`，正文和 Tab 放在同级前景 Box，并保留原有内边距、圆角、遮罩及动效。不要在包含 Tab 的整个弹窗或正文容器上记录供 Tab 使用的 backdrop，否则会触发自身采样保护而跳过采样。

- **操作成功提示**：业务数据的创建、保存、更新、删除操作，必须在实际执行成功后统一调用项目的 `Context.showToast(...)`，显示 Android 系统级 Toast；每次操作只提示一次，弹层操作在关闭动画完成后提示。不要用页面内临时文本、Snackbar 或其他局部提示替代成功 Toast，不在提交请求时提前提示成功。

- **文案与菜单精简**：没有特殊要求时，不添加解释性文字、辅助说明或小标题，也不重复展示上级菜单标题；保留必要的字段名、操作名称、校验提示和删除确认。
