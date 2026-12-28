# 嘟记小部件展示页

## 当前总目标与验收标准

设置中的小部件页保留七款静态示例的全宽轮播。滑动或点击圆点时，名称、尺寸和介绍同步切换，页面不因换行而跳动。底部固定「如何添加到桌面」按钮，点击后显示三步说明。

## 已完成改动清单

以下 Kotlin 路径均相对 `app/src/main/java/com/quenan/duji/ui/`。

- `settings/WidgetsPage.kt` 移除 `2bb7efe` 新增的缩略图和自动回顶。每款 `WidgetPreview` 有独立介绍，`WidgetPageText` 按实际宽度和字号为标题和介绍分别预留最大高度。`WidgetGuideDialog` 参照 NexioSchedule 安卓引导，支持滚动查看步骤。
- `app/PageScaffold.kt` 增加可选的 Miuix 底栏，列表末尾按底栏实测高度留位。`theme/UiSpacing.kt` 移除两项缩略图专用间距。中英文资源已补齐七款介绍、按钮和弹窗文案。
- 已有提交 `6296eb4` 通过 `app/AppNavigation.kt` 的 `AppRoute.Widgets`、`app/DujiApp.kt` 的导航条目和 `settings/SettingsPage.kt` 的设置及搜索入口接入展示页。名称与示例文案在 `app/src/main/res/values/strings.xml` 和 `app/src/main/res/values-zh/strings.xml`。
- 已有提交 `8ee4bd9` 更新 `settings/WidgetSamples.kt` 的 `WidgetSample` 及各款示例，使用 Miuix GlassCard、不透明卡面和独立高光。日历为 2×2 和 1×1，日子列表为 4×2 三行，单项打卡为 2×2 和 4×2，番茄钟为 4×2，人物为 2×1。
- 已有提交 `957b230` 在 `settings/WidgetsPage.kt` 的 `WidgetGallery` 使用 `TileMode.Decal` 和 `LayerOutsets` 处理模糊边缘。

## 已运行验证与真实结果

使用本机 JDK 21 和 Gradle 缓存执行 `.\gradlew.bat :app:compileDebugKotlin --console=plain` 成功。中英文资源 XML 解析和 `git diff --check` 通过。未运行测试、打包或真机验证。

## 未完成事项与下一步第一条指令

本轮代码已完成。如需继续，先读 `docs/ui.md`、`settings/WidgetsPage.kt` 和 `settings/WidgetSamples.kt`。真机上待确认小屏和大字号下的翻页稳定性、底部按钮留位、引导弹窗滚动与返回。

## 关键约束与已排雷结论

本轮仅展示示例与添加说明。应用尚未注册桌面小部件，按钮只打开指引。保留全宽滑动、不透明卡面和高光。高光在略暗描边上绘制，避免白底饱和。翻页模糊避免使用默认 Clamp 重复边缘像素。按仓库规则只进行代码与编译检查，打包测试留给用户。上一份图标交接记录可从 `957b230:HANDOFF.md` 查阅。
