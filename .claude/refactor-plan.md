# KTools 重构优化计划

## 📋 概述

基于项目当前状态分析，制定系统性重构优化计划，确保代码质量、可维护性和技术栈的现代化。

## 🎯 重构目标

1. **消除 Deprecated API**：迁移到最新稳定 API
2. **控制文件行数**：所有文件 ≤ 500 行，优先拆分超过 300 行的文件
3. **保持依赖版本一致**：依据 `libs.versions.toml` 中的版本编写代码
4. **遵循项目规范**：符合 `.claude/policy.md` 和 `.claude/rule.md` 的要求

---

## 📊 当前状态分析

### 依赖版本（依据 `libs.versions.toml`）

| 组件 | 版本 | 备注 |
|------|------|------|
| Kotlin | 2.1.10 | |
| Compose BOM | 2026.05.01 | |
| Navigation Compose | 2.9.3 | |
| Room | 2.7.2 | |
| Hilt | 2.58 | |
| Retrofit | 2.11.0 | |
| Moshi | 1.15.1 | |
| Coil | 3.2.0 | |
| Vico | 2.0.1 | |
| WorkManager | 2.10.1 | |

### 文件行数统计（超过 300 行）

**🔴 超过 500 行（优先拆分）：**

| 文件 | 行数 | 拆分建议 |
|------|------|----------|
| DataSelectionContent.kt | 538 | 拆分为独立的子组件 |
| HolidayViewModel.kt | 528 | 提取业务逻辑到 UseCase 或拆分 State 管理 |
| CommonComponents.kt | 518 | 按功能域拆分为多个组件文件 |
| AIServiceEditDialog.kt | 506 | 拆分为多个子组件 |
| SettingsView.kt | 501 | 按设置类别拆分卡片组件 |

**🟡 超过 300 行（修改时优先拆分）：**

- TagManagerView.kt (482)
- AISettingsCard.kt (482)
- TagHolidayListView.kt (478)
- ThemeSettingsCard.kt (473)
- JustMySocksView.kt (473)
- HolidayEditorView.kt (470)
- BatchTagSheet.kt (428)
- SyncView.kt (383)
- AppShareViewModel.kt (379)
- BtHelper.kt (375)
- PreferencesRepository.kt (370)
- HolidayView.kt (343)
- AppShareView.kt (341)
- HolidayDescriptionBuilder.kt (338)
- DataSyncService.kt (338)
- SyncDataSheet.kt (328)
- SettingsViewModel.kt (324)
- HolidayReminderWorker.kt (323)
- AISettingsViewModel.kt (314)
- HolidayFilterComponents.kt (313)
- AppTransferManager.kt (310)
- AppListContent.kt (302)
- TagHolidayListViewModel.kt (300)

### Deprecated API 使用情况

| 文件 | 行号 | Deprecated API | 替代方案 |
|------|------|----------------|----------|
| UsageStatsPermissionHelper.kt | 37 | `checkOpNoThrow` | `unsafeCheckOpNoThrow` (API 29+) |
| AppScannerService.kt | 60, 96 | `PackageManager.GET_META_DATA` | 使用 `PackageManager.ApplicationInfoFlags` |
| BleAddressResolver.kt | 144 | `getParcelableExtra(key)` | `getParcelableExtra(key, clazz)` (API 33+) |
| BtHelper.kt | 128, 246 | `getParcelableExtra(key)` | `getParcelableExtra(key, clazz)` (API 33+) |
| NsdHelper.kt | 149 | `resolveService` | 使用 `NsdManager.ResolveListener` 新 API |
| SwipeItem.kt | 74 | 待确认 | 待确认 |

---

## 🔄 重构计划

### 阶段 1：Deprecated API 迁移（优先级：高）

#### 1.1 UsageStatsPermissionHelper.kt

**当前问题：**
```kotlin
@Suppress("DEPRECATION")
appOps.checkOpNoThrow(...)
```

**迁移方案：**
- 项目 `minSdk = 26`，可以直接使用 `unsafeCheckOpNoThrow`
- 移除 `Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q` 的条件判断
- 因为 minSdk 26 已经 >= API 29 (Q)，所有设备都支持

