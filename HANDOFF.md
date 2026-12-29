# 嘟记应用更新交接

## 1. 当前总目标与验收标准

复刻 NexioSchedule Android 端通过 Gitee / GitHub Releases 获取更新的流程，同一数字版本按日期后缀比较，保留现有短版号、日志卡和翻转。用户明确要求先留空两个仓库地址。此时自动检查不联网，手动检查提示未配置。配置后应能从检查、提醒、下载、校验走到安装。

## 2. 已完成改动清单

- `gradle.properties`、`app/build.gradle.kts`、`gradle/libs.versions.toml` 提供两个空仓库配置、BuildConfig 字段、Shizuku 依赖和 AIDL。
- `app/src/main/AndroidManifest.xml`、`app/src/main/res/xml/update_paths.xml` 加入联网、安装权限和 Provider，FileProvider 只共享已校验 APK 目录。
- `app/src/main/aidl/com/quenan/duji/data/update/IUpdateInstaller.aidl` 提供安装和销毁接口。
- `app/src/main/res/values/updates.xml`、`app/src/main/res/values-zh/updates.xml` 为更新操作和设置提供英文、中文文案。

下列 Kotlin 路径相对 `app/src/main/java/com/quenan/duji/`。

- `data/AppContainer.kt` 共享更新仓库。`data/update/ReleaseApi.kt` 的 `ReleaseVersion` 和 `latestRelease` 比较主、次、修订、可选第四段和日期。正式通道过滤预发布与四段版本，Beta 固定 Gitee，取前十条中最高的新版本。
- `data/update/UpdateRepository.kt` 的 `check`、`configure`、`download`、`install` 处理每日检查、手动重查、缓存隔离、忽略版本和进度。`data/update/UpdatePackage.kt` 处理临时文件、完整性、包名、版本、签名与可选 SHA-256 校验。`data/update/ShizukuUpdateInstaller.kt` 仅尝试已授权的 Shizuku。
- `ui/app/AppNavigation.kt` 的 `UpdatePreferences` 支持路由恢复。`ui/app/DujiApp.kt` 和 `ui/app/MainPage.kt` 接入前台检查、首页提醒和页面导航。
- `ui/settings/UpdateReminder.kt`、`ui/settings/UpdatePreferencesPage.kt`、`ui/settings/UpdateAction.kt` 对应提醒弹窗、通道与下载源、检查下载和系统安装。`ui/settings/UpdatesPage.kt` 接入操作、商店跳转和日志来源。`ui/settings/UpdateVersionCard.kt` 接入状态，中央保留 V 0.1。`ui/settings/ChangelogPage.kt` 的 `currentReleaseNotes` 复用本地和远端日志布局。`ui/settings/ChangelogFlip.kt` 限定仅日志路由触发翻转。
- 前序提交 `37c893c` 已优化背景镜像和模糊，保留原翻转时长和正反面弯曲。

## 3. 已运行验证与真实结果

- 初次安装接口编译报 `Unresolved reference 'identifier' on receiver of type 'UserHandle'`，已改用系统当前用户参数。随后 Kotlin 编译通过。
- 使用 JDK 21 执行 `.\gradlew.bat :app:processDebugResources :app:compileDebugKotlin --console=plain`，输出 `BUILD SUCCESSFUL in 12s`，合并清单含联网权限、安装权限和两个 Provider。Git 差异检查通过。
- 未跑测试、未打包、未安装。空仓库配置下未联调远端请求、APK 校验、系统安装或 Shizuku，未验证真机动画和弹窗。

## 4. 未完成事项与下一步第一条指令

1. 先执行 `git status --short --branch` 和 `git log -1 --oneline`。当前用户要求的空配置实现已经完成，无需自行建仓或发布。
2. 用户提供发版地址后，再将 `gradle.properties` 中 `duji.update.gitee` 和 `duji.update.github` 分别填为 `账号/仓库名`，编译时生效。不要关联同名的装备管理项目。
3. 发版时保持包名、签名一致，递增 `versionCode`（当前为 1），Release 标签与 APK 的 `versionName` 对应，上传签名 APK。用正文提供新版日志，历史日志仍随应用内置。

## 5. 关键约束与已排雷结论

先读 `AGENTS.md` 与 `docs/ui.md`，使用 Miuix 和单 Activity NavDisplay，编译检查与打包测试分开。参考 NexioSchedule 提交 `b9a04929`。嘟记日期支持 YYMMDD 与 YYYYMMDD，同版本号下 `v0.1.0-261230` 高于 `v0.1.0-261229`，卡片短版号不参与判断。网络错误不写当日成功标记。用户点安装后，有授权才尝试 Shizuku，否则走 Android 系统安装器，不主动申请 Shizuku 权限。
