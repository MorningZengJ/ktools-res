# KTools

> [English](./README.md) | **中文**

一款基于 Jetpack Compose 和 Material 3 的个人 Android 工具箱应用。

<p float="left">
  <img src="https://img.shields.io/badge/Kotlin-7F52FF?style=flat&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack_Compose-4285F4?style=flat&logo=jetpackcompose&logoColor=white" alt="Compose" />
  <img src="https://img.shields.io/badge/Material_3-6750A4?style=flat" alt="Material3" />
  <img src="https://img.shields.io/badge/Dagger_Hilt-1784D2?style=flat" alt="Hilt" />
  <img src="https://img.shields.io/badge/Room-2D3748?style=flat" alt="Room" />
  <img src="https://img.shields.io/badge/SQLCipher-4A5568?style=flat" alt="SQLCipher" />
  <img src="https://img.shields.io/badge/Retrofit-3DDC84?style=flat&logo=square&logoColor=white" alt="Retrofit" />
</p>

## 功能特性

| 模块 | 说明 |
|---|---|
| **节假日追踪** | 创建、编辑、追踪各类事件（生日、节日、忌日、订阅续费等）。支持公历与农历双向转换。重复规则：年/月/周/日/自定义。滑动手势操作和可拖拽 FAB。 |
| **标签管理** | 标签 CRUD，支持 10 种情感类型（TagType）。自定义标签颜色。通过 `HolidayTagRelation` 实现节假日与标签多对多关联。批量标签分配。 |
| **TMDB 影视清单** | 搜索 TMDB（电影 & 剧集），浏览热门和发现页，添加到本地观影清单。标记已看/未看，添加笔记和个人评分。详情页包含演员、季信息和相似推荐。TMDB v4 OAuth 登录以获取认证 API 访问权限。 |
| **Just My Socks** | 通过 JustMySocks API 监控带宽使用情况。进度条显示百分比、总量、已用量和重置日倒计时。 |
| **签到** | 每日签到，支持千刀点数转人民币换算。 |
| **应用分享** | 扫描本地 APK，跨设备分享和安装应用。应用使用统计（今日/本周）。BLE + WiFi 双传输通道。 |
| **同步** | 通过 WiFi 局域网和蓝牙进行跨设备数据同步。支持增量或覆盖合并模式。 |
| **AI 助手** | 多提供商 AI 配置（OpenAI、Anthropic、Gemini、DeepSeek、Qwen、文心、Kimi、自定义）。连接测试和模型获取。自动选择最佳可用提供商。API 密钥存储在 EncryptedSharedPreferences 中。 |
| **日历工具** | 完整农历系统（公农历互转、16 个传统节日、24 节气）。 |
| **节假日报表** | 统计图表（Vico）：概览、情感分布、月度分布、日历类型、重复类型、年度时间线。 |
| **个人资料** | 头像裁剪、昵称、邮箱、签名编辑。 |
| **通知** | 基于 WorkManager 的节假日提醒，通知文案带有情感色彩。 |

## 技术栈

| 层次 | 技术 |
|---|---|
| UI | Jetpack Compose + Material 3（动态取色、暗色主题、玻璃效果） |
| 导航 | Navigation Compose + 抽屉 + 底部栏（路由定义在 `Route` sealed class） |
| 依赖注入 | Dagger Hilt（单例作用域，`ProvideModule`） |
| 数据库 | Room + SQLCipher（静态加密） |
| 网络 | Retrofit 2 + Moshi + OkHttp |
| 密钥存储 | AndroidX Security（EncryptedSharedPreferences，MasterKey AES-256-GCM） |
| 偏好存储 | DataStore Preferences |
| 图表 | Vico |
| 图片 | Coil 3 + Image Cropper |
| 后台任务 | WorkManager |
| 构建 | Gradle Kotlin DSL + Version Catalog |

## 架构

```
Compose View  →  ViewModel  →  Repository  →  DAO / Service  →  Room / Retrofit
```