**修改内容：**
```kotlin
fun hasPermission(context: Context): Boolean {
    val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
    val mode = appOps.unsafeCheckOpNoThrow(
        AppOpsManager.OPSTR_GET_USAGE_STATS,
        Process.myUid(),
        context.packageName
    )
    return mode == AppOpsManager.MODE_ALLOWED
}
```

#### 1.2 AppScannerService.kt

**当前问题：**
```kotlin
@Suppress("DEPRECATION")
val packages = pm.getInstalledApplications(PackageManager.GET_META_DATA)
```

**迁移方案：**
- 使用 `PackageManager.ApplicationInfoFlags.of(PackageManager.GET_META_DATA.toLong())`
- 适用于 API 33+ 的新 API

**修改内容：**
```kotlin
val packages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(PackageManager.GET_META_DATA.toLong()))
} else {
    @Suppress("DEPRECATION")
    pm.getInstalledApplications(PackageManager.GET_META_DATA)
}
```

#### 1.3 BleAddressResolver.kt 和 BtHelper.kt

**当前问题：**
```kotlin
@Suppress("DEPRECATION")
intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
```

**迁移方案：**
- 已经有 API 33+ 的条件判断，保持现有逻辑
- 确保 `@Suppress("DEPRECATION")` 注解正确应用

**验证：**
- 检查现有的 `if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)` 逻辑是否正确
- 确保两个分支都有正确的实现

#### 1.4 NsdHelper.kt

**当前问题：**
```kotlin
@Suppress("DEPRECATION")
nsdManager.resolveService(serviceInfo, object : NsdManager.ResolveListener { ... })
```

**迁移方案：**
- 检查 Android 官方文档，确认 `resolveService` 的替代 API
- 如果没有直接替代，保持现有实现并添加说明注释

---

### 阶段 2：大文件拆分（优先级：高）

#### 2.1 HolidayViewModel.kt (528 行)

**拆分策略：**
1. **提取 UseCase 类**
   - `HolidayUseCase`：处理节假日业务逻辑
   - `TagUseCase`：处理标签业务逻辑
   - `RepeatRuleUseCase`：处理重复规则逻辑

2. **拆分 State 管理**
   - `HolidayListState`：列表状态
   - `HolidayEditorState`：编辑器状态
   - `HolidayFilterState`：筛选状态

**新文件结构：**
```
vm/
├── HolidayViewModel.kt (精简到 ~200 行)
├── usecase/
│   ├── HolidayUseCase.kt
│   ├── TagUseCase.kt
│   └── RepeatRuleUseCase.kt
└── state/
    ├── HolidayListState.kt
    ├── HolidayEditorState.kt
    └── HolidayFilterState.kt
```

#### 2.2 CommonComponents.kt (518 行)

**拆分策略：**
按功能域拆分为多个组件文件：

1. **CardComponents.kt**：卡片相关组件
2. **DialogComponents.kt**：对话框相关组件
3. **InputComponents.kt**：输入相关组件
4. **LayoutComponents.kt**：布局相关组件
5. **LoadingComponents.kt**：加载状态组件

**新文件结构：**
```
ui/compose/
├── CommonComponents.kt (保留通用基础组件，~150 行)
├── CardComponents.kt
├── DialogComponents.kt
├── InputComponents.kt
├── LayoutComponents.kt
└── LoadingComponents.kt
```

#### 2.3 DataSelectionContent.kt (538 行)

**拆分策略：**
拆分为独立的子组件：

1. **DataTypeSelector.kt**：数据类型选择器
2. **DataPreviewList.kt**：数据预览列表
3. **DataFilterBar.kt**：数据筛选栏
4. **DataSelectionHeader.kt**：选择头部

**新文件结构：**
```
ui/compose/sync/
├── DataSelectionContent.kt (主组件，~150 行)
├── DataTypeSelector.kt
├── DataPreviewList.kt
├── DataFilterBar.kt
└── DataSelectionHeader.kt
```

#### 2.4 AIServiceEditDialog.kt (506 行)

