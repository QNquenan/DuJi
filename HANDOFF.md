# 嘟记小部件交接

## 1. 当前总目标与验收标准

打卡小部件在未完成时显示灰色「今日未打卡」和日历打勾按钮，完成后保持原来的勾选状态。日子和人物选择页使用首页卡片、置顶分组和排序，选择项、配置预览和桌面标题跟随记录颜色，多选顺序保持不变。

## 2. 已完成改动清单

以下 Kotlin 路径均相对 `app/src/main/java/com/quenan/duji/`。

- `data/day/DayDao.kt` 的 `observeChoices` 和 `data/day/DayRepository.kt` 的 `listQuery` 共用首页的排序查询，优先置顶，再按已保存的排序设置排列。
- `ui/day/DayList.kt` 的 `DayEventCard` 支持标题颜色、末尾选择标记和关闭长按操作。首页原有日期计算、表情、渐变和标题底纹均复用。
- `ui/people/PeopleViewModel.kt` 的 `observeProfiles`、`personListOrder` 共用头像首字、生日天数和置顶姓名排序。`ui/people/PeoplePage.kt` 的 `PersonCard` 和 `ui/people/PersonCardContent.kt` 的 `PersonCardContent` 支持选择标记和标题着色。
- `ui/settings/WidgetSelectionPage.kt` 的 `choices`、`WidgetChoiceRow` 复用两种卡片和 `PinnedDivider`，保留单选、多选序号和数量限制。
- `widget/WidgetContent.kt` 的 `widgetContent`、`widgetTitleColor` 传递记录颜色，未设置或全透明时回退。`widget/WidgetViews.kt` 的 `widgetViews` 和 `ui/settings/WidgetSamples.kt` 的日历、日子列表、人物和打卡预览同步使用相应标题色和打卡状态。
- `widget/WidgetArtwork.kt` 的 `widgetCheckMark` 与 `ui/settings/WidgetSamples.kt` 的 `CheckMark` 用已有的 `kubai_solid_calendar_check` 替换未打卡的加号，完成态沿用 Miuix 勾。`ui/theme/StatusColors.kt` 的 `widgetPending` 控制未打卡灰色。
- `app/src/main/res/values/strings.xml`、`app/src/main/res/values-zh/strings.xml` 增加 `widget_check_in_pending`，保留应用其他页面的原操作文案。

## 3. 已运行验证与真实结果

- 本次离线执行 `.\gradlew.bat :app:compileDebugKotlin :app:processDebugResources --console=plain --offline`，输出 `BUILD SUCCESSFUL in 23s`。使用本机 Gradle 缓存和 Eclipse Adoptium JDK 21。未运行测试，本次未打包或安装。
- 上一版 `0b118df` 已完成日历天数字号自适应、七款高光与系统选择器预览图，按当时要求构建并覆盖安装到真机 2510DRK44C，安装包哈希一致，系统识别到七个提供程序。上一版使用本机 Android Debug 签名，未目视验证澎湃系统预览。当前真机不含本次新增改动。

## 4. 未完成事项与下一步第一条指令

本轮代码和编译检查已完成，没有待修复的编译错误。若收到继续要求，先查看 `git status --short --branch` 和 `git log -1 --oneline` 确认当前版本，并按用户新指令操作。如果明确要求安装新版，重新构建 Release，核对签名，选择物理设备并保留数据覆盖安装。不得复用上一版 APK 作为本次构建。

## 5. 关键约束与已排雷结论

先读 `AGENTS.md` 和 `docs/ui.md`。禁止跑测试，默认只做代码和编译检查。上一次打包和安装授权已完成。不要改动真实打卡记录。人物首页升降序为页面局部状态，选择页采用首页默认的置顶优先、姓名升序。置顶沿用首页分隔线，选择页不提供长按编辑菜单。日子的主色与标题底纹分开处理，透明色不能作为文字色。
