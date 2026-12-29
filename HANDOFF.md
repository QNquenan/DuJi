# 嘟记桌面小部件交接

## 1. 当前总目标与验收标准

用户已在模拟器两页桌面放好七款小部件，要求实际卡片与应用内「小部件」演示的比例、平滑圆角、玻璃边缘、色彩、图标、字重和布局完全相似。保留真实数据、列表每行的打开入口、打卡按钮与整卡跳转。需要在更新后的桌面上用相同数据逐一截图比对，有偏差继续修，当前尚未完成实物验收。

## 2. 已完成改动清单

本地提交 `c2780a7` 已包含全部实现。完整路径和差异可用 `git show c2780a7` 查看。

- `app/src/main/java/com/quenan/duji/widget/WidgetProvider.kt` 的 WidgetPreview 统一演示尺寸和圆角，WidgetProvider.onAppWidgetOptionsChanged 随桌面网格更新。WidgetReceiver 处理应用升级时全部样式的刷新。
- 同目录 `WidgetFrame.kt` 的 widgetFrame 与 widgetSizes 按桌面提供的 SizeF 等比缩放居中，整卡、点击区和背景一起变换。`WidgetArtwork.kt` 的 WidgetSurface、widgetSurface、widgetCheckMark 使用 Miuix 平滑圆角、玻璃阴影、高光、描边和原版加号或对勾。背景位图按尺寸、密度、配色缓存，着色器失败时保留平滑圆角。
- 同目录 `DujiWidgets.kt` 的 WidgetPalette、updatePalette、packageReplaced、render 负责同步配色、刷新已有实例、套用外层布局。`WidgetViews.kt` 的 widgetViews、dayCount、widgetAvatar 对齐文字、天数单位、打卡图标和头像。
- `app/src/main/java/com/quenan/duji/ui/settings/WidgetSamples.kt` 与 `WidgetsPage.kt` 复用尺寸和表面绘制，保留演示外观。`app/src/main/java/com/quenan/duji/ui/theme/DujiTheme.kt` 和 `UiSpacing.kt` 向小部件传递当前主题色，统一打卡尺寸。
- `app/src/main/res/layout/` 下的 `widget_frame.xml`、`widget_calendar.xml`、`widget_mini_calendar.xml`、`widget_day_list.xml`、`widget_check_in.xml`、`widget_check_in_detail.xml`、`widget_pomodoro.xml`、`widget_profile.xml`、`widget_empty.xml` 对齐七款布局和空态。补上火焰，修正天数、标题、头像、统计区、圆环等尺寸和间距。
- `app/src/main/res/drawable/` 下的 `widget_surface.xml`、`widget_mini_surface.xml`、`widget_wide.xml`、`widget_profile_surface.xml`、`widget_divider.xml`、`widget_rule.xml`、`widget_ring.xml` 更新静态背景、分割线和圆环，移除已被原版 Miuix 图标替代的 `widget_check_pending.xml`。同一资源根目录 `values/widget.xml`、`values-night/widget.xml`、`values/strings.xml`、`values-zh/strings.xml` 对齐字重、固定字号、默认主题色、中英文系统选择器示例。

## 3. 已运行验证与真实结果

- 已读 AGENTS.md 和 docs/ui.md。模拟器 emulator-5554 为 1280×2856，480 dpi。ADB 截取了原桌面两页、七款演示和相同内容的选择预览。对照图保存在仓库外 `C:/Users/Administrator/.codex/visualizations/2026/12/29/01a2c023-2e10-7ca3-a900-36f1d6dff693/widget-before.png`，右侧仍是旧版。图中仅有小部件区域。
- 原始截图在 Windows 临时目录，文件名以 `duji-widget-` 开头、`-2e10.png` 结尾。原桌面两张中间名为 desktopAll、pageOther。七款同内容预览依次为 calendarSame、miniSame、listSame、checkSame、detailSame、pomoDemo、selectedPerson。依次为日历、小日历、列表、快捷打卡、打卡详情、番茄钟、人物档案。选择页卡片水平居中，顶部 y=499，番茄钟演示顶部 y=547。2×2 预览是 474×474 像素，1×1 是 201×201，4×2 是 1020×474，2×1 是 474×201。对照时应先统一宽度再比较高度、圆角和各元素边界。
- 原桌面五款所在页的日历宿主矩形为 (59,190,617,828)，小日历 (59,1870,315,2172)，列表 (59,862,1221,1500)，快捷打卡 (663,190,1221,828)，人物 (59,1534,617,1836)。另一页打卡详情 (59,526,1221,1164)，番茄钟 (59,1198,1221,1836)。读取新截图前先检查页面和坐标有没有变化。
- `JAVA_HOME` 指向用户目录下 `.gradle/jdks/eclipse_adoptium-21-amd64-windows.2`，`GRADLE_USER_HOME` 指向用户目录下 `.gradle`。初次沙箱内编译失败，报 `java.io.FileNotFoundException: ...gradle-9.6.1-bin.zip.lck`，改用获准的本机缓存后 `.\gradlew.bat :app:compileDebugKotlin :app:processDebugResources --console=plain` 最后一次输出 `BUILD SUCCESSFUL in 5s`。按仓库默认行尾设置 `git diff --cached --check` 通过，提交后工作区干净。
- 没有打包、安装或跑测试。原模拟器装的是旧版 Debug，七个实例均存在。新版运行时效果尚未验证。

## 4. 未完成事项与下一步第一条指令

1. 先确认用户是否已回复允许本次在当前模拟器打包并保留数据覆盖安装。当前交接时提问组件已发出，尚未收到授权。若用户自行安装，直接核实版本与桌面状态。用户已允许截图，不需再询问截图许可。仓库默认将打包测试交给用户，未获例外授权不要执行打包或安装。
2. 获准后仅在 emulator-5554 使用新编译的 Debug APK 覆盖现有应用，保留数据与七个实例。签名不匹配时不要卸载或清数据。读取小部件相关的 DujiWidgets、AppWidgetHostView 报错及控件边界，截图两页。先确认所有卡片加载和覆盖更新正常，再按上节的同内容基准比对。检查等比缩放、边缘、天数字号及基线、统计区、原版图标和圆环。特别关注桌面宿主报出的 SizeF 是否匹配实测宽度、外层阴影是否被裁切。
3. 修正实际差异后复核并给出真实更新后并排截图。如果有进一步修改，按仓库要求编译、检查并以统一前缀加中文摘要提交。

## 5. 关键约束与已排雷结论

- 按仓库的 AGENTS.md 与 docs/ui.md 约束工作，每次后台等待不超过 60000ms。禁止跑测试。保留用户放置的七款小部件、原有业务数据和交互，不用静态演示图片冒充实际效果。勿改动无关功能。
- 桌面网格与演示差异已实测。旧 2×2 宿主是 558×638，1×1 是 256×302，4×2 是 1162×638，2×1 是 558×302。原先直接铺满会拉伸。新布局以演示为基准等比居中。不要为了缩小差异反向修改演示。
- Android SDK 的 adb 在用户本地应用数据目录的 Android/Sdk/platform-tools/adb.exe。截图可用 PowerShell 7 的 adb exec-out screencap -p 保存至临时目录。系统默认 Python 缺 Pillow，可用用户目录下 .cache/codex-runtimes/codex-primary-runtime/dependencies/python/python.exe 的 Pillow 和 NumPy 量取像素。不要将临时截图和校验脚本提交到仓库。
