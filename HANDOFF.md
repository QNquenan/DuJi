# 嘟记循环引导交接

## 1. 当前总目标与验收标准

对齐 NexioSchedule 引导的玻璃字标和动效，首尾字标随流光变色，只有圆形控件能切换隐私同意状态，基础设置依次为主题、默认首页、预测返回手势，点击「开始使用」重新回到欢迎页。

## 2. 已完成改动清单

首次实现见提交 `162c3fc`。本次调整的 Kotlin 路径均相对于 `app/src/main/java/com/quenan/duji/ui/`。

- `app/OnboardingHero.kt` 的 `OnboardingHero`、`rememberMarkMaterial`、`WelcomeGlow` 共用流光采样层，字标使用 Miuix 纹理模糊和字形遮罩，着色器补充笔画内侧光影，调整了开场波纹和按钮入场。
- `app/OnboardingMotion.kt` 的 `atMillis`、`segment`、`onboardingBlur` 统一弹簧采样、时序和半分辨率模糊。
- `app/OnboardingLanguage.kt` 的 `OnboardingLanguage`、`languageBackground` 分别控制标题、语言卡片、底栏和返回动效。
- `app/OnboardingFlow.kt` 的 `LanguageTransition`、`SetupTransition`、`OnboardingSession` 调整了语言页、设置切页和循环退场时序。
- `app/OnboardingPages.kt` 的 `OnboardingTerms` 仅让 RadioButton 接收点击，`OnboardingBasics` 按要求调整设置顺序。
- `theme/StatusColors.kt` 和 `theme/UiSpacing.kt` 补充字标混色和语言卡片起点。

## 3. 已运行验证与真实结果

- `./gradlew.bat :app:processDebugResources :app:compileDebugKotlin --console=plain` 最终显示 BUILD SUCCESSFUL。中间出现的 dp 引用错误已修复。
- `git diff --check` 通过。没有执行测试、打包、安装或真机帧率测量。

## 4. 未完成事项与下一步第一条指令

代码改动已完成，真机视觉验收待用户处理。

1. 根据用户提供的设备反馈，先对照首尾字标的透色和内侧高光，再检查语言卡片进退场、快速继续和返回。
2. 核对同意文字不响应点击、圆形控件独立可切换，以及循环后同意状态重置、三项设置保留。

## 5. 关键约束与已排雷结论

- 修改 UI 前先阅读 `AGENTS.md` 和 `docs/ui.md`。仅做编译和代码验证，不跑测试或打包。
- `MainActivity.kt` 的 `showOnboarding = true` 和完成后重新进入引导是用户指定的临时行为，不添加完成标记。
- 参考版本为 HaoZai000/NexioSchedule 的 `b9a0492`，本机副本版本较早。引导固定浅色，使用嘟记已有的简体中文、英语和偏好存储。
- 背景和字标分层采样。需保留清晰帧直绘，避免持续整屏模糊。Android 运行时着色器的实际观感不能由 Kotlin 编译确认。
