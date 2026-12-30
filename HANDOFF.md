# 嘟记引导与开发者选项交接

## 1. 当前总目标与验收标准

开发者选项的红色风险告示固定在标题下方，滚动时持续可见，准确说明重置引导、通知测试和下载测试的影响，并保留已有操作。

## 2. 已完成改动清单

本次改动如下。

- `app/src/main/java/com/quenan/duji/ui/app/PageScaffold.kt` 的 `PageScaffold` 新增默认空的 `topBarBottomContent`，将内容传给 Miuix 顶栏的 `bottomContent`。其他页面维持原布局。
- `app/src/main/java/com/quenan/duji/ui/settings/DeveloperOptionsPage.kt` 在 `DeveloperOptionsPage` 顶栏下挂载 `DeveloperWarning`，使用 Miuix Card、Text、StatusColors.danger() 和统一间距。
- `app/src/main/res/values-zh/strings.xml` 和 `app/src/main/res/values/strings.xml` 增加 `developer_warning`。提示重置引导会暂停提醒、隐藏小部件内容，通知测试会发送系统通知，下载测试会消耗流量。

本会话前序改动已分别提交，可通过下列提交定位具体文件。

- `d34407f` 修复欢迎按钮右下角白块，在基础设置与完成页之间增加权限设置。
- `8e884ff` 取消循环引导，使用 DataStore 保存引导完成状态，完成后进入默认主页或指定页面。
- `924e2e5` 增加开发者选项、重置引导、通知测试、更新弹窗及下载测试。在关于应用页接入撤回同意，撤回后保留记录与偏好，暂停提醒并隐藏小部件内容。

## 3. 已运行验证与真实结果

- `.\gradlew.bat :app:compileDebugKotlin --console=plain` 成功，最终输出 `BUILD SUCCESSFUL in 15s`。
- `git diff --check` 通过。没有未解决的编译错误。
- 依照仓库规则未运行测试、打包、安装或实际触发测试通知与下载，未在真机检查视觉效果。

## 4. 未完成事项与下一步第一条指令

代码改动已完成，无待修复的已知编译问题。若继续本项工作，先读取 `AGENTS.md`、`docs/ui.md` 及第 2 节列出的本次改动文件并检查工作区。

1. 按用户提供的真机反馈检查标题折叠时告示是否保持可见，以及横屏、大字体和深浅主题下列表能否正常操作。
2. 仅按反馈做必要调整，完成后执行 Kotlin 编译与差异检查。没有新需求则无需重复修改。

## 5. 关键约束与已排雷结论

- 使用现有 MainActivity、Miuix NavDisplay 和 PageScaffold。风险告示使用顶栏内容槽，避免放进列表后随内容滚出视口。
- 以当前正式引导流程为准。完成后不再返回欢迎页，重置引导和撤回同意才会重新进入引导。
- 更新测试只处理临时文件，不得触发安装、覆盖正式更新缓存或更改真实忽略记录。正式更新保留版本与签名校验。
- 禁止跑测试，打包与真机验证由用户负责。每次后台等待不超过 60000ms。完成有变更的任务后使用统一前缀和中文摘要提交。