- **`ui/view/`** — 功能页面
- **`ui/compose/`** — 可复用 Compose 组件
- **`ui/navigation/`** — 路由定义和导航 UI
- **`vm/`** — ViewModels（`@HiltViewModel`）
- **`service/repository/`** — 仓库层
- **`service/retrofit/`** — Retrofit 接口
- **`service/sync/`** — 同步协议和传输层（BLE / WiFi）
- **`dao/`** — Room DAOs
- **`model/dto/`** — 网络和导入/导出 DTO
- **`model/entity/`** — Room 实体
- **`model/seal/`** — 密封 UI/领域状态
- **`di/`** — Hilt 模块和限定符注解
- **`utils/calendar/`** — 农历和节气逻辑

## 安全

- **数据库加密**：Room 数据库通过 SQLCipher 加密。密钥在首次启动时生成，存储在 `EncryptedSharedPreferences` 中（AES-256-SIV 密钥加密，AES-256-GCM 值加密）。
- **AI API 密钥**：存储在独立的 `EncryptedSharedPreferences` 文件（`k_tools_ai_keys`）中，与数据库密钥隔离。
- **TMDB 令牌**：OAuth 访问令牌与 AI 密钥存储在同一个加密偏好中。
- **网络认证**：TMDB v4 Bearer 令牌通过 OkHttp 拦截器（`TmdbAuthInterceptor`）注入。

## 数据流

```
View (Compose)
  → ViewModel (@HiltViewModel，持有 Repository 引用)
    → Repository（业务逻辑，API 调用）
      → DAO（Room，Flow 驱动）
      → Retrofit Service（网络请求）
      → SyncManager（BLE / WiFi 传输）
```

## 项目结构