**拆分策略：**
拆分为多个子组件：

1. **AIServiceForm.kt**：服务配置表单
2. **AIServiceTestSection.kt**：测试连接区域
3. **AIServiceModelSelector.kt**：模型选择器
4. **AIServiceApiKeyInput.kt**：API Key 输入

**新文件结构：**
```
ui/view/settings/
├── AIServiceEditDialog.kt (主对话框，~150 行)
├── ai/
│   ├── AIServiceForm.kt
│   ├── AIServiceTestSection.kt
│   ├── AIServiceModelSelector.kt
│   └── AIServiceApiKeyInput.kt
```

#### 2.5 SettingsView.kt (501 行)

**拆分策略：**
按设置类别拆分卡片组件（已有部分拆分）：

1. 确认现有卡片组件是否完整
2. 将剩余逻辑提取到独立卡片
3. SettingsView 仅作为容器

**新文件结构：**
```
ui/view/settings/
├── SettingsView.kt (主视图，~100 行)
├── ThemeSettingsCard.kt (已有)
├── NotificationSettingsCard.kt (已有)
├── AISettingsCard.kt (已有)
├── AboutCard.kt (已有)
├── DataManagementCard.kt (新增)
└── SyncSettingsCard.kt (新增)
```

---

### 阶段 3：中型文件优化（优先级：中）

**原则：** 在修改时顺带拆分，不单独进行。

#### 3.1 超过 400 行的文件

- TagManagerView.kt (482)
- AISettingsCard.kt (482)
- TagHolidayListView.kt (478)
- ThemeSettingsCard.kt (473)
- JustMySocksView.kt (473)
- HolidayEditorView.kt (470)
- BatchTagSheet.kt (428)

**拆分策略：**
- 提取子组件到独立文件
- 提取业务逻辑到 ViewModel 或 UseCase
- 保持主文件作为容器

#### 3.2 超过 300 行的文件

- SyncView.kt (383)
- AppShareViewModel.kt (379)
- BtHelper.kt (375)
- PreferencesRepository.kt (370)
- HolidayView.kt (343)
- AppShareView.kt (341)
- 等 17 个文件

**拆分策略：**
- 在修改相关功能时顺带拆分
- 优先提取可复用组件
- 保持单一职责原则

---

### 阶段 4：代码质量提升（优先级：中）

#### 4.1 魔法值消除

**检查范围：**
- 硬编码的数字、字符串
- 未命名的常量
- 散落的配置值

**处理方式：**
- 提取到 `Constants` 对象
- 使用枚举替代状态码
- 使用配置对象管理配置值

#### 4.2 硬编码消除

**检查范围：**
- 硬编码的业务规则
- 硬编码的环境配置
- 硬编码的第三方协议

**处理方式：**
- 提取到配置文件
- 使用 BuildConfig 管理环境变量
- 使用常量类管理协议字段

#### 4.3 类型安全提升

**检查范围：**
- 裸参数传递
- 未命名的 Map/List
- 临时字典

**处理方式：**
- 定义 DTO/Value Object
- 使用密封类替代类型判断
- 使用泛型提升复用性

---

## 📁 新增文件清单

### UseCase 层

```
service/usecase/
├── HolidayUseCase.kt
├── TagUseCase.kt
├── RepeatRuleUseCase.kt
├── JustMySocksUseCase.kt
└── SyncUseCase.kt
```

### State 层

```
vm/state/
├── HolidayListState.kt
├── HolidayEditorState.kt
├── HolidayFilterState.kt
├── TagManagerState.kt
└── SyncState.kt
```

### UI 组件层

```
ui/compose/
├── CardComponents.kt
├── DialogComponents.kt
├── InputComponents.kt
├── LayoutComponents.kt
├── LoadingComponents.kt
└── sync/
    ├── DataTypeSelector.kt
    ├── DataPreviewList.kt
    ├── DataFilterBar.kt
    └── DataSelectionHeader.kt

ui/view/settings/
├── ai/
│   ├── AIServiceForm.kt
│   ├── AIServiceTestSection.kt
│   ├── AIServiceModelSelector.kt
│   └── AIServiceApiKeyInput.kt
├── DataManagementCard.kt
└── SyncSettingsCard.kt
```

