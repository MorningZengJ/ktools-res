# KTools 系统架构

## 项目概述

KTools 是一个个人工具类 Android 应用，采用单 Activity + Jetpack Compose 架构。包名 `com.morningzeng.ktools`，作者 Morning Zeng。190 个 Kotlin 源文件，约 29,000 行代码。

## 项目目标

- 长期可维护
- AI 可持续协作
- 模块清晰
- 避免大文件
- 易于扩展

## 架构原则

- feature-first
- 单向依赖
- 单一职责
- 低耦合
- 高内聚

## 技术栈

- **UI**: Jetpack Compose + Material3（支持动态取色、暗色主题）
- **导航**: Navigation Compose + 侧边抽屉（Route sealed class 定义路由）
- **DI**: Dagger Hilt（单例作用域，ProvideModule 提供所有依赖）
- **网络**: Retrofit2 + Moshi + OkHttp
- **持久化**: Room（SQLCipher 加密）+ DataStore Preferences + EncryptedSharedPreferences
- **图表**: Vico（节假日报表图表）
- **图片**: Coil（头像加载）+ Image Cropper（头像裁剪）
- **后台任务**: WorkManager（节假日提醒通知）
- **构建**: Gradle Kotlin DSL + Version Catalog（libs.versions.toml）
- **SDK**: compileSdk 36, minSdk 26, targetSdk 35, JVM 11

## 模块结构

单模块项目，所有代码在 `:app` 下。

```
app/src/main/java/com/morningzeng/ktools/
├── AppApplication.kt              # Hilt Application 入口
├── MainActivity.kt                # 唯一 Activity，承载 Compose + 抽屉导航
├── config/                        # AppDataStore、DatabaseConfig、KeyStoreManager、SyncDataInitializer
├── dao/                           # HolidayDAO、TagDAO、HolidayTagRelationDAO、JustMySocksHistoryDAO
├── di/                            # ProvideModule、DynamicBaseUrlInterceptor
├── di/annotations/                # JustMySocksRetrofit、TestOkHttpClient
├── enums/                         # AIProvider、CalendarType、DayOfWeek、DragAnchors、DrawerNavigationEnum、LoadState、RepeatType、TagType、ThemeMode、ThemePreset
├── model/                         # Constants、ProfileData、TopBarTitleData
├── model/dto/                     # AIServiceConfigDTO、AppInfo、BackupData、JustMySocksDTO、SyncData 等
├── model/entity/                  # Holiday、HolidayTag、HolidayTagRelation、JustMySocksHistory
├── model/seal/                    # AITestState、AppSortMode、AppTransferState、BatchTagState、HolidayReportData、MergeMode、OperationResult、SyncState、UiMessage 等
├── notification/                  # HolidayReminderWorker、NotificationConstants、NotificationInitializer
├── service/                       # AIService、AppInstallerService、CalendarCalculator、CalendarService、DataExportService、DataImportService、DataSyncService、HolidayDescriptionBuilder 等
├── service/common/                # BleConstants、ConnectionLifecycleManager、ProtocolIO
├── service/repository/            # AIServiceRepository、HolidayRepository、JustMySocksHistoryRepository、JustMySocksRepository、PreferencesRepository、TagRepository
├── service/retrofit/              # JustMySocksService
├── service/sync/                  # SyncConnection、SyncManager、SyncProtocol、SyncTransport
├── service/sync/bluetooth/        # BleAddressResolver、BleAdvertiser、BleConstants、BleScanner、BtHelper、BtSyncConnection、BtTransport
├── service/sync/wifi/             # NsdHelper、WifiLanTransport、WifiSyncConnection
├── service/transfer/              # AppTransferConnection
├── ui/compose/                    # BatchTagSheet、CalendarPicker、CommonComponents、DraggableFloatingButton、TagChip、TagColorSelector 等复用组件
├── ui/compose/calendar/           # CalendarComponents、CalendarDayCell、CalendarGrid、CalendarPickerDialog
├── ui/compose/sync/               # DataSelectionContent、SyncResultContent
├── ui/navigation/                 # AppNavGraph、AppNavigationBar、AvatarMenu、LocalNavController、ModernTopBar、Route
├── ui/theme/                      # AnimationDurations、Color、Dimens、GlassEffect、Theme、Type
├── ui/view/                       # HolidayView、HolidayEditorView、JustMySocksView、SettingsView、SyncView、AppShareView、ProfileView、TagManagerView、TagHolidayListView
├── ui/view/holiday/               # HolidayCard、HolidayFilterComponents、SwipeItem
├── ui/view/holiday/editor/        # RepeatRuleComponents
├── ui/view/holiday/report/        # HolidayReportView、ReportOverviewCard、EmotionSpectrumCard、MonthlyDistributionCard 等图表卡片
├── ui/view/profile/               # ProfileHeaderSection、ProfileBasicInfoCard、ProfileContactCard、ProfileSignatureCard
├── ui/view/settings/              # AboutCard、AIServiceEditDialog、AISettingsCard、NotificationSettingsCard、ThemeSettingsCard
├── ui/view/settings/ai/           # ModelField、ServiceListItem、TestConnectionSection
├── ui/view/settings/theme/        # ColorPickerDialog
├── ui/view/share/                 # AppItem、AppListContent、TransferContent、TransferResultSheet
├── utils/                         # HumanUtils、MoshiUtils、NumberUtils、UsageStatsPermissionHelper
├── utils/calendar/                # BaseCalendar、ChineseCalendar、ChineseFestival、Lunar、Solar、SolarTermCalculator
├── vm/                            # 各功能 ViewModel
└── vm/helper/                     # HolidaySelectionManager
```

