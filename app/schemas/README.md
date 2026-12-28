# Room schema

[DujiDatabase](../src/main/java/com/quenan/duji/data/DujiDatabase.kt) 当前为 [V20](com.quenan.duji.data.DujiDatabase/20.json)，包含 `day_events`、`people`、`duji_check_in_items` 和 `duji_check_in_days`。手动迁移在 `create()` 中注册，自动迁移在 `@Database` 中声明。没有配置破坏性重建。

| 版本变化 | 迁移方式 | 主要变化 |
| --- | --- | --- |
| V1 → V2 | 手动 | 按需创建 `day_events` 和三个索引，保留已有表 |
| V2 → V3 → V4 | 手动 | V3 添加背景路径、缩放和偏移，V4 添加亮度与模糊开关 |
| V4 → V5 | 手动 | 添加主题、着色、透明度、模糊和折射等卡片外观字段 |
| V5 → V6 | 自动 | 添加卡片主题和玻璃开关 |
| V6 → V7 | 手动 | 将 `appearance_cardTheme` 改为 `appearance_cardTextColor`，转换取值并重置着色 |
| V7 → V8 → V9 | 自动 | V8 添加背景模糊半径，V9 通过 `RemoveCardOpacity` 删除透明度列 |
| V9 → V10 → V11 | 自动 | V10 调整着色默认值，V11 新增普通卡片和玻璃卡片各自的着色列，`SplitCardTint` 删除旧列 |
| V11 → V12 | 自动 | 添加日子名称背景色 `nameBackgroundColor` |
| V12 → V13 | 手动 | 新建 `people` 表及姓名、创建时间索引 |
| V13 → V14 | 手动 | 为 `people` 添加可空的 `linkedBirthdayId`，关联逻辑见[本地存储](../../docs/storage.md) |
| V14 → V15 | 手动 | 为 `people` 添加可空的主题色 `color` |
| V15 → V16 | 手动 | 为 `people` 添加可空的头像路径 `avatarPath` |
| V16 → V17 | 自动 | 新建打卡项和记录表，按项目和日期去重，删除项目时级联删除记录。表名使用 `duji_` 前缀以避开旧版打卡表，不导入旧记录 |
| V17 → V18 | 自动 | 为 `people` 添加置顶字段 `pinned`，已有档案默认不置顶 |
| V18 → V19 | 自动 | 为 `duji_check_in_items` 添加可空的 `sortOrder`。未排序的打卡项按 ID 排在已排序项之后 |
| V19 → V20 | 自动 | 为 `duji_check_in_items` 添加置顶字段 `pinned`，已有打卡项默认不置顶，保留原排序和打卡记录 |

**旧版兼容性**　[1.json](com.quenan.duji.data.DujiDatabase/1.json) 只记录本仓库的 `day_events` 结构。旧应用曾用同一版本号保存 `days`、打卡和物品表。V1 → V2 保留旧表，但没有将 `days` 的记录转换到新版列表。

变更表结构时递增数据库版本并提供迁移。由 [Room Gradle 插件](../build.gradle.kts) 导出新版本 JSON，保留已有版本，不手写或修改生成文件。
