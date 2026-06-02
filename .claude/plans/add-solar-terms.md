# 节假日添加24节气支持

## 需求

1. 在设置中添加开关，可启用/禁用24节气显示
2. 启用后，节假日列表能看到24节气
3. 24节气类型使用 `HolidayType.CN`（中国节日）

## 影响范围分析

### 新增文件
- `app/src/main/java/com/morningzeng/ktools/utils/calendar/SolarTermCalculator.kt` — 24节气日期计算器

### 修改文件
- `app/src/main/java/com/morningzeng/ktools/model/Constants.kt` — 新增 DataStore key
- `app/src/main/java/com/morningzeng/ktools/vm/SettingsViewModel.kt` — 新增节气开关状态
- `app/src/main/java/com/morningzeng/ktools/ui/view/SettingsView.kt` — 新增"节日设置"卡片
- `app/src/main/java/com/morningzeng/ktools/vm/HolidayViewModel.kt` — 合并节气虚拟条目到列表
- `app/src/main/res/values/strings.xml` — 新增中文字符串
- `app/src/main/res/values-en/strings.xml` — 新增英文字符串

### 不修改
- `Holiday` 实体 — 节气是虚拟条目，不存入 Room
- `HolidayDAO` — 节气不走数据库
- `HolidayType` 枚举 — 复用现有 `CN` 类型
- 通知模块 — 仅对用户创建的节日推送通知

## 实施步骤

### Step 1: 新增 SolarTermCalculator 工具类

在 `utils/calendar/` 下创建 `SolarTermCalculator.kt`，使用简化的天文算法（基于太阳黄经）计算任意年份的24节气日期。

```
object SolarTermCalculator {
    enum class SolarTerm(val index: Int, @StringRes val nameResId: Int, val approxMonth: Int) {
        // 按太阳黄经顺序：春分=0°起算，每15°一个节气
        // 但按中国传统排序展示：从小寒开始
    }
    
    fun getSolarTermsForYear(year: Int): List<SolarTermDate>
    fun getNextOccurrence(term: SolarTerm, fromDate: LocalDate): SolarTermDate
}

data class SolarTermDate(val term: SolarTerm, val date: LocalDate)
```

算法核心：
- 基于 Jean Meeus 简化太阳黄经公式
- 用牛顿迭代法求解太阳到达指定黄经的精确日期
- 支持 1900-2100 年

### Step 2: Constants 新增 DataStore key

```kotlin
object Settings {
    val themeModeKey = stringPreferencesKey("theme_mode")
    val showSolarTermsKey = booleanPreferencesKey("show_solar_terms")  // 新增
}
```

### Step 3: SettingsViewModel 新增节气开关

- 新增 `_showSolarTerms: MutableStateFlow<Boolean>` 状态
- 新增 `loadShowSolarTerms()` 从 DataStore 读取
- 新增 `setShowSolarTerms(enabled: Boolean)` 写入 DataStore

### Step 4: SettingsView 新增"节日设置"卡片

在"主题"卡片后面新增一个 `AppCard`：
- 标题："节日设置"，图标：`Icons.Outlined.Star` 或日历图标
- 内容：一个 Switch 行，标签"显示24节气"，描述"在节假日列表中显示24节气"

### Step 5: HolidayViewModel 合并节气到列表

- 注入 `DataStore<Preferences>` 读取 `showSolarTermsKey`
- 当开关开启时，用 `SolarTermCalculator` 计算当前年份和下一年的24节气
- 将节气转为虚拟 `Holiday` 对象（`holidayType = CN`, `calendarType = SOLAR`, `year = null` 表示每年重复）
- 合并到 `_allHolidays` 中一起按距离排序
- 节气条目的 `id` 使用负数或特殊值，避免与 Room 数据冲突

### Step 6: 字符串资源

**values/strings.xml** 新增：
```xml
<string name="settings_holiday">节日设置</string>
<string name="settings_show_solar_terms">显示24节气</string>
<string name="settings_show_solar_terms_description">在节假日列表中显示24节气</string>

<!-- 24节气名称 -->
<string name="solar_term_minor_cold">小寒</string>
<string name="solar_term_major_cold">大寒</string>
<string name="solar_term_start_spring">立春</string>
<string name="solar_term_rain_water">雨水</string>
<string name="solar_term_awakening_insects">惊蛰</string>
<string name="solar_term_spring_equinox">春分</string>
<string name="solar_term_clear_bright">清明</string>
<string name="solar_term_grain_rain">谷雨</string>
<string name="solar_term_start_summer">立夏</string>
<string name="solar_term_grain_buds">小满</string>
<string name="solar_term_grain_in_ear">芒种</string>
<string name="solar_term_summer_solstice">夏至</string>
<string name="solar_term_minor_heat">小暑</string>
<string name="solar_term_major_heat">大暑</string>
<string name="solar_term_start_autumn">立秋</string>
<string name="solar_term_end_heat">处暑</string>
<string name="solar_term_white_dew">白露</string>
<string name="solar_term_autumn_equinox">秋分</string>
<string name="solar_term_cold_dew">寒露</string>
<string name="solar_term_frost_descent">霜降</string>
<string name="solar_term_start_winter">立冬</string>
<string name="solar_term_minor_snow">小雪</string>
<string name="solar_term_major_snow">大雪</string>
<string name="solar_term_winter_solstice">冬至</string>
```

**values-en/strings.xml** 新增对应英文翻译。

## 验证方式

1. 设置页开关可以正常切换
2. 关闭开关时，节假日列表无节气条目
3. 开启开关时，节假日列表显示24节气，类型图标为 `CN`（灯笼图标）
4. 节气按距今天数排序，与用户创建的节日混合排列
5. 节气条目不显示编辑/删除滑动操作（虚拟条目不可编辑）
6. 搜索和类型筛选功能正常过滤节气
