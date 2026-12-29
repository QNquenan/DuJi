# 嘟记应用更新交接

## 1. 当前总目标与验收标准

嘟记从 Gitee 或 GitHub 的 `QNquenan/DuJi` Releases 检查更新，同一数字版本按日期后缀比较，保留短版号、日志卡和翻转。发布新版后，应能从检查、提醒、下载、校验走到安装。

## 2. 已完成改动清单

- `gradle.properties` 中的 `duji.update.gitee` 与 `duji.update.github` 均为 `QNquenan/DuJi`。`app/build.gradle.kts` 和 `gradle/libs.versions.toml` 配置 BuildConfig 字段、Shizuku 依赖和 AIDL。
- GitHub 是主仓库，Gitee 通过 Pull 镜像同步分支、提交和标签。根目录 `LICENSE` 和 `README.md` 采用标准 MIT 许可，第三方内容保留原许可。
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
- 接入仓库后执行 `.\gradlew.bat :app:generateReleaseBuildConfig :app:processDebugResources :app:compileDebugKotlin --console=plain` 成功，Debug 与 Release 生成的两个仓库字段均为 `QNquenan/DuJi`。
- 首次镜像完成后，两个远端的 `master` 均指向 `5792a2a`。核对时 Gitee 匿名接口返回 HTTP 200 和空列表，GitHub 匿名请求因限流返回 HTTP 403，已授权接口返回空列表。
- 未跑测试、未打包、未安装。尚无新版 APK 可用于验证提醒、下载、校验、系统安装和 Shizuku。

## 4. 未完成事项与下一步第一条指令

1. 下次发版前先执行 `git status --short --branch` 和 `git log -1 --oneline`，确认起点。保持包名和签名一致，递增 `versionCode`（当前为 1），并将 `versionName` 提升到高于 `v0.1.0-261230` 的版本。
2. 正式版在 GitHub 和 Gitee 分别发布 Release，标签与 APK 的 `versionName` 一致，正文填写新版日志并附上同一份签名 APK。镜像只负责 Git 数据。
3. 由用户在已包含更新源的旧版上分别选择两个来源，验证检查、提醒、下载、校验和安装。

## 5. 关键约束与已排雷结论

先读 `AGENTS.md` 与 `docs/ui.md`，使用 Miuix 和单 Activity NavDisplay，编译检查与打包测试分开。参考 NexioSchedule 提交 `b9a04929`。嘟记日期支持 YYMMDD 与 YYYYMMDD，同版本号下 `v0.1.0-261230` 高于 `v0.1.0-261229`，卡片短版号不参与判断。网络错误不写当日成功标记。用户点安装后，有授权才尝试 Shizuku，否则走 Android 系统安装器，不主动申请 Shizuku 权限。
