# 本地存储

日子、人物档案和打卡共用一个 Room 数据库，设置和专注统计分别写入 Preferences DataStore，壁纸和头像保存在应用私有目录。支持手动导入导出，当前没有云同步。

## 导入导出

「设置 → 导入导出」通过系统文件选择器读写未加密的本地备份。应用偏好、系统授权、桌面小部件配置和正在运行的计时器不随备份迁移。

| 格式 | 支持范围 |
| --- | --- |
| 嘟记 JSON v5 | 可导入、导出日子及外观参数、人物档案、打卡项与打卡记录、专注统计，不含图片文件或设备上的图片路径 |
| 嘟记 ZIP v1 | 可导入、导出上述数据及壁纸和头像。清单为 `duji.json`，图片按日子或人物 ID 命名 |
| 旧版嘟记 JSON v1–v4 | 仅导入。v1 支持日子，v2 起包含打卡项与记录，v3 起包含提醒时分和提前天数，v4 增加当天提醒 |
| 倒数日 `.idmbaks` | 预留导入入口，暂未开放读写 |

[LegacyBackup](../app/src/main/java/com/quenan/duji/data/backup/LegacyBackup.kt) 以旧版保存的公历日期为基准，保留农历标记、生日、置顶和表情。纪念日按年重复，每周或每月选中的多个日期分别生成独立日子。仅支持当天、提前一天或提前七天的单个提醒，其他提前天数改为当天。旧版物品、日子备注、打卡项的颜色和表情没有对应字段。预览会提示无法迁移的物品、备注、日期范围及提醒调整。

[BackupArchive](../app/src/main/java/com/quenan/duji/data/backup/BackupArchive.kt) 在应用缓存中暂存文件。压缩包及解压总量各限 512 MiB，独立 JSON 文件及 ZIP 清单各限 64 MiB，单张图片限 16 MiB。日子、人物和打卡项合计最多 10 万条，每条文本总长不超过 262,144 个 UTF-16 代码单元，打卡记录最多 50 万条。

[BackupRepository](../app/src/main/java/com/quenan/duji/data/backup/BackupRepository.kt) 读取清单并核对文件列表，用户确认后合并数据。

- 日子和人物按创建时间与名称匹配，旧版日子还会核对目标日期。新记录重新分配 ID，按映射恢复生日关联，按本机日期重算下次发生时间。先导入 JSON 再导入对应 ZIP 时，仅补齐缺失的图片，已有图片保持不变。
- 打卡项按名称匹配，同名多项按 ID 顺序一一对应。每项只补齐缺失日期。日子、人物和打卡在同一 Room 事务中写入，失败时清理本次新建的图片。
- 专注统计按日期补缺，已有日期保留本机分钟数和轮数。专注统计单独写入 DataStore，失败时明确提示，可再次导入同一份备份。

## 入口与设置

`DujiApplication.container` 按需创建存储依赖。[AppContainer](../app/src/main/java/com/quenan/duji/data/AppContainer.kt) 将同一个数据库提供给日子、人物和打卡仓库，`MainActivity` 将容器传给 `DujiApp`。页面通过 ViewModel 订阅数据和提交修改。

[SettingsRepository](../app/src/main/java/com/quenan/duji/data/settings/SettingsRepository.kt) 维护名为 `settings` 的 DataStore。根部 `SettingsViewModel` 提供共享设置，`DayViewModel` 直接订阅日子的排序和视图。

| 设置 | 默认值 | 修改入口 |
| --- | --- | --- |
| 主题模式、莫奈取色、自定义主题色 | 浅色、关闭、未设置 | 设置 → 个性化。选择自定义颜色或恢复默认色会关闭莫奈取色 |
| 默认主页、预测性返回 | 那些日子、开启 | 设置 → 个性化 |
| 允许通知、实况通知 | 应用内默认开启，实况取决于系统支持和授权。关闭实况后保留普通番茄钟通知 | 设置 → 通知 |
| 打卡提醒、提醒时间 | 关闭、20:00 | 设置 → 通知 |
| 日子排序依据、方向、视图 | 日期、正序、列表 | 那些日子 → 顶栏菜单 |
| 专注、短休息、长休息时长 | 25、5、15 分钟 | 番茄钟 → 选择模式 → 开始前点击表盘时间 |
| 每组专注轮数 | 4 轮 | 番茄钟 → 更多 → 自定义轮数，或点击表盘轮数、进度点或进度条 |
| 计时期间保持亮屏 | 关闭 | 番茄钟 → 右上角更多 |

