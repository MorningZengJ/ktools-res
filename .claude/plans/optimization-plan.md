# KTools 项目优化执行计划

## 总览

本计划分为 6 个阶段，按优先级和依赖关系排序。每个阶段可独立执行，阶段内部按模块分批推进。

---

## 阶段一：硬编码中文字符串 → 字符串资源（高优先级）

### 目标
消除所有用户可见的硬编码中文字符串，统一使用 `@StringRes` 资源 ID，实现国际化就绪。

### 现有最佳实践（遵循模式）
- `AIService.testConnection` → `AITestState.Error(R.string.xxx, args)` ✅
- `HolidayViewModel` → `UiMessage.Resource(R.string.xxx)` ✅

### 1.1 修改 Sealed Class 错误类型（3 个文件）

**`model/seal/SyncState.kt`**
- `Error(val message: String)` → `Error(@StringRes val messageRes: Int, val args: List<Any> = emptyList())`

**`model/seal/AppTransferState.kt`**
- `Error(val message: String)` → `Error(@StringRes val messageRes: Int, val args: List<Any> = emptyList())`

**`vm/ProfileViewModel.kt`**
- `SaveResult.Error(val message: String)` → `SaveResult.Error(@StringRes val messageRes: Int, val args: List<Any> = emptyList())`

### 1.2 添加字符串资源（2 个文件）

**`res/values/strings.xml`** — 新增约 40 条字符串资源：
- 同步相关：`sync_error_discovery_failed`、`sync_error_connection_failed`、`sync_error_disconnected`、`sync_error_send_failed`、`sync_error_receive_failed`、`sync_error_merge_failed`、`sync_error_no_data` 等
- 传输相关：`transfer_error_discovery_failed`、`transfer_error_send_failed`、`transfer_error_receive_failed` 等
- 协议相关：`protocol_error_header_incomplete`、`protocol_error_magic_mismatch`、`protocol_error_unsupported_version`、`protocol_error_invalid_payload_length`、`protocol_error_payload_incomplete` 等
- 蓝牙相关：`bt_error_adapter_unavailable`、`bt_error_bluetooth_off`、`bt_error_permission_missing`、`bt_error_discovery_failed`、`bt_error_pairing_failed`、`bt_error_connection_timeout`、`bt_error_address_resolve_failed` 等
- 头像相关：`profile_error_decode_avatar`、`profile_error_save_avatar`、`profile_error_delete_avatar`
- 工具类：`duration_hours_minutes`、`duration_minutes`、`duration_less_than_minute`、`time_day_format`（已有部分）
- AIService：`ai_error_invalid_key`、`ai_error_rate_limited`、`ai_error_service_return`、`ai_error_empty_body`（已有部分，fetchModels 补齐）
- 数据服务：`error_unsupported_sync_version`、`error_unsupported_backup_version`

**`res/values-en/strings.xml`** — 同步新增英文翻译

### 1.3 修改 Service 层调用点（~15 个文件）

按文件逐一修改，将硬编码中文替换为 `R.string.xxx` 引用：

| 文件 | 改动类型 |
|------|----------|
| `service/AIService.kt` (fetchModels) | RuntimeException → 返回带 @StringRes 的状态 |
| `service/sync/SyncManager.kt` | SyncState.Error 改用 @StringRes |
| `service/AppTransferManager.kt` | AppTransferState.Error 改用 @StringRes |
| `service/sync/SyncProtocol.kt` | IOException/IllegalStateException 消息改用英文常量或 @StringRes |
| `service/transfer/AppTransferConnection.kt` | 同上 |
| `service/DataSyncService.kt` | IllegalStateException 消息改用 @StringRes |
| `service/DataImportService.kt` | Result.failure 消息改用 @StringRes |
| `service/sync/bluetooth/BtHelper.kt` | 用户可见字符串改用 @StringRes |
| `service/sync/bluetooth/BtTransport.kt` | IOException 消息改用 @StringRes |
| `service/sync/bluetooth/BleScanner.kt` | IllegalStateException 消息改用 @StringRes |
| `service/sync/bluetooth/BleAddressResolver.kt` | Exception 消息改用英文常量 |
| `service/sync/wifi/WifiLanTransport.kt` | IllegalArgumentException 消息改用英文常量 |
| `vm/ProfileViewModel.kt` | SaveResult.Error 改用 @StringRes |
| `utils/HumanUtils.kt` | `formatDuration()` 无参版本迁移或删除；`timeHumanReadable()` 改用资源 |