```
app/src/main/java/com/morningzeng/ktools/
├── AppApplication.kt                    # Hilt Application 入口
├── MainActivity.kt                      # 唯一 Activity，承载 Compose + 抽屉导航
├── config/
│   ├── AppDataStore.kt                  # DataStore 偏好存储辅助
│   ├── DatabaseConfig.kt                # Room 数据库 + SQLCipher 配置
│   ├── KeyStoreManager.kt              # EncryptedSharedPreferences 封装
│   └── SyncDataInitializer.kt          # 同步种子数据
├── dao/
│   ├── HolidayDAO.kt
│   ├── TagDAO.kt
│   ├── HolidayTagRelationDAO.kt
│   ├── JustMySocksHistoryDAO.kt
│   ├── CheckinSiteDAO.kt
│   ├── CheckinAuthDAO.kt
│   ├── SyncHistoryDAO.kt
│   └── WatchlistDAO.kt
├── di/
│   ├── ProvideModule.kt                 # Hilt 单例绑定
│   ├── DynamicBaseUrlInterceptor.kt
│   ├── CheckinCookieInterceptor.kt
│   ├── TmdbAuthInterceptor.kt          # TMDB Bearer 令牌注入
│   └── annotations/
│       ├── JustMySocksRetrofit.kt
│       ├── CheckinRetrofit.kt
│       ├── TestOkHttpClient.kt
│       └── TmdbRetrofit.kt
├── enums/
│   ├── AIProvider.kt
│   ├── CalendarType.kt
│   ├── MediaType.kt                     # MOVIE / TV
│   ├── WatchlistTab.kt                  # ALL / UNWATCHED / WATCHED
│   └── ... (ThemeMode, ThemePreset, TagType, etc.)
├── model/
│   ├── Constants.kt                     # 全局常量
│   ├── ProfileData.kt
│   └── TopBarTitleData.kt
├── model/dto/
│   ├── tmdb/
│   │   ├── ConfigurationResponse.kt
│   │   ├── GenreListResponse.kt
│   │   ├── MovieDetail.kt
│   │   ├── TvDetail.kt
│   │   ├── SeasonDetail.kt
│   │   ├── PersonDetail.kt
│   │   ├── TmdbSearchResponse.kt
│   │   ├── TmdbAuthDTO.kt              # 请求/访问令牌 DTO
│   │   └── TmdbImages.kt
│   ├── AIServiceConfigDTO.kt
│   ├── BackupData.kt
│   └── ...
├── model/entity/
│   ├── Holiday.kt
│   ├── HolidayTag.kt
│   ├── HolidayTagRelation.kt
│   ├── JustMySocksHistory.kt
│   └── WatchlistItem.kt
├── model/seal/
│   ├── OperationResult.kt               # 密封 Result<T>，用于 API 调用
│   ├── SyncState.kt
│   ├── UiMessage.kt
│   └── ...
├── notification/
│   ├── HolidayReminderWorker.kt         # WorkManager 周期检查
│   ├── NotificationConstants.kt
│   └── NotificationInitializer.kt
├── service/
│   ├── AIService.kt
│   ├── CalendarService.kt
│   ├── CalendarCalculator.kt
│   ├── DataExportService.kt
│   ├── DataImportService.kt
│   ├── HolidayDescriptionBuilder.kt
│   ├── repository/
│   │   ├── HolidayRepository.kt
│   │   ├── TagRepository.kt
│   │   ├── JustMySocksRepository.kt
│   │   ├── PreferencesRepository.kt
│   │   ├── AIServiceRepository.kt
│   │   └── WatchlistRepository.kt      # TMDB API + 本地 CRUD
│   ├── retrofit/
│   │   ├── JustMySocksService.kt
│   │   └── TmdbService.kt              # TMDB v3 数据 + v4 OAuth
│   ├── sync/                           # SyncManager, SyncProtocol, SyncTransport
│   ├── sync/bluetooth/                 # BLE 扫描、广播、传输
│   ├── sync/wifi/                      # NSD、WiFi 局域网传输
│   └── transfer/                       # 应用传输连接
├── ui/
│   ├── compose/
│   │   ├── CalendarComponents.kt
│   │   ├── CalendarDayCell.kt
│   │   ├── CalendarGrid.kt
│   │   ├── CalendarPicker.kt
│   │   ├── BatchTagSheet.kt
│   │   ├── TagChip.kt
│   │   ├── TagColorSelector.kt
│   │   └── ...
│   ├── navigation/
│   │   ├── Route.kt                    # 集中式路由定义
│   │   ├── AppNavGraph.kt              # NavHost 组合
│   │   ├── AppNavigationBar.kt         # 底部导航栏
│   │   └── ModernTopBar.kt
│   ├── theme/
│   │   ├── Color.kt
│   │   ├── Type.kt
│   │   ├── Theme.kt
│   │   ├── GlassEffect.kt
│   │   └── Dimens.kt
│   └── view/
│       ├── HolidayView.kt
│       ├── HolidayEditorView.kt
│       ├── holiday/
│       │   ├── HolidayCard.kt
│       │   ├── HolidayFilterComponents.kt
│       │   ├── SwipeItem.kt
│       │   └── report/                  # HolidayReportView + 图表卡片
│       ├── TagManagerView.kt
│       ├── JustMySocksView.kt
│       ├── WatchlistView.kt            # TMDB 影视清单主界面
│       ├── watchlist/
│       │   └── WatchlistDetailView.kt  # 电影/剧集详情 + 演员 + 季
│       ├── tmdb/
│       │   └── TmdbLoginView.kt        # TMDB OAuth WebView 登录
│       ├── SettingsView.kt
│       ├── settings/                    # ThemeSettingsCard, AISettingsCard 等
│       ├── SyncView.kt
│       ├── AppShareView.kt
│       ├── ProfileView.kt
│       └── checkin/
├── utils/
│   ├── MoshiUtils.kt
│   ├── HumanUtils.kt
│   ├── NumberUtils.kt
│   └── calendar/
│       ├── BaseCalendar.kt
│       ├── ChineseCalendar.kt          # 完整农历转换
│       ├── Lunar.kt
│       ├── Solar.kt
│       ├── ChineseFestival.kt          # 16 个传统节日
│       └── SolarTermCalculator.kt      # 24 节气
└── vm/
    ├── HolidayViewModel.kt
    ├── HolidayReportViewModel.kt
    ├── HolidayEditorViewModel.kt
    ├── HolidayDetailViewModel.kt
    ├── TagViewModel.kt
    ├── TagHolidayListViewModel.kt
    ├── JustMySocksViewModel.kt
    ├── CheckinViewModel.kt
    ├── WatchlistViewModel.kt           # TMDB 影视清单 + 搜索 + 热门
    ├── TmdbLoginViewModel.kt           # OAuth 流程
    ├── SyncViewModel.kt
    ├── AppShareViewModel.kt
    ├── SettingsViewModel.kt
    ├── AISettingsViewModel.kt
    ├── ProfileViewModel.kt
    └── MainViewModel.kt
```

