# 番茄钟专注统计

## 当前总目标与验收标准

在番茄钟的「更多 → 专注统计」中，7 天和 30 天视图都能点选任意一列，查看对应日期、专注时长和完成轮数，切换日期、关闭提示和返回页面时状态正确。

## 已完成改动清单

本次功能已提交为 `37f02ec`，只修改了 `app/src/main/java/com/quenan/duji/ui/pomodoro/FocusStatsPage.kt`。

- `FocusStatsChart` 按周期隔离图表状态，切换周期清除选择。
- `FocusBars` 按日期等分图表，沿用原有时长比例，按当前语言格式化日期。
- `FocusBar` 将点击范围扩展到整列，使用 Miuix `TooltipBox` 和 `PlainTooltip` 在柱顶显示详情，接入 `PageBackHandler` 并提供无障碍描述。

基础功能已提交为 `031d51c`。以下为该提交涉及的源文件与职责，Kotlin 路径相对于 `app/src/main/java/com/quenan/duji/`。

- `DujiApplication.kt`、`data/AppContainer.kt`、`data/pomodoro/PomodoroStatsRepository.kt`、`ui/pomodoro/PomodoroController.kt` 通过 `recordFocus` 在专注完成后按天累计，保留最近 365 天。
- `ui/app/AppNavigation.kt`、`ui/app/DujiApp.kt`、`ui/app/MainPage.kt`、`ui/pomodoro/PomodoroPage.kt` 接入可恢复的 `AppRoute.FocusStats`。
- `ui/pomodoro/PomodoroTools.kt`、`ui/pomodoro/PomodoroNotification.kt` 更换轮数图标，移除通知设置入口，保留计时通知。
- `ui/pomodoro/FocusStatsPage.kt`、`app/src/main/res/values/strings.xml`、`app/src/main/res/values-zh/strings.xml` 实现统计页及中英文文案。

## 已运行验证与真实结果

- `.\gradlew.bat :app:compileDebugKotlin --console=plain` 两次通过，最终为 `BUILD SUCCESSFUL in 5s`。
- `git diff --cached --check`、`git show --check --oneline HEAD` 均通过，功能提交后工作区干净。
- 无未解决的编译错误。按项目要求未运行测试、打包或进行真机验证。

## 未完成事项与下一步第一条指令

当前开发已完成。若收到真机反馈，先阅读 `docs/ui.md` 和 `FocusStatsPage.kt`，根据用户反馈的周期、日期和点击位置检查 `FocusBar`。重点关注首尾柱、零分钟日期和返回手势。

## 关键约束与已排雷结论

沿用项目固定版本 Miuix 自带的 Tooltip。通过点击调用 `show()`，关闭默认长按触发。统计完全为空时保留原空状态。无需修改计时逻辑、历史记录或数据库。只允许代码检查和编译，打包与测试交给用户。