## 数据库与日子查询

[DujiDatabase](../app/src/main/java/com/quenan/duji/data/DujiDatabase.kt) 使用应用私有数据库 `duji.db`，显式启用 WAL。`day_events` 和 `people` 各自使用自增 Long 主键。版本变化、旧版 `days` 表兼容范围见 [Room 迁移记录](../app/schemas/README.md)。

- [DayEvent](../app/src/main/java/com/quenan/duji/data/day/DayModels.kt) 包含表单字段、日期计算结果、创建与更新时间、背景路径和外观参数。列表只读取 `DayListItem` 摘要。
- 农历事件同时保存目标公历 epochDay 与农历年、月、日、闰月标记。
- 重复规则按 `DayRepeat` 名称持久化，更名需提供迁移。表单枚举顺序与 `repeat_options` 对齐。
- 列表默认按置顶倒序、下次日期升序、主键倒序读取摘要，组合索引与默认排序一致。
- [DayRepository.observeDays](../app/src/main/java/com/quenan/duji/data/day/DayRepository.kt) 在数据库中排序，排序列与方向由枚举限定，关键词使用参数绑定。日期指下次发生日期，名字按系统本地化规则排序。各模式均保留置顶优先、主键倒序作为同值时的稳定顺序。
- Room PagingSource 每页 50 条，初次 50 条，预取 10 条，关闭占位项，最多保留约 200 条。
- 搜索按事件名称分页，沿用当前排序和视图。清空关键词显示全部记录，退出时释放搜索查询。
- 更新保留创建时间和已有外观。保存中阻止重复提交和关闭抽屉，写入成功后关闭并提示成功，失败时保留表单以便重试。

## 人物档案与生日关联

[Person](../app/src/main/java/com/quenan/duji/data/people/PersonModels.kt) 保存姓名、性别、主题色、头像路径、联系方式、称呼、关系、生日、备注和偏好。主题色为空时跟随当前主题色，也可以保存透明色或固定颜色。头像文件保存在应用私有附件目录，`avatarPath` 为空时使用姓名首字。姓名必填，爱吃的食物、忌口和爱好各自去除空项后按换行符存储。生日保存公历 epochDay、是否使用农历和是否隐藏年份。

[PersonDao.observeAll](../app/src/main/java/com/quenan/duji/data/people/PersonDao.kt) 返回全部档案。[PeopleViewModel](../app/src/main/java/com/quenan/duji/ui/people/PeopleViewModel.kt) 在 `Dispatchers.Default` 计算头像首字和生日倒计时，详情页复用同一倒计时函数。人物列表和搜索结果优先显示置顶档案，组内按姓名排序，方向由 `rememberSaveable` 保存，不写入 DataStore。长按档案可置顶或取消置顶，`people.pinned` 与关联生日的置顶状态相互独立。

人物倒计时直接根据档案里的生日计算，关闭「关联那些日子」后仍可显示。[PersonRepository](../app/src/main/java/com/quenan/duji/data/people/PersonRepository.kt) 在同一个 Room 事务中保存人物和关联的日子。`people.linkedBirthdayId` 记录日子 ID，没有外键或级联删除。

头像导入使用系统照片选择器，选图后可在裁切弹层中拖动和缩放位置，再在后台缩放到最长边 512px 并压缩为 WebP。`PersonAvatarStore` 使用按位图内存占用计算的 LRU 缓存，列表卡片只从缓存或私有文件加载缩略图。编辑时替换或删除头像会清理旧文件，删除人物也会清理头像文件。

| 操作 | 保存结果 |
| --- | --- |
| 填写生日并首次开启关联 | 创建一条 `BIRTHDAY` 日子，将新 ID 写入人物档案 |
| 保持关联并编辑人物 | 按 ID 更新日子的名称和生日信息，保留已有置顶、提醒、颜色和背景等设置 |
| 关闭关联或保存没有生日的档案 | 清空关联 ID，保留原日子。以后重新开启会创建新日子 |
| 删除人物 | 只删除人物档案，保留原日子 |
| 单独编辑或删除关联日子 | 不回写人物档案。若原日子已删除，下次保存带生日且仍开启关联的档案时会新建日子并更新 ID |

## 重复日期

[DayCalendar](../app/src/main/java/com/quenan/duji/calendar/DayCalendar.kt) 的可选日期为 1901-01-01 至 2100-12-31，农历转换使用 UTC+8。[DayTimeSource](../app/src/main/java/com/quenan/duji/data/day/DayTimeSource.kt) 按设备时区确定今天，监听跨日、系统时间和时区变化。