## 导航

路由统一定义在 `Route` sealed class 中。每个路由声明其标题、图标以及在底部栏和/或抽屉中的显示位置。

| 路由 | 底部栏 | 抽屉 |
|---|---|---|
| `Holiday` | 是 | 是 |
| `AppShare` | 是 | 是 |
| `Watchlist` | 是 | 是 |
| `Checkin` | 是 | 是 |
| `JustMySocks` | 是 | 是 |
| `TagManager` | 否 | 是 |
| `Sync` | 否 | 是 |
| `Settings` | 否 | 是 |
| `TmdbLogin` | 否 | 否（全屏） |
| `ImageCrop` | 否 | 否（全屏） |

## 构建

```powershell
# Windows (PowerShell)
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
.\gradlew.bat installDebug

# 启动应用
adb shell am start -n com.morningzeng.ktools/.MainActivity
```

### 构建配置

| 属性 | 值 |
|---|---|
| compileSdk | 37 |
| minSdk | 26（Android 8.0） |
| targetSdk | 37 |
| JVM 目标 | 17 |
| 版本目录 | `gradle/libs.versions.toml` |
| 注解处理 | KSP（Room, Moshi, Hilt） |

### 主要依赖

| 组件 | 库 | 版本 |
|---|---|---|
| 依赖注入 | Dagger Hilt | 2.60.1 |
| 网络 | Retrofit 2 + Moshi | 3.0.0 / 1.15.2 |
| 数据库 | Room + SQLCipher | 2.8.4 / 4.17.0 |
| 加密 | AndroidX Security Crypto | 1.1.0 |
| 存储 | DataStore Preferences | 1.2.1 |
| Compose BOM | androidx.compose | 2026.06.01 |
| 导航 | Navigation Compose | 2.9.8 |
| 图表 | Vico | 3.2.3 |
| 图片 | Coil 3 + Image Cropper | 3.5.0 / 4.7.0 |
| 后台 | WorkManager | 2.11.2 |
| 农历 | 6tail/lunar | 1.7.7 |

## 测试

- **单元测试**（`app/src/test/`）：ViewModel、Repository、DTO、日历工具和服务测试。框架：MockK + Coroutines Test。
- **仪器化测试**（`app/src/androidTest/`）：HolidayDAO 数据库测试。

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat connectedDebugAndroidTest
```

## 国际化（i18n）

- 用户可见字符串定义在 `res/values/strings.xml`（中文）。
- 英文翻译位于 `res/values-en/strings.xml`。
- TMDB API 语言偏好存储在 DataStore（`Constants.Tmdb.languageKey`）中，默认 `zh-CN`，回退 `en-US`。

## 开发规范

- **禁止魔法值**：所有有业务含义的字面量必须通过常量、枚举或配置对象命名。
- **显式数据契约**：跨层数据通过 DTO、实体或密封类建模，禁止使用裸 Map 或未命名元组。
- **层级分离**：UI 层不得直接访问 DAO 或 Retrofit，所有数据访问必须通过 `ViewModel → Repository`。
- **依赖版本**：统一在 `gradle/libs.versions.toml` 管理。
- **路由单一真相源**：所有路由定义在 `ui/navigation/Route.kt`。
- **文件大小**：目标不超过 500 行，超过 300 行时优先考虑拆分。
- **换行符**：所有源文件使用 CRLF。

## 权限

| 权限 | 用途 |
|---|---|
| `QUERY_ALL_PACKAGES` | 枚举已安装应用（应用分享） |
| `PACKAGE_USAGE_STATS` | 应用使用统计 |
| `INTERNET` / `ACCESS_NETWORK_STATE` | TMDB、JustMySocks、签到 API |
| `ACCESS_WIFI_STATE` / `CHANGE_WIFI_MULTICAST_STATE` | WiFi 局域网同步（NSD） |
| `BLUETOOTH_SCAN` / `BLUETOOTH_CONNECT` / `BLUETOOTH_ADVERTISE` | BLE 同步 |
| `POST_NOTIFICATIONS` | 节假日提醒通知 |
| `REQUEST_INSTALL_PACKAGES` | 通过 PackageInstaller 安装 APK |

## 开源协议

私有项目 — 保留所有权利。

## 作者

Morning Zeng
