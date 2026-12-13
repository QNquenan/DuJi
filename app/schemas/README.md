# Room schema

数据库从版本 1 开始，通过 Room Gradle 插件导出 schema。
首次编译后会生成 `com.quenan.duji.data.DujiDatabase/1.json`，应一并纳入版本控制。
不要手写或修改生成的 JSON。后续变更数据库结构时递增版本并提供迁移，保留旧版本 schema。