### 1.4 处理策略分层

| 字符串类型 | 处理方式 |
|-----------|----------|
| 用户可见的错误状态（Sealed Class Error） | 改为 `@StringRes` + args |
| 异常消息（IOException/IllegalStateException） | 改为英文技术消息（开发者可见），用户可见部分通过 Sealed Class 传递 @StringRes |
| Log 消息 | 保持中文或改为英文（低优先级，不影响用户） |
| 日历工具类（Lunar.kt 中文数字/月份名） | 保留（文化固有数据），require 消息改英文 |
| 数据库迁移数据（DatabaseConfig.kt） | 保留（历史数据，已有注释警告） |

### 1.5 UI 层适配
- 检查所有消费 `SyncState.Error`、`AppTransferState.Error`、`SaveResult.Error` 的 Composable
- 将 `state.message` 改为 `context.getString(state.messageRes, ...state.args)`

---

## 阶段二：补充英文翻译（高优先级，工作量小）

### 目标
补齐 `values-en/strings.xml` 中缺失的 23 条翻译。

### 2.1 新增英文翻译条目

| 中文 key | 缺失原因 |
|----------|----------|
| `batch_tag_*`（8 条） | 批次标签系统新增 |
| `theme_preset_*`（6 条） | 主题预设新增 |
| `settings_custom_color*`、`settings_glass_effect*`、`settings_theme_preset*`（5 条） | 主题自定义新增 |
| `cd_tag_associate_selected`、`tag_type_selector_label`（2 条） | 其他新增 |
| 阶段一新增的约 40 条 | 同步翻译 |

---

## 阶段三：消除 SyncManager / AppTransferManager 重复（中优先级）

### 目标
消除 ~240 行重复的传输生命周期管理代码，降低维护成本。

### 3.1 提取 `ProtocolIO` 工具类

**新建** `service/sync/ProtocolIO.kt`

```kotlin
object ProtocolIO {
    val MAGIC = byteArrayOf('K'.code.toByte(), 'T'.code.toByte(), 'S'.code.toByte(), 'Y'.code.toByte())
    const val PROTOCOL_VERSION: Byte = 1

    fun readFully(input: InputStream, buffer: ByteArray): Int { ... }
    fun validateMagic(header: ByteArray) { ... }
    fun readHeaderVersion(header: ByteArray): Byte { ... }
    fun readPayloadLength(header: ByteArray, offset: Int): Int { ... }
}
```

**修改** `SyncProtocol.kt` 和 `AppTransferConnection.kt`：
- 删除各自的 `readFully`、MAGIC 常量、魔数校验逻辑
- 委托给 `ProtocolIO`

### 3.2 提取 `ConnectionLifecycleManager` 基类

**新建** `service/common/ConnectionLifecycleManager.kt`

```kotlin
abstract class ConnectionLifecycleManager<S>(
    protected val wifiLanTransport: WifiLanTransport,
    protected val btTransport: BtTransport,
    protected val bleAdvertiser: BleAdvertiser
) {
    protected val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    protected val _discoveredDevices = MutableStateFlow<List<SyncDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<SyncDevice>> = _discoveredDevices.asStateFlow()

    private var discoveryJob: Job? = null
    protected var listenJob: Job? = null

    protected fun getTransport(type: SyncTransportType): SyncTransport { ... }
    protected fun startDiscovery(type: SyncTransportType, onError: (Int) -> S, discoveringState: S, idleState: S) { ... }
    protected fun stopDiscovery(isDiscovering: (S) -> Boolean, idleState: S) { ... }
    protected suspend fun acceptWithBle(type: SyncTransportType): Pair<SyncDevice, SyncConnection> { ... }
    protected fun closeTransports() { ... }
}
```

**修改** `SyncManager.kt` 和 `AppTransferManager.kt`：
- 继承 `ConnectionLifecycleManager`
- 删除重复的 `scope`、`_discoveredDevices`、`discoveryJob`、`listenJob`、`getTransport()`、`startDiscovery()`、`stopDiscovery()`、BLE 广播逻辑
- 保留各自特有的发送/接收/合并逻辑