## 功能模块

### 1. Holiday（节假日/事件追踪）
- 创建、编辑、删除节假日/事件（生日、节日、忌日、订阅续费等）
- 支持公历和农历，`ChineseCalendar` 实现完整的农历互转
- 支持重复规则（RepeatType: 年/月/周/日/自定义）
- 计算距下次发生的天数并排序
- 数据存储：Room + SQLCipher 加密（数据库名 `k_tools`），密钥通过 `KeyStoreManager` 存入 EncryptedSharedPreferences
- UI：滑动揭示编辑/删除、可拖拽 FAB
- View: `HolidayView`、`HolidayEditorView`、`HolidayCard`、`HolidayFilterComponents`、`SwipeItem`、`RepeatRuleComponents`
- ViewModel: `HolidayViewModel`（528 行，需拆分）、`HolidayReportViewModel`
- Repository: `HolidayRepository`

### 2. Tag（标签管理）
- 标签 CRUD，支持 10 种情感类型（TagType 枚举）
- 自定义标签颜色（TagColorSelector）
- 多对多关联：HolidayTagRelation 连接 Holiday 与 Tag
- 批量标签关联（BatchTagSheet）
- View: `TagManagerView`、`TagHolidayListView`
- ViewModel: `TagViewModel`、`TagHolidayListViewModel`
- Repository: `TagRepository`

### 3. Just My Socks（流量监控）
- 对接 JustMySocks API（`members/getbwcounter.php`）显示带宽使用情况
- 进度条显示百分比、总量、已用量、重置日倒计时
- 配置存于 DataStore Preferences（host、serviceId、subscriptionId）
- 使用 `@JustMySocksRetrofit` 限定符注入专用 Retrofit 实例
- View: `JustMySocksView`、`JustMySocksEditorView`
- ViewModel: `JustMySocksViewModel`
- Repository: `JustMySocksRepository`、`JustMySocksHistoryRepository`

### 4. Sync（跨设备同步）
- WiFi LAN + Bluetooth 双传输层
- SyncManager 统一管理同步流程
- BLE 设备发现与地址解析
- 合并模式：增量（Incremental）或覆盖（Overwrite）
- View: `SyncView`、`SyncDataSheet`、`DataSelectionContent`、`SyncResultContent`
- ViewModel: `SyncViewModel`
- Service: `SyncManager`、`SyncProtocol`、`SyncConnection`、`SyncTransport`
- 传输层: `BtTransport`、`WifiLanTransport`

### 5. AppShare（应用分享）
- APK 扫描、传输、安装
- 应用使用统计（今日/本周）
- BLE + WiFi 双传输通道
- View: `AppShareView`、`AppItem`、`AppListContent`、`TransferContent`、`TransferResultSheet`
- ViewModel: `AppShareViewModel`
- Service: `AppScannerService`、`AppTransferManager`、`AppInstallerService`、`AppUsageStatsService`

### 6. Settings（设置）
- 主题设置：6 种预设（ThemePreset）、自定义颜色、动态取色、玻璃效果、深色模式
- 通知设置：提醒时间、提前天数
- AI 服务配置：多提供商（OpenAI/Anthropic/Gemini/DeepSeek/Qwen/文心/Kimi/自定义）、测试连接、模型获取
- 数据管理：JSON 导出/导入（BackupData）
- 关于页面
- View: `SettingsView`、`ThemeSettingsCard`、`NotificationSettingsCard`、`AISettingsCard`、`AIServiceEditDialog`、`AboutCard`
- ViewModel: `SettingsViewModel`、`AISettingsViewModel`
- Service: `DataExportService`、`DataImportService`

