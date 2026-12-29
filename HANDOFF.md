# 嘟记更新页交接

## 1. 当前总目标与验收标准

在「设置 → 更新」的版本卡片中央完整显示 `v0.1.0-261230`，在下方直接列出当前版本的三条变更，点「更新日志」时版本卡片沿横轴翻转并展开为全部日志，返回时收回到原卡片位置。

## 2. 已完成改动清单

以下 Kotlin 路径均相对 `app/src/main/java/com/quenan/duji/ui/`。

- `app/DujiApp.kt` 的 `DujiApp` 为 `AppRoute.Changelog` 单独配置 `ChangelogFlip`，沿用原有导航和返回处理。
- `settings/ChangelogFlip.kt` 的 `UpdateFlipBackground`、`ChangelogFlipLayer` 和 `rememberFlipFrame` 共用导航进度，在原卡片图层和完整日志页之间切换。包含横轴翻转、下沉、弧面弯曲、缩放、圆角裁切和背景模糊。正常进入的翻转和展开分别为 600 和 720 毫秒，返回分别为 460 和 540 毫秒。
- `settings/UpdateVersionCard.kt` 的 `VersionNumber` 保留完整版本号和逐字上浮，按实际可用宽度等比缩放。
- `settings/ChangelogPage.kt` 的 `currentRelease` 通过完整版本号匹配当前记录，`currentReleaseNotes` 分行展示版本、日期和内容。
- `settings/UpdatesPage.kt` 的 `UpdatesPage`、`UpdateContent` 接入翻转图层和当前版本日志，日志排在版本卡片与可选商店入口之间。
- `theme/StatusColors.kt` 新增 `updateFlipDim`，`theme/UiSpacing.kt` 新增 `updateNotesHeaderGap`。
- 前序提交 `e118014` 去除导入导出背景色斑并搭建更新页，`46a02e0` 按 Git 提交日期整理了 8 个版本的 43 项变更。中英文内容在 `app/src/main/res/values-zh/changelog.xml` 和 `app/src/main/res/values/changelog.xml`。

## 3. 已运行验证与真实结果

- `.\gradlew.bat :app:compileDebugKotlin --console=plain` 通过，输出 `BUILD SUCCESSFUL in 10s`。编译使用本机 JDK 21 和 Gradle 缓存。
- `git diff --check` 通过。只有 Git 的换行符提示，没有待修复的编译错误。
- 遵循项目规定未跑测试、未打包或安装。Kotlin 编译不覆盖 Android 设备上的着色器编译、实际画面与手势表现。

## 4. 未完成事项与下一步第一条指令

代码与编译检查已完成。若继续处理此页，先执行 `git status --short --branch` 和 `git log -1 --oneline` 核对当前版本。收到真机反馈后，重点核对列表滚动后的翻转起点、打开与返回时正反面的衔接、预测性返回中断时的位置，以及窄屏版本号是否完整。

## 5. 关键约束与已排雷结论

先阅读 `AGENTS.md` 和 `docs/ui.md`。保持单 Activity 与 Miuix NavDisplay 的路由、状态恢复和手势作用域。参考 NexioSchedule 的 `UpdateSettingsScreen.kt` 与 `AppRoutes.kt`，以 GitHub 提交 `b9a04929` 为基准，本机参考副本较旧。转场只覆盖日志路由，正面复用版本卡片图层，背面使用实际日志页。当前版本日志与历史页复用同一组资源。未接入联网检查、下载、安装。此前小部件交接可从 `1f9d47f` 的 `HANDOFF.md` 查阅。