### 3.3 修复 CoroutineScope 泄漏

在 `ConnectionLifecycleManager` 中：
- 添加 `fun destroy()` 方法取消 scope
- 或注入 `@ApplicationScoped` 的 `CoroutineScope`（通过 Hilt）

### 3.4 提取共享常量

**新建** `service/common/BleConstants.kt`
- `BLE_ADVERTISE_READY_DELAY_MS = 500L`（当前在 SyncManager 和 AppTransferManager 各定义一次）
- `BUFFER_SIZE = 8192`（当前在 AppTransferConnection 和 Constants 各定义一次）

---

## 阶段四：HolidayViewModel 拆分（中优先级）

### 目标
将 597 行的 HolidayViewModel 拆分为 ≤200 行的主 ViewModel + 若干 Manager。

### 4.1 让 HolidayViewModel 委托给 HolidaySelectionManager

`vm/helper/HolidaySelectionManager.kt`（151 行）已存在但未被使用。HolidayViewModel 中有其完整重复实现。

**修改** `HolidayViewModel.kt`：
- 删除 `_selectedIds`、`toggleSelection()`、`selectAll()`、`clearSelection()`、`deleteSelected()`、`loadBatchTagItems()`、`applyBatchTagChange()` 的本地实现
- 注入并委托给 `HolidaySelectionManager`
- 预计减少 ~130 行

### 4.2 提取 `HolidaySearchFilter`

**新建** `vm/helper/HolidaySearchFilter.kt`（~80 行）

职责：
- `_searchQuery` StateFlow
- `_selectedTagIds` StateFlow
- `updateSearchQuery()`、`clearSearch()`
- `toggleTag()`、`clearTagFilter()`
- `isSearching`、`isFiltering` 派生 Flow
- `filterHolidays(allHolidays, ...)` → `displayHolidays`

### 4.3 提取 `HolidayDataLoader`

**新建** `vm/helper/HolidayDataLoader.kt`（~100 行）

职责：
- `getHolidays()` — 并行加载标签和节假日
- `loadHolidayTagsMap()` — 构建 holiday-to-tags 映射
- `refresh()`、`triggerRefresh()`
- `getHoliday()` — 加载单个节假日

### 4.4 移除 Calendar Delegation 包装

`getDescriptionPair()`、`getNotificationEmoji()`、`getTopBarTitleData()`、`calculateDistance()`、`toDateString()`、`toSolarAndLunarString()` 等方法是对 `CalendarService` 的纯透传。

**方案**：在 UI 层直接注入 `CalendarService`，删除 ViewModel 中的包装方法。或保留为 `internal` 便捷方法但标注 `@Deprecated`。

### 4.5 预期结果

| 文件 | 行数变化 |
|------|----------|
| `HolidayViewModel.kt` | 597 → ~200 |
| `HolidaySelectionManager.kt` | 151 → 151（已有） |
| `HolidaySearchFilter.kt` | 0 → ~80（新建） |
| `HolidayDataLoader.kt` | 0 → ~100（新建） |

---

## 阶段五：Theme.kt 数据驱动化 + CommonComponents 拆分（低优先级）

### 5.1 Theme.kt 数据驱动化

**修改** `enums/ThemePreset.kt`：
- 在枚举中增加 `lightNeutral: LightThemeColors` 和 `darkNeutral: DarkThemeColors` 属性
- 将 `Color.kt` 中 66 个独立的中性色常量移入各枚举项

**修改** `ui/theme/Theme.kt`：
- `buildLightScheme()` 从 6 分支 `when` → 单行 `buildLightSchemeFromPreset(preset, preset.lightNeutral)`
- `buildDarkScheme()` 同理
- 预计减少 ~100 行

### 5.2 CommonComponents.kt 拆分

**拆分为 3 个文件**：
- `ui/compose/CardComponents.kt` — `AppCard`、`EditorCard`、`DataActionCard`
- `ui/compose/InputComponents.kt` — `AppTextField`、`EditorSaveButton`、`ActionCardButton`
- `ui/compose/InfoComponents.kt` — `InfoRow`

进一步优化：统一 `AppCard` 和 `EditorCard` 的重复结构（玻璃效果、阴影、图标盒子）。

