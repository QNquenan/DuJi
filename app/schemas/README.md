# Room schema

数据库通过 Room Gradle 插件导出 schema，当前版本为 4，已配置 V1 → V2 → V3 → V4 手动迁移。
`com.quenan.duji.data.DujiDatabase/1.json` 记录本仓库的 V1 结构，不包含旧应用使用同一版本号的其他表结构。
`com.quenan.duji.data.DujiDatabase/2.json` 和 `3.json` 已由编译生成；V3 增加日子背景路径和裁剪参数，保留旧数据。
`4.json` 增加背景亮度与模糊开关，默认保持原外观，迁移保留旧数据。
不要手写或修改生成的 JSON。后续变更数据库结构时递增版本并提供迁移，保留旧版本 schema。