[DayOccurrences](../app/src/main/java/com/quenan/duji/data/day/DayOccurrences.kt) 从原始目标日期 `targetEpochDay` 计算下次发生日期 `nextOccurrenceEpochDay`，`calculatedForEpochDay` 记录计算基准日。启动、恢复前台和日期环境变化时，`DayViewModel` 请求刷新。同一基准日已刷新过就跳过，否则按索引分批处理过期事件和时钟回拨后基准日在未来的事件，每批最多 256 条。

`DayRepository` 内的写入与日期刷新共用一个 `Mutex`。人物生日关联由 `PersonRepository` 在事务内直接调用 `DayDao`，复用 `DayRepository.event` 构建事件。

重复事件以原始目标日期为起点，不产生早于该日期的记录。剩余天数按需计算，不写入数据库。

| 重复规则 | 日期计算 |
| --- | --- |
| 不重复 | 保留原日期，过去的日子可以显示已经过了多少天 |
| 每周 | 只选择星期。首次取今天或之后最近的对应星期，此后每 7 天一次 |
| 每月 | 新建时仅选公历 1–31 日，以含有该日号的当月或上月为锚点。短月取月末，之后恢复原日号。例如 1 月 31 日在平年依次对应 2 月 28 日、3 月 31 日 |
| 旧版农历每月 | 普通月和闰月都参与计算，超过当月天数时取月末 |
| 每年、生日 | 公历 2 月 29 日在平年取 2 月 28 日。农历优先匹配原闰月，当年无该闰月则取同名普通月，缺少三十时取月末。生日可隐藏年份 |
| 自定义 | 只填写正整数天数 N。首次取保存当天的 N 天后，此后每 N 天一次 |

## 日子列表与详情

- [DayList](../app/src/main/java/com/quenan/duji/ui/day/DayList.kt) 和搜索结果共用列表、双列块日历两种布局，均按日历天数计算。置顶与未置顶各自分组，两组都有数据时才显示分隔线。
- 列表与搜索结果复用单行卡片，上下内边距各 10dp。天数预留五位数字宽度，单位「天」与数字间隔 4dp。开启「起始日 +1」时，显示天数加一。
- 事件颜色 `color` 为 `null` 时跟随主题色，透明 ARGB（0）表示不要颜色，其余值为固定颜色。自定义颜色即使与当前主题色相同也仍按固定颜色保存。单行卡片有事件色时显示从左向右、从卡片开头开始淡出的渐变。
- 名称背景色 `nameBackgroundColor` 独立保存。空值或透明色不显示底纹，选择主题色时保存当时的颜色值。
- 点击日子按 ID 打开详情，长按可置顶、取消置顶、编辑或删除。快捷置顶与取消置顶只更新 `pinned` 和 `updatedAt`。详情更多菜单提供编辑、外观、视图和删除。编辑复用新增表单，未修改日期或周期时保留原计算锚点。
- [详情卡片](../app/src/main/java/com/quenan/duji/ui/day/DayDetailCard.kt) 与块日历共用布局。详情卡片最大边长 320dp，居中后上移 24dp，顶端显示事件名称和状态，中间显示时长，底部显示日期与星期。
- [DayDetailUnit](../app/src/main/java/com/quenan/duji/ui/day/DayDetailUnit.kt) 默认显示天数。详情菜单可切换年、月、周、日视图，按每年 365 天、每月 30 天、每周 7 天换算。单位只保存在页面状态中，不参与重复日期计算。
- 精细模式以本次发生日期在设备时区的零点为目标，按实际时长显示整天数和时、分、秒，起始日 +1 仍参与天数计算。详情页恢复时按秒刷新，外观编辑期间暂停。提醒提前天数与提醒时分单独保存。
- 删除先弹出确认框，写入成功后关闭并提示成功，从详情删除会返回列表。失败保留页面并允许重试。更新和删除均阻止重复提交。

## 外观与附件

[DayDetailViewModel](../app/src/main/java/com/quenan/duji/ui/day/DayDetailViewModel.kt) 持有外观草稿，旋转时保留编辑状态。取消时恢复原图，只有点「应用」才写入。

[外观编辑器](../app/src/main/java/com/quenan/duji/ui/day/appearance/DayAppearanceEditor.kt) 进入时捕获一次原页面快照，用 380ms 将预览缩至 75%，再用 120ms 切回实时画面。顶部提供取消和应用，底部可更换背景、调整效果和事件颜色。设置抽屉初始高度为窗口的 52%，展开时预览上移、顶栏淡出。退出时用 500ms 恢复原尺寸。