---

## 阶段六：测试补全（高优先级，持续进行）

### 6.1 测试基础设施

**新建** `test/util/TestCoroutineRule.kt` — 共享的协程测试规则（当前每个测试文件各自管理 `Dispatchers.setMain`）

### 6.2 优先补测试的模块（按风险排序）

| 优先级 | 模块 | 文件 | 预计测试行数 |
|--------|------|------|-------------|
| P0 | TagViewModel | `vm/TagViewModel.kt` (261行) | ~200 |
| P0 | JustMySocksViewModel | `vm/JustMySocksViewModel.kt` (189行) | ~150 |
| P0 | HumanUtils | `utils/HumanUtils.kt` | ~100 |
| P1 | SettingsViewModel | `vm/SettingsViewModel.kt` (323行) | ~200 |
| P1 | AISettingsViewModel | `vm/AISettingsViewModel.kt` (314行) | ~200 |
| P1 | ProfileViewModel | `vm/ProfileViewModel.kt` (219行) | ~150 |
| P1 | DataSyncService | `service/DataSyncService.kt` | ~150 |
| P1 | DataImportService | `service/DataImportService.kt` | ~100 |
| P2 | SyncProtocol | `service/sync/SyncProtocol.kt` | ~100 |
| P2 | AppTransferConnection | `service/transfer/AppTransferConnection.kt` | ~100 |
| P2 | DatabaseConfig 迁移 | `config/DatabaseConfig.kt` | ~100 |
| P3 | SyncManager | `service/sync/SyncManager.kt` | ~200 |
| P3 | AppTransferManager | `service/AppTransferManager.kt` | ~200 |
| P3 | HolidayReminderWorker | `vm/HolidayReminderWorker.kt` (323行) | ~150 |

### 6.3 测试模式

遵循现有模式：
- JUnit 4 + MockK + kotlinx-coroutines-test
- 反引号描述性命名（中文注释）
- Given/When/Then 注释分隔

---

## 阶段七：杂项清理（低优先级）

### 7.1 删除空目录
- `service/export/`
- `service/holiday/`

### 7.2 魔法值常量化
- `HumanUtils.kt` — 字节大小常量提取到 `Constants` 或 `companion object`
- `ProvideModule.kt` — 超时值 `15`、`10` 秒 → 命名常量
- `SyncProtocol.kt` — `MAX_PAYLOAD_SIZE = 10 * 1024 * 1024` → 命名常量
- `DatabaseConfig.kt` — 数据库名 `"k_tools"` → `Constants.Database.NAME`
- `ProvideModule.kt` — DataStore 名 `"k_tools_preference"` → `Constants.DataStore.NAME`

### 7.3 HolidayViewModel → ViewModel
- `HolidayViewModel` 当前继承 `AndroidViewModel`，其他 ViewModel 继承 `ViewModel`
- 检查是否可改为 `ViewModel`（如果 `application` 仅用于传递给父类）

---

## 执行顺序建议

```
阶段二（英文翻译）     ← 工作量最小，可立即完成
    ↓
阶段一（硬编码中文）   ← 影响面最广，阻塞国际化
    ↓
阶段四（VM 拆分）      ← 独立于阶段一，可并行
    ↓
阶段三（同步去重）     ← 独立于阶段一，可并行
    ↓
阶段五（Theme + 组件） ← 独立，可并行
    ↓
阶段六（测试）         ← 持续进行，每个阶段完成后补对应测试
    ↓
阶段七（杂项）         ← 穿插进行
```

## 风险与注意事项

1. **阶段一改动面广**（~15 个文件 + 2 个 strings.xml），建议分批提交：先改 Sealed Class → 再改 Service 层 → 最后改 UI 层
2. **阶段三的 ConnectionLifecycleManager** 需要仔细处理泛型状态类型，避免过度抽象
3. **阶段四的 VM 拆分** 需要同步更新 Composable 层的 `viewModel` 引用
4. **数据库迁移数据**（DatabaseConfig.kt 中的中文标签名）不做修改，已有注释警告
5. **Lunar.kt 中的中文数字/月份名** 是文化固有数据，保留不动
6. **Log 消息** 低优先级，可在后续迭代中逐步改为英文