---

## 🔧 实施步骤

### 步骤 1：准备工作

1. ✅ 创建重构计划文档
2. ✅ 创建功能分支 `refactor/code-quality-improvement`
3. ⬜ 确保所有测试通过
4. ⬜ 备份当前代码状态

### 步骤 2：Deprecated API 迁移

1. ✅ 迁移 UsageStatsPermissionHelper.kt
2. ✅ 迁移 AppScannerService.kt
3. ✅ 验证 BleAddressResolver.kt 和 BtHelper.kt
4. ✅ 检查 NsdHelper.kt
5. ⬜ 运行测试验证

### 步骤 3：大文件拆分（按优先级）

1. ✅ 拆分 HolidayViewModel.kt
2. ✅ 拆分 CommonComponents.kt
3. ✅ 拆分 DataSelectionContent.kt
4. ✅ 拆分 AIServiceEditDialog.kt
5. ✅ 拆分 SettingsView.kt
6. ⬜ 运行测试验证

### 步骤 4：中型文件优化

1. ⬜ 在修改时顺带拆分超过 400 行的文件
2. ⬜ 在修改时顺带拆分超过 300 行的文件
3. ⬜ 持续运行测试验证

### 步骤 5：代码质量提升

1. ⬜ 消除魔法值
2. ⬜ 消除硬编码
3. ⬜ 提升类型安全
4. ⬜ 最终测试验证

### 步骤 6：收尾工作

1. ⬜ 代码审查
2. ⬜ 更新文档
3. ⬜ 合并到主分支
4. ⬜ 删除功能分支

---

## ✅ 验证清单

### 功能验证

- [ ] 所有现有功能正常工作
- [ ] 所有测试通过
- [ ] 无编译错误和警告
- [ ] 无运行时崩溃

### 代码质量验证

- [ ] 所有文件 ≤ 500 行
- [ ] 无 Deprecated API 使用（除必要的兼容代码）
- [ ] 无魔法值
- [ ] 无硬编码
- [ ] 类型安全

### 架构验证

- [ ] 符合 feature-first 原则
- [ ] 单向依赖
- [ ] 单一职责
- [ ] 低耦合高内聚

---

## 📝 注意事项

### 1. 版本依赖

- 所有代码必须依据 `libs.versions.toml` 中的版本编写
- 新增依赖必须通过 version catalog 引用
- 禁止在 build.gradle.kts 中硬编码版本号

### 2. 兼容性考虑

- `minSdk = 26`，可以使用 API 26+ 的特性
- 对于 API 33+ 的新 API，需要提供向下兼容方案
- 使用 `@Suppress("DEPRECATION")` 时必须添加说明注释

### 3. 测试策略

- 每个阶段完成后运行完整测试
- 重构过程中保持测试覆盖率
- 新增代码必须有对应测试

### 4. 文档更新

- 重构完成后更新 `.claude/system.md`
- 记录新的文件结构和职责划分
- 更新已知风险列表

---

## 📅 时间估算

| 阶段 | 预估时间 | 优先级 |
|------|----------|--------|
| 阶段 1：Deprecated API 迁移 | 2-3 小时 | 高 |
| 阶段 2：大文件拆分 | 4-6 小时 | 高 |
| 阶段 3：中型文件优化 | 持续进行 | 中 |
| 阶段 4：代码质量提升 | 3-4 小时 | 中 |
| 阶段 5：验证和收尾 | 2-3 小时 | 高 |

**总计：** 约 11-16 小时

---

## 🎯 成功标准

1. ✅ 所有 Deprecated API 已迁移或正确处理
2. ✅ 所有文件行数 ≤ 500 行
3. ✅ 所有测试通过
4. ✅ 代码质量显著提升
5. ✅ 架构清晰，易于维护
6. ✅ 符合项目所有规范要求

---

**计划制定时间：** 2026-06-11
**计划制定者：** Claude Code Assistant
**最后更新：** 2026-06-11
