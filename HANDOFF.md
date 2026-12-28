# 嘟记小部件展示页

## 当前总目标与验收标准

在设置的小部件页展示七款静态示例。下方三排缩略图可切换上方全宽轮播，选中状态随轮播同步。卡片保持主题色、不透明底和高光边缘，滑动模糊时背景无矩形色块。

## 已完成改动清单

以下 Kotlin 路径均相对 `app/src/main/java/com/quenan/duji/ui/`。

- `settings/WidgetsPage.kt` 的 `overviewRows`、`WidgetsPage` 和 `WidgetThumbnail` 增加七款缩略图。按日子、打卡、番茄钟与人物档案排列成三行，显示名称、尺寸和选中描边。点选后切换大预览，列表已向下滚动时回到顶部。
- `theme/UiSpacing.kt` 增加 `widgetThumbnailHeight` 和 `widgetSelectionBorder`。本轮只改上述两个源码文件及本交接文件。
- 已有提交 `6296eb4` 通过 `app/AppNavigation.kt` 的 `AppRoute.Widgets`、`app/DujiApp.kt` 的导航条目和 `settings/SettingsPage.kt` 的设置及搜索入口接入展示页。名称与示例文案在 `app/src/main/res/values/strings.xml` 和 `app/src/main/res/values-zh/strings.xml`。
- 已有提交 `8ee4bd9` 更新 `settings/WidgetSamples.kt` 的 `WidgetSample` 及各款示例，使用 Miuix GlassCard、不透明卡面和独立高光。日历为 2×2 和 1×1，日子列表为 4×2 三行，单项打卡为 2×2 和 4×2，番茄钟为 4×2，人物为 2×1。
- 已有提交 `957b230` 在 `settings/WidgetsPage.kt` 的 `WidgetGallery` 使用 `TileMode.Decal` 和 `LayerOutsets` 处理模糊边缘。

## 已运行验证与真实结果

本轮使用本机 JDK 21 和 Gradle 缓存执行 `.\gradlew.bat :app:compileDebugKotlin --console=plain`，返回 `BUILD SUCCESSFUL in 4s`。`git diff --check` 通过。无未解决的编译错误。未运行测试、打包或真机验证。

## 未完成事项与下一步第一条指令

本轮代码已完成。接手时先读 `docs/ui.md`、`settings/WidgetsPage.kt` 和 `settings/WidgetSamples.kt`。如有用户反馈，优先核对小屏下最后一排点选后大预览是否可见、滑动时选中态是否同步、模糊边缘有无色块。以上视觉效果尚未在设备上确认。

## 关键约束与已排雷结论

仅展示，点选缩略图只切换预览。不要接入实际打卡、启动计时、人物跳转或桌面组件。保留全宽滑动，不恢复壁纸或半透明卡面。高光在略暗描边上绘制，避免白底饱和。翻页模糊避免使用默认 Clamp 重复边缘像素。按仓库规则只进行代码与编译检查，打包测试留给用户。上一份图标交接记录可从 `957b230:HANDOFF.md` 查阅。
