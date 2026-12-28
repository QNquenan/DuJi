# 嘟记图标调整

## 当前总目标与验收标准

Miuix 控件使用原版图标，仅下拉菜单选项和卡片业务内容使用缩小后的 Kubai 图标。菜单弹出前后图标一致，保留原点击范围，编译和资源链接通过。

## 已完成改动清单

本次在 `6a8a86a` 的基础上收窄 Kubai 使用范围。Kotlin 路径相对 `app/src/main/java/com/quenan/duji/ui/`，资源路径相对 `app/src/main/res/drawable/`。

- `docs/ui.md` 更新图标来源、空心和实心适用位置及尺寸。`theme/UiSpacing.kt` 定义 `cardCompactIcon`、`cardMetricIcon`、`cardFeatureIcon`，分别为 16、18、24 dp。
- `components/DayDropdownMenu.kt` 的 `DayMenuRow` 和 `components/DayDropdownPreference.kt` 的 `DayDropdownPreference` 使用 Kubai 菜单内容，箭头、勾选和触发按钮使用 Miuix。相关菜单和表单包括 `checkin/CheckInPage.kt`、`day/AddDaySheet.kt`、`day/DayDetailMenu.kt`、`day/DaySortMenu.kt`、`day/DayViewMenu.kt`、`day/appearance/DayAppearanceSheet.kt`、`people/AddPersonSheet.kt`、`people/PeoplePage.kt`、`pomodoro/PomodoroTools.kt`。
- 卡片内容保留 Kubai，涉及 `checkin/CheckInStatistics.kt` 的 `CheckInMetric`、`people/PersonCardContent.kt` 的生日图标、`people/PersonDetailPage.kt` 的 `PersonDetailIcon`、`pomodoro/FocusStatsPage.kt` 的 `FocusStatsHero`、`FocusStatsMetric` 与 `FocusStatsChart`。此前 `219f058` 的提示箭头定位保持不变。
- 以下文件的控件恢复到 `219f058` 的 Miuix 实现，含 `TopBarIconButton`、`BackNavigationIcon`、`DayCloseButton`、`DaySheetActionButton`、`ItemShortcutButton`、`emptyState` 以及设置、计时和通知图标。`app/PageScaffold.kt`、`checkin/CheckInCalendar.kt`、`checkin/CheckInTabMenu.kt`、`checkin/CheckInTabRow.kt`、`components/DayFormComponents.kt`、`components/DayOptionPickers.kt`、`components/EmptyState.kt`、`components/ItemPin.kt`、`components/ItemShortcutButton.kt`、`day/DayItemMenu.kt`、`day/DayList.kt`、`day/ThoseDaysPage.kt`、`day/appearance/DayAppearanceEditor.kt`、`pomodoro/PomodoroAction.kt`、`pomodoro/PomodoroNotification.kt`、`pomodoro/PomodoroPage.kt`、`settings/PersonalizationPage.kt`、`settings/SettingsPage.kt`
- 27 个菜单矢量文件以视口中心为轴缩放至 5/6。`kubai_line_alarm_clock.xml`、`kubai_line_cake.xml`、`kubai_line_calendar_1.xml`、`kubai_line_calendar_days.xml`、`kubai_line_calendar_off.xml`、`kubai_line_calendar_range.xml`、`kubai_line_calendar_week.xml`、`kubai_line_chart_bar.xml`、`kubai_line_image.xml`、`kubai_line_layout_list.xml`、`kubai_line_list_ordered.xml`、`kubai_line_mars.xml`、`kubai_line_moon.xml`、`kubai_line_palette.xml`、`kubai_line_pencil.xml`、`kubai_line_pin.xml`、`kubai_line_pin_off.xml`、`kubai_line_repeat.xml`、`kubai_line_rotate_ccw.xml`、`kubai_line_sliders.xml`、`kubai_line_sort.xml`、`kubai_line_sun.xml`、`kubai_line_sun_moon.xml`、`kubai_line_trash.xml`、`kubai_line_user_round.xml`、`kubai_line_venus.xml`、`kubai_solid_sun.xml`
- 删除 25 个不再使用的资源。`kubai_line_ban.xml`、`kubai_line_check.xml`、`kubai_line_chevron_down.xml`、`kubai_line_chevron_left.xml`、`kubai_line_chevron_right.xml`、`kubai_line_chevrons_up_down.xml`、`kubai_line_image_off.xml`、`kubai_line_image_plus.xml`、`kubai_line_minus.xml`、`kubai_line_more_horizontal.xml`、`kubai_line_plus.xml`、`kubai_line_search.xml`、`kubai_line_settings.xml`、`kubai_line_sparkles.xml`、`kubai_line_timer.xml`、`kubai_line_user_round_pen.xml`、`kubai_line_x.xml`、`kubai_solid_calendar_days.xml`、`kubai_solid_clipboard_check.xml`、`kubai_solid_contact_book.xml`、`kubai_solid_pause.xml`、`kubai_solid_pin.xml`、`kubai_solid_play.xml`、`kubai_solid_search.xml`、`kubai_solid_stop.xml`

## 已运行验证与真实结果

- `.\gradlew.bat :app:compileDebugKotlin :app:processDebugResources --offline --console=plain` 返回 `BUILD SUCCESSFUL in 25s`。
- 37 个 Kubai 矢量资源均可解析，引用与文件名逐一对应，无缺失或闲置。对照 `219f058` 检查了图标变更范围。
- 无未解决的编译错误。按项目要求未运行测试、打包或真机验证。

## 未完成事项与下一步第一条指令

当前改动已完成。若有真机反馈，先读 `docs/ui.md` 和反馈页面的实现，区分控件图标、菜单内容和卡片内容。可优先复核菜单开合、表单头部按钮以及专注统计和人物卡片的图标比例。

## 关键约束与已排雷结论

`GlassPopupItem` 的图标槽至少为 24 dp，单独修改资源默认宽高不会缩小图形。菜单内容已在矢量文件内缩至约 20 dp，引用时不要重复缩放。顶栏仍为 28 dp，底栏不变。图库许可在 `app/src/main/assets/licenses/Kubai-Icons.txt`。上一版 62 图标预览已过时。仅做代码与编译检查，禁止跑测试，打包交给用户。
