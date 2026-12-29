# 嘟记桌面小部件交接

## 1. 当前总目标与验收标准

七款桌面小部件需与应用内演示的比例、平滑圆角、玻璃边缘、色彩、图标、字重和布局一致，保留真实数据、列表各行入口、打卡按钮和整卡跳转。已于 2026 年 12 月 29 日完成模拟器两页桌面的同内容截图复核。

## 2. 已完成改动清单

初版实现见 `c2780a7`，外层阴影裁切修正见 `1382333`。随后根据覆盖安装后的截图修正了以下偏差。

- `app/src/main/res/layout/widget_frame.xml` 将桌面背景边界指定为完整宿主区域，避免桌面以缩放前的面板尺寸二次裁切。实测原先番茄钟圆环左侧少了约 16 像素。
- `app/src/main/java/com/quenan/duji/widget/WidgetArtwork.kt` 的 `widgetSurface` 按 Miuix 的顺序先绘制描边再填充，消除白色卡面多余的灰边。
- 同目录 `WidgetViews.kt` 的 `widgetViews` 与日历、小日历、列表布局、`values/widget.xml` 及中英文资源将数字和单位分开并按基线对齐。列表从顶部布局，人物头像和番茄钟文字按截图校准。

- `app/src/main/java/com/quenan/duji/widget/WidgetProvider.kt` 的 WidgetPreview 统一演示尺寸和圆角，WidgetProvider.onAppWidgetOptionsChanged 随桌面网格更新。WidgetReceiver 处理应用升级时全部样式的刷新。
- 同目录 `WidgetFrame.kt` 的 widgetFrame 与 widgetSizes 按桌面提供的 SizeF 等比缩放居中，整卡、点击区和背景一起变换。`WidgetArtwork.kt` 的 WidgetSurface、widgetSurface、widgetCheckMark 使用 Miuix 平滑圆角、玻璃阴影、高光、描边和原版加号或对勾。背景位图按尺寸、密度、配色缓存，着色器失败时保留平滑圆角。
- 同目录 `DujiWidgets.kt` 的 WidgetPalette、updatePalette、packageReplaced、render 负责同步配色、刷新已有实例、套用外层布局。`WidgetViews.kt` 的 widgetViews、widgetAvatar 对齐文字、天数单位、打卡图标和头像。
- `app/src/main/java/com/quenan/duji/ui/settings/WidgetSamples.kt` 与 `WidgetsPage.kt` 复用尺寸和表面绘制，保留演示外观。`app/src/main/java/com/quenan/duji/ui/theme/DujiTheme.kt` 和 `UiSpacing.kt` 向小部件传递当前主题色，统一打卡尺寸。
- `app/src/main/res/layout/` 下的 `widget_frame.xml`、`widget_calendar.xml`、`widget_mini_calendar.xml`、`widget_day_list.xml`、`widget_check_in.xml`、`widget_check_in_detail.xml`、`widget_pomodoro.xml`、`widget_profile.xml`、`widget_empty.xml` 对齐七款布局和空态。补上火焰，修正天数、标题、头像、统计区、圆环等尺寸和间距。
- `app/src/main/res/drawable/` 下的 `widget_surface.xml`、`widget_mini_surface.xml`、`widget_wide.xml`、`widget_profile_surface.xml`、`widget_divider.xml`、`widget_rule.xml`、`widget_ring.xml` 更新静态背景、分割线和圆环，移除已被原版 Miuix 图标替代的 `widget_check_pending.xml`。同一资源根目录 `values/widget.xml`、`values-night/widget.xml`、`values/strings.xml`、`values-zh/strings.xml` 对齐字重、固定字号、默认主题色、中英文系统选择器示例。

## 3. 已运行验证与真实结果

