# 剩余可选任务详细计划

> 更新日期：2026-06-09
> 基于已完成的重构成果，制定剩余任务的详细执行方案

---

## 目录

1. [任务总览](#1-任务总览)
2. [Task A：SettingsViewModel 解耦 Compose 依赖](#2-task-asettingsviewmodel-解耦-compose-依赖)
3. [Task B：大文件拆分](#3-task-b大文件拆分)
4. [Task C：PreferencesRepository 样板消减](#4-task-cpreferencesrepository-样板消减)
5. [执行策略](#5-执行策略)

---

## 1. 任务总览

### 当前文件状态

| 文件 | 行数 | 状态 | 目标 |
|------|------|------|------|
| `AIServiceEditDialog.kt` | 801 | ❌ 超限 | ≤ 500 行 |
| `AISettingsCard.kt` | 628 | ❌ 超限 | ≤ 500 行 |
| `ThemeSettingsCard.kt` | 565 | ❌ 超限 | ≤ 500 行 |
| `HolidayEditorView.kt` | 470 | ⚠️ 接近超限 | ≤ 400 行 |
| `SettingsViewModel.kt` | 323 | ✅ 可接受 | 保持 |
| `PreferencesRepository.kt` | 370 | ✅ 可接受 | 减少样板 |

### 优先级排序

| 任务 | 优先级 | 预计耗时 | 风险 |
|------|--------|---------|------|
| Task B1: AIServiceEditDialog.kt 拆分 | P1 | 2-3 小时 | 低 |
| Task B2: AISettingsCard.kt 拆分 | P1 | 2-3 小时 | 低 |
| Task B3: ThemeSettingsCard.kt 拆分 | P1 | 1-2 小时 | 低 |
| Task B4: HolidayEditorView.kt 拆分 | P2 | 1-2 小时 | 低 |
| Task A: SettingsViewModel 解耦 | P2 | 3-4 小时 | 中 |
| Task C: PreferencesRepository 样板消减 | P2 | 2-3 小时 | 低 |

---

## 2. Task A：SettingsViewModel 解耦 Compose 依赖

### 问题描述

`SettingsViewModel.kt` 导入了 `androidx.compose.ui.graphics.Color`，直接操作 Compose UI 类型：
- 行5: `import androidx.compose.ui.graphics.Color`
- 行57-58: `private val _customColor = MutableStateFlow<Color?>(null)`
- 行157: `_customColor.value = color`

### 影响范围

| 文件 | 使用方式 |
|------|---------|
| `SettingsViewModel.kt` | 定义 `customColor: StateFlow<Color?>` |
| `SettingsView.kt` | `val customColor by settingsViewModel.customColor.collectAsState()` |
| `ThemeSettingsCard.kt` | 接收 `customColor: Color?` 参数 |
| `Theme.kt` | `customColor: Color? = null` 参数 |
| `PreferencesRepository.kt` | `color.toArgb()` 转换 |

### 执行方案

**方案：ViewModel 使用 Long（ARGB），UI 层转换**

1. **修改 SettingsViewModel.kt**：
   ```kotlin
   // 修改前
   private val _customColor = MutableStateFlow<Color?>(null)
   val customColor: StateFlow<Color?> = _customColor.asStateFlow()

   // 修改后
   private val _customColorArgb = MutableStateFlow<Long?>(null)
   val customColorArgb: StateFlow<Long?> = _customColorArgb.asStateFlow()
   ```

2. **修改 PreferencesRepository.kt**：
   ```kotlin
   // 修改前
   suspend fun setCustomColor(color: Color?) {
       dataStore.edit { preferences ->
           if (color != null) {
               preferences[Constants.Settings.customColorKey] = color.toArgb()
           } else {
               preferences.remove(Constants.Settings.customColorKey)
           }
       }
   }

   // 修改后
   suspend fun setCustomColorArgb(argb: Long?) {
       dataStore.edit { preferences ->
           if (argb != null) {
               preferences[Constants.Settings.customColorKey] = argb.toInt()
           } else {
               preferences.remove(Constants.Settings.customColorKey)
           }
       }
   }
   ```

3. **修改 UI 层**：
   ```kotlin
   // SettingsView.kt
   val customColorArgb by settingsViewModel.customColorArgb.collectAsState()
   val customColor = customColorArgb?.let { Color(it) }

   // ThemeSettingsCard.kt
   @Composable
   fun ThemeSettingsCard(
       customColorArgb: Long?,
       // ...
   ) {
       val customColor = customColorArgb?.let { Color(it) }
       // ...
   }
   ```

### 验收标准

- [ ] `SettingsViewModel.kt` 不再 import `androidx.compose.ui.graphics.Color`
- [ ] 编译通过
- [ ] 主题切换功能正常

---

## 3. Task B：大文件拆分

### Task B1: AIServiceEditDialog.kt 拆分（801 → ~400 行）

**当前结构**：
```
行1-110: imports + 主对话框容器
行111-240: ProviderSelector（服务商选择下拉）
行241-340: ApiKeyField（API Key 输入框）
行341-450: ModelField（模型选择）— 已拆分到 ai/ModelField.kt
行451-550: BaseUrlField（Base URL 输入框）
行551-700: TestConnectionSection（连接测试）— 已拆分到 ai/TestConnectionSection.kt
行701-801: DialogActions（对话框按钮）
```

**拆分方案**：
```
ui/view/settings/ai/
├── AIServiceEditDialog.kt       # 主对话框容器（~350行）
├── ProviderSelector.kt          # 服务商选择（~130行）— 新建
├── ServiceBasicConfig.kt        # ApiKeyField + BaseUrlField（~200行）— 新建
├── ModelField.kt                # 已有
└── TestConnectionSection.kt     # 已有
```

**执行步骤**：
1. 提取 `ProviderSelector` 到 `ui/view/settings/ai/ProviderSelector.kt`
2. 提取 `ApiKeyField` + `BaseUrlField` 到 `ui/view/settings/ai/ServiceBasicConfig.kt`
3. 主文件保留容器逻辑和 `DialogActions`

**验收标准**：
- [ ] 每个文件 < 300 行
- [ ] 编译通过
- [ ] AI 服务编辑功能正常

---

### Task B2: AISettingsCard.kt 拆分（628 → ~350 行）

**当前结构**：
```
行1-100: imports + 主卡片容器
行101-200: DraggableServiceList（可拖拽列表）— 已部分提取
行201-350: ServiceListItem（列表项）— 已拆分到 ai/ServiceListItem.kt
行351-450: TestStatusIndicator（测试状态指示器）
行451-550: AddServiceButton（添加服务按钮）
行551-628: ProviderDropdownItem + DropdownMenuGroupHeader — 已提取公共组件
```

**拆分方案**：
```
ui/view/settings/ai/
├── AISettingsCard.kt            # 主卡片容器（~350行）
├── DraggableServiceList.kt      # 可拖拽列表（~200行）— 新建
├── ServiceListItem.kt           # 已有
└── TestStatusIndicator.kt       # 测试状态指示器（~100行）— 新建
```

**执行步骤**：
1. 提取 `DraggableServiceList` 到 `ui/view/settings/ai/DraggableServiceList.kt`
2. 提取 `TestStatusIndicator` 到 `ui/view/settings/ai/TestStatusIndicator.kt`
3. 主文件保留容器逻辑和 `AddServiceButton`

**验收标准**：
- [ ] 每个文件 < 300 行
- [ ] 编译通过
- [ ] AI 设置卡片功能正常

---

### Task B3: ThemeSettingsCard.kt 拆分（565 → ~350 行）

**当前结构**：
```
行1-80: imports + 主卡片容器
行81-200: ThemeModeSection（主题模式选择）
行201-300: ThemePresetSection（预设主题选择）
行301-400: CustomColorSection（自定义颜色）— 包含 ThemePresetChip + CustomColorChip
行401-500: ColorPickerDialog（颜色选择器）— 已拆分到 theme/ColorPickerDialog.kt
行501-565: 其他辅助组件
```

**拆分方案**：
```
ui/view/settings/theme/
├── ThemeSettingsCard.kt         # 主卡片容器（~350行）
├── ThemeModeSection.kt          # 主题模式选择（~120行）— 新建
├── ThemePresetSection.kt        # 预设主题选择（~150行）— 新建
└── ColorPickerDialog.kt         # 已有
```

**执行步骤**：
1. 提取 `ThemeModeSection` 到 `ui/view/settings/theme/ThemeModeSection.kt`
2. 提取 `ThemePresetSection` + `CustomColorSection` 到 `ui/view/settings/theme/ThemePresetSection.kt`
3. 主文件保留容器逻辑

**验收标准**：
- [ ] 每个文件 < 300 行
- [ ] 编译通过
- [ ] 主题设置功能正常

---

### Task B4: HolidayEditorView.kt 拆分（470 → ~300 行）

**当前结构**：
```
行1-80: imports + 主视图容器
行81-180: 基本信息表单（名称、类型、日期）
行181-280: 重复规则配置（RepeatType 选择器）
行281-370: 标签选择区域
行371-470: 保存按钮 + 底部间距
```

**拆分方案**：
```
ui/view/holiday/editor/
├── HolidayEditorView.kt         # 主视图容器（~200行）
├── HolidayBasicInfoForm.kt      # 基本信息表单（~150行）— 新建
├── RecurrenceConfigSection.kt   # 重复规则配置（~150行）— 新建
└── TagSelectionSection.kt       # 标签选择（~100行）— 新建
```

**执行步骤**：
1. 提取 `HolidayBasicInfoForm` 到 `ui/view/holiday/editor/HolidayBasicInfoForm.kt`
2. 提取 `RecurrenceConfigSection` 到 `ui/view/holiday/editor/RecurrenceConfigSection.kt`
3. 提取 `TagSelectionSection` 到 `ui/view/holiday/editor/TagSelectionSection.kt`
4. 主文件保留容器逻辑和保存逻辑

**验收标准**：
- [ ] 每个文件 < 300 行
- [ ] 编译通过
- [ ] 节假日编辑功能正常

---

## 4. Task C：PreferencesRepository 样板消减

### 问题描述

`PreferencesRepository.kt`（370行）中每个偏好设置都遵循 `getXxx()` + `setXxx()` + `xxxFlow()` 三件套模式，约 15 组方法对。

### 当前模式示例

```kotlin
// 行54-87: getThemeMode/setThemeMode/themeModeFlow
suspend fun getThemeMode(): ThemeMode {
    return try {
        val value = readNullable(Constants.Settings.themeModeKey)
        ThemeMode.entries.find { it.name == value } ?: ThemeMode.SYSTEM
    } catch (e: Exception) {
        ThemeMode.SYSTEM
    }
}

suspend fun setThemeMode(mode: ThemeMode) {
    dataStore.edit { preferences ->
        preferences[Constants.Settings.themeModeKey] = mode.name
    }
}

val themeModeFlow: Flow<ThemeMode> = dataStore.data.map { preferences ->
    val value = preferences[Constants.Settings.themeModeKey]
    ThemeMode.entries.find { it.name == value } ?: ThemeMode.SYSTEM
}.catch { emit(ThemeMode.SYSTEM) }
```

### 优化方案

**方案：提取泛型辅助函数**

```kotlin
// 新增辅助函数
private fun <T> preferenceFlow(
    key: Preferences.Key<String>,
    default: T,
    mapper: (String) -> T?
): Flow<T> = dataStore.data.map { preferences ->
    preferences[key]?.let(mapper) ?: default
}.catch { emit(default) }

private suspend fun <T> getPreference(
    key: Preferences.Key<String>,
    default: T,
    mapper: (String) -> T?
): T {
    return try {
        readNullable(key)?.let(mapper) ?: default
    } catch (e: Exception) {
        default
    }
}

private suspend fun <T> setPreference(
    key: Preferences.Key<String>,
    value: T?,
    serializer: (T) -> String
) {
    dataStore.edit { preferences ->
        if (value != null) {
            preferences[key] = serializer(value)
        } else {
            preferences.remove(key)
        }
    }
}
```

**使用示例**：

```kotlin
// 修改前（20行）
suspend fun getThemeMode(): ThemeMode {
    return try {
        val value = readNullable(Constants.Settings.themeModeKey)
        ThemeMode.entries.find { it.name == value } ?: ThemeMode.SYSTEM
    } catch (e: Exception) {
        ThemeMode.SYSTEM
    }
}
suspend fun setThemeMode(mode: ThemeMode) {
    dataStore.edit { preferences ->
        preferences[Constants.Settings.themeModeKey] = mode.name
    }
}
val themeModeFlow: Flow<ThemeMode> = dataStore.data.map { preferences ->
    val value = preferences[Constants.Settings.themeModeKey]
    ThemeMode.entries.find { it.name == value } ?: ThemeMode.SYSTEM
}.catch { emit(ThemeMode.SYSTEM) }

// 修改后（6行）
suspend fun getThemeMode(): ThemeMode = getPreference(
    Constants.Settings.themeModeKey, ThemeMode.SYSTEM
) { value -> ThemeMode.entries.find { it.name == value } }

suspend fun setThemeMode(mode: ThemeMode) = setPreference(
    Constants.Settings.themeModeKey, mode
) { it.name }

val themeModeFlow: Flow<ThemeMode> = preferenceFlow(
    Constants.Settings.themeModeKey, ThemeMode.SYSTEM
) { value -> ThemeMode.entries.find { it.name == value } }
```

### 执行步骤

1. 在 `PreferencesRepository.kt` 中添加 3 个泛型辅助函数
2. 逐个重构 15 组 getter/setter/flow 方法
3. 保持外部 API 不变（方法名和签名不变）

### 验收标准

- [ ] 外部 API 不变，调用方无需修改
- [ ] 编译通过
- [ ] 偏好设置读写功能正常
- [ ] 文件行数从 370 行减少到 ~250 行

---

## 5. 执行策略

### 推荐执行顺序

```
Task B1 (AIServiceEditDialog) → Task B2 (AISettingsCard) → Task B3 (ThemeSettingsCard) → Task B4 (HolidayEditorView) → Task A (SettingsViewModel) → Task C (PreferencesRepository)
```

**理由**：
1. Task B1-B3 优先级最高（文件超限），风险低
2. Task B4 次优先（接近超限），风险低
3. Task A 需要改动多个文件，风险中等
4. Task C 是优化性质，风险低

### 每个任务的约束

1. 每个任务完成后必须通过 `./gradlew assembleDebug` 构建验证
2. 遵循 policy.md 中的文件行数限制（<=500 行，超 300 行优先拆分）
3. 每个大改动在独立 Git 分支进行，完成后合并到主分支
4. 拆分时保持 `internal` 可见性，避免暴露不必要的 public API

### 验证清单（每个任务完成后）

- [ ] `./gradlew assembleDebug` 通过
- [ ] `./gradlew assembleRelease` 通过
- [ ] `./gradlew test` 现有测试全部通过
- [ ] 相关功能手动验证
- [ ] 无新增 lint 警告

---

## 附录：任务清单

### Task A：SettingsViewModel 解耦 Compose 依赖
- [ ] A1: 修改 `SettingsViewModel.kt`，`customColor` 改为 `customColorArgb: Long?`
- [ ] A2: 修改 `PreferencesRepository.kt`，`setCustomColor` 改为 `setCustomColorArgb`
- [ ] A3: 修改 `SettingsView.kt`，UI 层转换 `Color(argb)`
- [ ] A4: 修改 `ThemeSettingsCard.kt`，接收 `customColorArgb` 参数
- [ ] A5: 编译验证 + 功能测试

### Task B1: AIServiceEditDialog.kt 拆分
- [ ] B1.1: 提取 `ProviderSelector` 到 `ui/view/settings/ai/ProviderSelector.kt`
- [ ] B1.2: 提取 `ApiKeyField` + `BaseUrlField` 到 `ui/view/settings/ai/ServiceBasicConfig.kt`
- [ ] B1.3: 主文件保留容器逻辑和 `DialogActions`
- [ ] B1.4: 编译验证 + 功能测试

### Task B2: AISettingsCard.kt 拆分
- [ ] B2.1: 提取 `DraggableServiceList` 到 `ui/view/settings/ai/DraggableServiceList.kt`
- [ ] B2.2: 提取 `TestStatusIndicator` 到 `ui/view/settings/ai/TestStatusIndicator.kt`
- [ ] B2.3: 主文件保留容器逻辑和 `AddServiceButton`
- [ ] B2.4: 编译验证 + 功能测试

### Task B3: ThemeSettingsCard.kt 拆分
- [ ] B3.1: 提取 `ThemeModeSection` 到 `ui/view/settings/theme/ThemeModeSection.kt`
- [ ] B3.2: 提取 `ThemePresetSection` 到 `ui/view/settings/theme/ThemePresetSection.kt`
- [ ] B3.3: 主文件保留容器逻辑
- [ ] B3.4: 编译验证 + 功能测试

### Task B4: HolidayEditorView.kt 拆分
- [ ] B4.1: 提取 `HolidayBasicInfoForm` 到 `ui/view/holiday/editor/HolidayBasicInfoForm.kt`
- [ ] B4.2: 提取 `RecurrenceConfigSection` 到 `ui/view/holiday/editor/RecurrenceConfigSection.kt`
- [ ] B4.3: 提取 `TagSelectionSection` 到 `ui/view/holiday/editor/TagSelectionSection.kt`
- [ ] B4.4: 主文件保留容器逻辑和保存逻辑
- [ ] B4.5: 编译验证 + 功能测试

### Task C: PreferencesRepository 样板消减
- [ ] C1: 添加 3 个泛型辅助函数
- [ ] C2: 重构 15 组 getter/setter/flow 方法
- [ ] C3: 编译验证 + 功能测试

**总计：22 个子任务**
