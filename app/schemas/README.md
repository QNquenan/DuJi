# Room schema

数据库通过 Room Gradle 插件导出 schema，当前版本为 2，已配置 V1 → V2 手动迁移。
`com.quenan.duji.data.DujiDatabase/1.json` 记录本仓库的 V1 结构，不包含旧应用使用同一版本号的其他表结构。
下次编译会生成 `com.quenan.duji.data.DujiDatabase/2.json`，应一并纳入版本控制。
不要手写或修改生成的 JSON。后续变更数据库结构时递增版本并提供迁移，保留旧版本 schema。
