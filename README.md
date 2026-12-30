# 嘟记 · Duji

[GitHub 主仓库](https://github.com/QNquenan/DuJi) · [Gitee 镜像](https://gitee.com/QNquenan/DuJi)

嘟记是一款用 Kotlin、Jetpack Compose 和 Miuix 编写的 Android 应用。日子、人物档案和打卡记录保存在本机，人物生日可以关联到「那些日子」。

## 功能与源码入口

| 功能 | 当前实现 | 从这里读起 |
| --- | --- | --- |
| 那些日子 | 列表与双列块日历、搜索、排序、置顶、增删改、公历与农历重复日期 | [ThoseDaysPage](app/src/main/java/com/quenan/duji/ui/day/ThoseDaysPage.kt) · [DayViewModel](app/src/main/java/com/quenan/duji/ui/day/DayViewModel.kt) |
| 日子详情 | 年、月、周、日视图，精确到秒的计时，壁纸与卡片外观编辑 | [DayDetailPage](app/src/main/java/com/quenan/duji/ui/day/DayDetailPage.kt) · [外观编辑](app/src/main/java/com/quenan/duji/ui/day/appearance/) |
| 人物档案 | 搜索、姓名排序、置顶、增删改、联系方式与偏好、生日倒计时及关联 | [PeoplePage](app/src/main/java/com/quenan/duji/ui/people/PeoplePage.kt) · [PersonDetailPage](app/src/main/java/com/quenan/duji/ui/people/PersonDetailPage.kt) |
| 设置 | 搜索并定位个性化选项，切换深浅模式、莫奈取色、主题色、默认主页和预测性返回 | [SettingsPage](app/src/main/java/com/quenan/duji/ui/settings/SettingsPage.kt) · [PersonalizationPage](app/src/main/java/com/quenan/duji/ui/settings/PersonalizationPage.kt) |
| 导入导出 | 在「导入」「导出」标签中选择 JSON 或含图片的 ZIP，支持旧版嘟记 JSON 迁移与合并预览 | [ImportExportPage](app/src/main/java/com/quenan/duji/ui/settings/ImportExportPage.kt) · [BackupRepository](app/src/main/java/com/quenan/duji/data/backup/BackupRepository.kt) |
| 通知 | 管理番茄钟实时通知、每日打卡提醒，发送测试通知并检查系统权限 | [NotificationSettingsPage](app/src/main/java/com/quenan/duji/ui/settings/NotificationSettingsPage.kt) · [CheckInReminders](app/src/main/java/com/quenan/duji/notification/CheckInReminders.kt) |
| 打卡 | 按标签切换打卡项，记录今日打卡，查看当月日历、本月和累计天数，支持置顶、组内拖动排序、添加、改名和删除 | [CheckInPage](app/src/main/java/com/quenan/duji/ui/checkin/CheckInPage.kt) · [CheckInViewModel](app/src/main/java/com/quenan/duji/ui/checkin/CheckInViewModel.kt) |
| 番茄钟 | 专注、短休息和长休息，支持暂停、继续、重置、分模式调整时长和计时亮屏 | [PomodoroPage](app/src/main/java/com/quenan/duji/ui/pomodoro/PomodoroPage.kt) · [PomodoroTimer](app/src/main/java/com/quenan/duji/ui/pomodoro/PomodoroTimer.kt) |

日子表单会保存提醒时间和提前天数，日子和关联生日暂未调度系统通知。当前没有云同步。可在「设置 → 导入导出」手动备份业务数据，备份文件未加密，请妥善保管。

## 启动与导航

1. [DujiApplication](app/src/main/java/com/quenan/duji/DujiApplication.kt) 持有应用级 [AppContainer](app/src/main/java/com/quenan/duji/data/AppContainer.kt)，按需创建数据库、各业务仓库、日期来源和文件存储。
2. [MainActivity](app/src/main/java/com/quenan/duji/MainActivity.kt) 是唯一的 Activity。它将容器传给 [DujiApp](app/src/main/java/com/quenan/duji/ui/app/DujiApp.kt)，由根部共享设置和主题，按导航条目创建业务 ViewModel 与弹层宿主。
3. 主页的四个标签用 `HorizontalPager` 切换。Miuix `NavDisplay` 管理主页、日子详情、人物详情、设置、通知和个性化页面。[AppNavigation](app/src/main/java/com/quenan/duji/ui/app/AppNavigation.kt) 保存和恢复路由、记录 ID 及设置搜索目标。
4. [AppBackNavigation](app/src/main/java/com/quenan/duji/ui/app/AppBackNavigation.kt) 统一接入 `NavigationEvent`。页面和弹层共用预测性返回开关，关闭后仍处理返回完成事件。

## 跟踪一次日子保存

[AddDaySheet](app/src/main/java/com/quenan/duji/ui/day/AddDaySheet.kt) 将表单整理为 `DayDraft`，交给 `DayViewModel.create`。[DayRepository](app/src/main/java/com/quenan/duji/data/day/DayRepository.kt) 校验字段、计算下次发生日期，再通过 [DayDao](app/src/main/java/com/quenan/duji/data/day/DayDao.kt) 写入 Room。写入成功后，主页关闭抽屉，在动画结束后显示系统 Toast。

列表通过 Paging 观察 `day_events` 的变化。[MainPageWorkState](app/src/main/java/com/quenan/duji/ui/app/MainPageWorkState.kt) 在切换标签或页面转场期间推迟日子列表的界面更新，空闲后先让 [DayListPresentation](app/src/main/java/com/quenan/duji/ui/day/DayListPresentation.kt) 展示新快照，再恢复表单预加载。

## 常见改动从哪里入手

- **日期计算**　[DayCalendar](app/src/main/java/com/quenan/duji/calendar/DayCalendar.kt) 处理农历转换和可选日期，[DayOccurrences](app/src/main/java/com/quenan/duji/data/day/DayOccurrences.kt) 计算下次发生日期。修改每年重复规则也会影响人物生日倒计时。
- **搜索与排序**　[DayRepository](app/src/main/java/com/quenan/duji/data/day/DayRepository.kt) 在数据库中查询并分页。人物页通过 [PeopleViewModel](app/src/main/java/com/quenan/duji/ui/people/PeopleViewModel.kt) 订阅全部档案，再由页面筛选和排序。
- **生日关联**　[PersonRepository.saveBirthday](app/src/main/java/com/quenan/duji/data/people/PersonRepository.kt) 在保存人物的同一事务中创建或更新日子。解除关联和删除人物都会保留已有日子。详见[本地存储](docs/storage.md)。
- **通用界面**　[PageScaffold](app/src/main/java/com/quenan/duji/ui/app/PageScaffold.kt) 负责顶栏、内容区和搜索层。[共享组件](app/src/main/java/com/quenan/duji/ui/components/) 包含日期选择器、分组卡片、菜单和抽屉采样宿主。[主题目录](app/src/main/java/com/quenan/duji/ui/theme/) 集中管理配色和间距。

## 开发与验证

[Gradle 工程](settings.gradle.kts) 只包含 `:app`。[example/android](example/android/) 是 Miuix 用法参考。应用资源位于 [app/src/main/res](app/src/main/res/)，默认文案为英文，中文文案在 `values-zh`。

[应用构建配置](app/build.gradle.kts) 使用 Java / Kotlin JVM 21，最低 API 33，目标 API 37，编译 SDK 37.2。依赖版本见[版本目录](gradle/libs.versions.toml)。在仓库根目录用 PowerShell 执行 Kotlin 编译检查。

```powershell
.\gradlew.bat :app:compileDebugKotlin
```

修改 UI 前阅读 [UI 规范](docs/ui.md)，变更数据库结构时查阅 [Room 迁移记录](app/schemas/README.md)。

### 自动发布

1. 在 GitHub Actions Secrets 中设置 `DUJI_KEYSTORE_BASE64`（密钥库的 Base64）、`DUJI_KEYSTORE_PASSWORD` 和 `GITEE_TOKEN`（嘟记仓库的 projects 权限）。在 Gitee 开启从 GitHub 拉取的仓库镜像。
2. 修改 [releaseVersion](app/build.gradle.kts)，例如 `1.0.0`。版本码按主版本 × 1000000 + 次版本 × 1000 + 修订号生成。每段最多三位，正式版本从 1.0.0 开始。
3. 在 [中文日志](app/src/main/res/values-zh/changelog.xml) 和 [英文日志](app/src/main/res/values/changelog.xml) 中添加对应的 `changelog_1_0_0` 数组，并在 [应用更新日志](app/src/main/java/com/quenan/duji/ui/settings/ChangelogPage.kt) 首行登记版本和日期。
4. 推送代码和对应标签（例如 `v1.0.0`）。[发布工作流](.github/workflows/release.yml) 校验版本、R8 映射和签名，将 APK 和中文日志发布到 GitHub，再同步到 Gitee。若镜像延迟，刷新 Gitee 镜像后在 Actions 中仅重跑失败的任务，复用已发布的 APK。

### 发行签名

Release 使用嘟记专用的 `duji-release` 密钥。请分别加密备份以下两个文件，换机或清理 Gradle 用户目录前确认备份可用。

- `~/.android/duji/duji-release.p12` 保存 PKCS12 密钥库。
- `<GRADLE_USER_HOME>/duji/duji-release.password` 保存密钥库和私钥共用的密码。`GRADLE_USER_HOME` 默认为 `~/.gradle`。

恢复后运行 `.\gradlew.bat :app:signingReport`，核对 Release 证书的 SHA-256 指纹。Debug 继续使用默认调试签名。

```text
E6:14:50:F2:5D:2B:CA:0A:CA:C1:C9:E2:BE:63:44:B3:6E:04:06:B0:52:6D:80:EA:DE:4F:55:48:98:A0:60:7C
```

## 许可协议

嘟记的原创代码和文档采用 [MIT 许可证](LICENSE)。Miuix 示例沿用 [Apache-2.0](example/android/LICENSE)，[Kubai Icons](app/src/main/assets/licenses/Kubai-Icons.txt) 等第三方内容遵循各自的原始许可。
