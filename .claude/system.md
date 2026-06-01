# KTools 系统架构

## 项目概述

KTools 是一个个人工具类 Android 应用，采用单 Activity + Jetpack Compose 架构。包名 `com.morningzeng.ktools`，作者 Morning Zeng。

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
- **导航**: Navigation Compose + 侧边抽屉（DrawerNavigationEnum 定义路由）
- **DI**: Dagger Hilt（单例作用域，ProvideModule 提供所有依赖）
- **网络**: Retrofit2 + Moshi + OkHttp
- **持久化**: Room（SQLCipher 加密）+ DataStore Preferences + EncryptedSharedPreferences
- **构建**: Gradle Kotlin DSL + Version Catalog（libs.versions.toml）
- **SDK**: compileSdk 35, minSdk 26, targetSdk 35, JVM 11

## 模块结构

单模块项目，所有代码在 `:app` 下。

```
app/src/main/java/com/morningzeng/
├── AppApplication.kt          # Hilt Application 入口
├── ktools/
│   ├── MainActivity.kt        # 唯一 Activity，承载 Compose + 抽屉导航
│   ├── config/                # DatabaseConfig（Room+SQLCipher）、KeyStoreManager（加密存储）、DataStoreViewModel
│   ├── dao/                   # HolidayDAO（Room DAO）
│   ├── di/                    # ProvideModule（Hilt @Module）、annotations/JustMySocksRetrofit
│   ├── enums/                 # CalendarType、HolidayType、DrawerNavigationEnum、DragAnchors、LoadState
│   ├── model/                 # Constants、dto/、entity/、seal/
│   ├── service/               # retrofit/JustMySocksService（Retrofit 接口）
│   ├── ui/compose/            # DraggableFloatingButton、LinearProgressIndicatorT（自定义组件）
│   ├── ui/navigation/         # AppNavGraph（导航图）
│   ├── ui/theme/              # Color、Theme、Type
│   ├── ui/view/               # HolidayView、JustMySocksView、SettingsView 及其 EditorView
│   ├── utils/                 # ChineseCalendar（农历）、HumanUtils、MoshiUtils、NumberUtils
│   └── vm/                    # MainViewModel、HolidayViewModel、JustMySocksViewModel
```

## 功能模块

### 1. Holiday（节假日/事件追踪）
- 创建、编辑、删除节假日/事件（生日、节日、忌日、订阅续费等）
- 支持公历和农历，`ChineseCalendar` 实现完整的农历互转
- 计算距下次发生的天数并排序
- 数据存储：Room + SQLCipher 加密（数据库名 `k_tools`），密钥通过 `KeyStoreManager` 存入 EncryptedSharedPreferences
- UI：滑动揭示编辑/删除、可拖拽 FAB

### 2. Just My Socks（流量监控）
- 对接 JustMySocks API（`members/getbwcounter.php`）显示带宽使用情况
- 进度条显示百分比、总量、已用量、重置日倒计时
- 配置存于 DataStore Preferences（host、serviceId、subscriptionId）
- 使用 `@JustMySocksRetrofit` 限定符注入专用 Retrofit 实例

### 3. Settings（占位）
- 当前仅显示"设置页面"文本，无实际功能

## 关键依赖

| 组件 | 库 | 版本 |
|------|-----|------|
| DI | Dagger Hilt | 2.51.1 |
| 网络 | Retrofit2 + Moshi | 2.11.0 / 1.15.1 |
| 数据库 | Room + SQLCipher | 2.7.2 / 4.5.4 |
| 加密 | AndroidX Security Crypto | 1.1.0 |
| 存储 | DataStore Preferences | 1.1.7 |
| Compose | BOM | 2025.07.00 |
| 导航 | Navigation Compose | 2.9.3 |

## 数据流

```
View (Compose) → ViewModel → Repository/DAO → Room (SQLCipher)
                                   ↓
                            Retrofit Service → JustMySocks API
```

ViewModel 通过 Hilt `@HiltViewModel` 注入，持有 DAO 和 DataStore 引用。View 层通过 `viewModel()` 或 `hiltViewModel()` 获取。

## 构建与运行

- `./gradlew assembleDebug` 构建调试包
- `connect.sh <port>` 通过 ADB 连接远程设备（192.168.137.217）
- Release 构建未开启混淆（`isMinifyEnabled = false`）
- ProGuard 规则文件为默认模板，无自定义规则

## 已知风险

- 测试覆盖率极低：仅有脚手架生成的示例测试，无有意义的单元测试或集成测试
- Release 未启用混淆和代码收缩
- `service/impl/` 和 `support/` 目录为空，可能为预留但未实现
- Settings 功能为占位，未实现
- HolidayEditorView.kt 文件较大（357 行），接近 300 行拆分阈值
- 部分硬编码中文字符串存在（如 "编辑节日"、"名称" 等）