### 7. Profile（个人信息）
- 头像裁剪（Image Cropper）
- 昵称、邮箱、签名编辑
- View: `ProfileView`、`ProfileHeaderSection`、`ProfileBasicInfoCard`、`ProfileContactCard`、`ProfileSignatureCard`
- ViewModel: `ProfileViewModel`

### 8. Holiday Report（节假日报表）
- 统计图表（Vico）：概览、情感分布、月度分布、日历类型、重复类型、年度时间线
- View: `HolidayReportView`、`ReportOverviewCard`、`EmotionSpectrumCard`、`MonthlyDistributionCard`、`CalendarTypeCard`、`RepeatTypeCard`、`YearlyTimelineCard`
- ViewModel: `HolidayReportViewModel`

### 9. Notification（通知系统）
- HolidayReminderWorker 基于 WorkManager 定时检查
- 情感化通知文案（根据 TagType 生成不同风格）
- NotificationInitializer 管理通知渠道

### 10. Calendar Utilities（日历工具）
- 完整农历系统：BaseCalendar、ChineseCalendar、Solar、Lunar
- 中国节日：ChineseFestival（16 个传统节日）
- 节气计算：SolarTermCalculator（24 节气）
- CalendarService、CalendarCalculator 提供业务层接口

## 导航

路由统一定义在 `Route` sealed class 中（`ui/navigation/Route.kt`）。

| 路由 | 模式 | 底部栏 | 抽屉 |
|------|------|--------|------|
| Holiday | `holiday` | 是 | 是 |
| TagManager | `tag_manager` | 否 | 是 |
| JustMySocks | `just_my_socks` | 是 | 是 |
| Sync | `sync` | 否 | 是 |
| AppShare | `app_share` | 是 | 是 |
| Settings | `settings` | 否 | 是 |
| Profile | `profile` | 否 | 否 |
| HolidayEditor | `holiday_editor?holidayId={holidayId}` | 否 | 否 |
| JustMySocksEditor | `just_my_socks_editor` | 否 | 否 |
| TagHolidayList | `tag_holiday_list/{tagId}/{tagName}` | 否 | 否 |
| HolidayReport | `holiday_report` | 否 | 否 |

底部导航栏路由：Holiday、AppShare、JustMySocks

## 数据流

```
View (Compose) → ViewModel → Repository → DAO → Room (SQLCipher)
                                 ↓
                          Retrofit Service → JustMySocks API
                                 ↓
                          SyncManager → BLE / WiFi Transport
```

ViewModel 通过 Hilt `@HiltViewModel` 注入，持有 Repository 引用。View 层通过 `hiltViewModel()` 获取。

## 关键依赖

| 组件 | 库 | 版本 |
|------|-----|------|
| DI | Dagger Hilt | 2.58 |
| 网络 | Retrofit2 + Moshi | 2.11.0 / 1.15.1 |
| 数据库 | Room + SQLCipher | 2.7.2 / 4.6.1 |
| 加密 | AndroidX Security Crypto | 1.1.0 |
| 存储 | DataStore Preferences | 1.2.1 |
| Compose | BOM | 2026.05.01 |
| 导航 | Navigation Compose | 2.9.3 |
| 图表 | Vico | 2.0.1 |
| 图片 | Coil | 3.2.0 |
| 裁剪 | Image Cropper | 4.6.0 |
| 后台 | WorkManager | 2.10.1 |

## 构建与运行

- `./gradlew assembleDebug` 构建调试包
- `connect.sh <port>` 通过 ADB 连接远程设备
- Release 构建已开启混淆和资源收缩（`isMinifyEnabled = true`）
- Debug 使用共享 debug 密钥（`debug.jks`）

## 测试

- 单元测试：12 个文件，约 2,500 行（ViewModel、Repository、DTO、Calendar 工具）
- 仪器化测试：2 个文件（HolidayDAO 测试 + 示例）
- 测试框架：MockK + Coroutines Test

## 已知风险

- 多个文件超过 300 行拆分阈值（HolidayViewModel 528 行、DataSelectionContent 538 行、CommonComponents 518 行等，共 20+ 文件超过 300 行）
- `service/impl/` 目录为空，可能为预留但未实现
- 部分硬编码中文字符串仍存在（主要在代码逻辑中，非 UI 文案）
- Debug 签名密钥密码明文写在 build.gradle.kts 中（共享调试密钥，低风险）