- 已读 AGENTS.md 和 docs/ui.md。模拟器 emulator-5554 为 1280×2856，480 dpi。ADB 截取了原桌面两页、七款演示和相同内容的选择预览。对照图保存在仓库外 `C:/Users/Administrator/.codex/visualizations/2026/12/29/01a2c023-2e10-7ca3-a900-36f1d6dff693/widget-before.png`，右侧仍是旧版。图中仅有小部件区域。
- 原始截图在 Windows 临时目录，文件名以 `duji-widget-` 开头、`-2e10.png` 结尾。原桌面两张中间名为 desktopAll、pageOther。七款同内容预览依次为 calendarSame、miniSame、listSame、checkSame、detailSame、pomoDemo、selectedPerson。依次为日历、小日历、列表、快捷打卡、打卡详情、番茄钟、人物档案。选择页卡片水平居中，顶部 y=499，番茄钟演示顶部 y=547。2×2 预览是 474×474 像素，1×1 是 201×201，4×2 是 1020×474，2×1 是 474×201。对照时应先统一宽度再比较高度、圆角和各元素边界。
- 原桌面五款所在页的日历宿主矩形为 (59,190,617,828)，小日历 (59,1870,315,2172)，列表 (59,862,1221,1500)，快捷打卡 (663,190,1221,828)，人物 (59,1534,617,1836)。另一页打卡详情 (59,526,1221,1164)，番茄钟 (59,1198,1221,1836)。读取新截图前先检查页面和坐标有没有变化。
- `JAVA_HOME` 指向用户目录下 `.gradle/jdks/eclipse_adoptium-21-amd64-windows.2`，`GRADLE_USER_HOME` 指向用户目录下 `.gradle`。初次沙箱内编译失败，报 `java.io.FileNotFoundException: ...gradle-9.6.1-bin.zip.lck`，改用获准的本机缓存后 `.\gradlew.bat :app:compileDebugKotlin :app:processDebugResources --console=plain` 最后一次输出 `BUILD SUCCESSFUL in 5s`。按仓库默认行尾设置 `git diff --cached --check` 通过，提交后工作区干净。
- 用户已明确允许本次打包、仅在 emulator-5554 上保留数据覆盖安装和修正后再安装复核。`gradlew.bat :app:assembleDebug --console=plain --offline` 构建成功，`adb -s emulator-5554 install -r -t` 返回 Success。最后一次更新为模拟器本地时间 13:41:24，设备上安装包的 SHA-256 与本地构建一致。
- 原七个实例均保留，复核期间新增的小日历也在，共八个实例。按应用内卡片宽度等比换算后，番茄钟圆环与预览均为 378×378 像素，日历大数字均为 269×128 像素，列表三行标题和日期的上沿一致。少量文字有约 1 至 3 像素的位置和抗锯齿差异。不同底色下的阴影观感也会不同。
- 对照图位于仓库外 `C:/Users/Administrator/.codex/visualizations/2026/12/29/01a2c03e-cba6-7c82-9579-c8c55a23a60f/widget-after.png`。左列为应用内同内容预览，右列为最终安装后的桌面截图。只裁切并等比缩放，不替换背景或卡片内容。

## 4. 未完成事项与下一步第一条指令

本次视觉核对已完成，无需重复安装。核对了桌面控件树中的整卡、列表三行和两个打卡按钮的可点击标志，未实际点击或改变打卡记录。未运行测试，未核对其他启动器和深色主题。本次打包授权仅限此次任务。

## 5. 关键约束与已排雷结论

- 按仓库的 AGENTS.md 与 docs/ui.md 约束工作，每次后台等待不超过 60000ms。禁止跑测试。保留用户放置的七款小部件、原有业务数据和交互，不用静态演示图片冒充实际效果。勿改动无关功能。
- 桌面网格与演示差异已实测。旧 2×2 宿主是 558×638，1×1 是 256×302，4×2 是 1162×638，2×1 是 558×302。原先直接铺满会拉伸。新布局以演示为基准等比居中。不要为了缩小差异反向修改演示。
- Android SDK 的 adb 在用户本地应用数据目录的 Android/Sdk/platform-tools/adb.exe。截图可用 PowerShell 7 的 adb exec-out screencap -p 保存至临时目录。系统默认 Python 缺 Pillow，可用用户目录下 .cache/codex-runtimes/codex-primary-runtime/dependencies/python/python.exe 的 Pillow 和 NumPy 量取像素。不要将临时截图和校验脚本提交到仓库。