1. 通过系统照片选择器取图。[DayBackgroundStore](../app/src/main/java/com/quenan/duji/data/files/DayBackgroundStore.kt) 在 `Dispatchers.IO` 解码，长边最多 1920px，使用内存缓存复用位图。
2. 更换图片时先将新图压缩为 WebP，写到私有 `files/attachments` 目录。背景支持拖动和双指缩放，偏移限制在图片覆盖范围内。Room 只保存相对路径、缩放、归一化偏移、亮度、背景模糊等参数和卡片效果。普通卡片与玻璃卡片分别保存着色强度。
3. 数据库更新成功后尝试删除替换前的旧图。更新失败则保留草稿并尝试清理新文件。删除日子时也会尝试删除对应背景。

[PrivateFileStore](../app/src/main/java/com/quenan/duji/data/files/PrivateFileStore.kt) 提供通用 Uri 导入和相对路径解析、删除，路径限制在附件目录内。

## 打卡

[CheckInDao](../app/src/main/java/com/quenan/duji/data/checkin/CheckInDao.kt) 将打卡项保存在 `duji_check_in_items`，记录保存在 `duji_check_in_days`。记录的联合主键为项目 ID 和设备本地日期 `epochDay`，每项每天最多记一次。改名保留记录，确认删除时通过外键级联删除该项的记录。

长按标签或打开当前打卡项的更多菜单可置顶或取消置顶。操作只更新 `pinned`，当前选中项按 ID 保持不变。置顶项排在前面，两组内均可拖动排序。组内优先按 `sortOrder` 升序排列，未排序项按 ID 升序排在组末。

[CheckInViewModel](../app/src/main/java/com/quenan/duji/ui/checkin/CheckInViewModel.kt) 按 ID 恢复选中的标签，项目切换或设备日期变化后重新订阅当月数据。查询只返回当月打卡日期和 SQL 统计的累计天数，本月没有打卡时仍保留累计天数。

开启打卡提醒后，[CheckInReminders](../app/src/main/java/com/quenan/duji/notification/CheckInReminders.kt) 按本地时间安排下一次闹钟。到点后按当天的 `epochDay` 统计未完成项，有未完成项时发送一条汇总通知。未获精确闹钟权限时使用普通闹钟，提醒可能延迟。重启、应用更新、时间或时区变化后重新安排。

## 番茄钟

[番茄钟](../app/src/main/java/com/quenan/duji/ui/pomodoro/PomodoroPage.kt) 将三种模式各自的时长、每组专注轮数（1 至 99 轮）和亮屏偏好写入设置。仅在番茄钟页面处于前台并计时期间保持亮屏。左上角进入应用设置。

[PomodoroTimer](../app/src/main/java/com/quenan/duji/ui/pomodoro/PomodoroTimer.kt) 使用 `elapsedRealtime` 计算截止时间，暂停时保留剩余毫秒。当前模式、已完成轮数和计时进度随主页状态恢复。每组最后一轮专注完成后进入长休息，其余轮次完成后进入短休息。下一段由用户手动开始。应用进入后台后，返回主页时按截止时间校准。[PomodoroStatsRepository](../app/src/main/java/com/quenan/duji/data/pomodoro/PomodoroStatsRepository.kt) 按天保存专注分钟数和轮数，完成新一轮时保留最近 365 天的统计。

「重置轮数」清空本组已完成的专注轮数，保留每组轮数、当前模式、倒计时和暂停状态。在休息期间重置后，下一次专注从第 1 轮开始。调低每组轮数时，超出新上限的当前轮次按最后一轮计算。

后续如需保存单次专注的明细，沿用以下存储设想。

- 番茄钟会话按开始时间索引，在状态变化时写盘。同次开机的计时使用 `elapsedRealtime`，真实发生时间单独保存。
- 历史列表复用每页 50 条、预取 10 条的配置，统计通过 SQL 聚合，避免加载所有历史。

## 验证边界

仓库允许代码验证与编译检查，禁止运行测试。打包与真机验收由用户执行。
编译通过不代表已验证视觉还原度或设备帧率。
重点验收新增后重启仍可见、保存失败保留输入、连续点击不重复插入、跨日与时区变化、
短月与闰月、分页读取及十万条数据下的查询和滚动表现，不预设未经测量的耗时结果。
