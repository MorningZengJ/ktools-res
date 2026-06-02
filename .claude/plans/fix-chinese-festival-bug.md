# 修复中国节日算法 Bug

## 问题概述

`ChineseFestival.kt` 中的 `getNextLunarOccurrence` 方法存在 Bug：对于农历12月的节日（腊八、小年、除夕），当 `fromDate` 在公历年初（1-2月）时，算法会跳过即将到来的节日，直接返回下一年的日期。

## 根本原因

算法使用 `fromDate.year` 作为农历年份参数，但农历12月的公历对应日期在**下一年**。

**具体案例**:
```
fromDate = 2025-01-15 (公历)
festival = LITTLE_NEW_YEAR (小年, 农历12/23)

当前算法:
  → lunarToSolar(2025, 12, 23) = 农历2025年12月23日 → 公历2026-01-21
  → 返回 2026-01-21 ❌

正确结果:
  → 农历2024年12月23日 → 公历2025-01-22
  → 2025-01-22 >= 2025-01-15，应返回 2025-01-22 ✅
```

## 修复方案

### 修改文件

1. **`app/src/main/java/com/morningzeng/ktools/utils/calendar/ChineseFestival.kt`**
   - 修改 `getNextLunarOccurrence` 方法
   - 检查 3 个农历年份：`fromDate.year - 1`、`fromDate.year`、`fromDate.year + 1`
   - 返回满足条件的最早日期

2. **`app/src/test/java/com/morningzeng/ktools/utils/calendar/ChineseCalendarTest.kt`**
   - 新增 `ChineseFestivalTest` 测试类
   - 测试农历年末节日在年初查询的场景

### 代码修改

#### ChineseFestival.kt

```kotlin
/**
 * 农历节日：用 ChineseCalendar 动态转换
 *
 * 算法：检查 fromDate.year-1、fromDate.year、fromDate.year+1 三个农历年份，
 * 返回满足 >= fromDate 的最早日期。
 *
 * 需要检查 3 个农历年份的原因：农历年末（10-12月）的公历对应日期在下一年，
 * 当 fromDate 在公历年初时，农历前一年的年末节日可能是最近的。
 *
 * 除夕特殊处理：农历 12 月可能只有 29 天，需尝试 30 和 29。
 */
private fun getNextLunarOccurrence(festival: ChineseFestival, fromDate: LocalDate): LocalDate {
    val candidates = mutableListOf<LocalDate>()
    
    for (lunarYear in (fromDate.year - 1)..(fromDate.year + 1)) {
        val solarDate = lunarToSolar(lunarYear, festival)
        if (solarDate != null && solarDate >= fromDate) {
            candidates.add(solarDate)
        }
    }
    
    return candidates.minOrNull() ?: fromDate.plusYears(1)
}
```

#### ChineseCalendarTest.kt

新增测试类：

```kotlin
/**
 * ChineseFestival 单元测试
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
class ChineseFestivalTest {

    @Test
    fun `小年 - 年初查询应返回当年日期`() {
        // 2025年小年是公历1月22日（农历2024年12月23日）
        val fromDate = LocalDate.of(2025, 1, 15)
        val result = ChineseFestival.getAllNextOccurrences(fromDate)
        val littleNewYear = result.find { it.festival == ChineseFestival.LITTLE_NEW_YEAR }
        
        assertNotNull(littleNewYear)
        assertEquals(2025, littleNewYear!!.date.year)
        assertEquals(1, littleNewYear.date.monthValue)
        assertEquals(22, littleNewYear.date.dayOfMonth)
    }

    @Test
    fun `腊八节 - 年初查询应返回当年日期`() {
        // 2025年腊八节是公历1月7日（农历2024年12月8日）
        val fromDate = LocalDate.of(2025, 1, 1)
        val result = ChineseFestival.getAllNextOccurrences(fromDate)
        val laba = result.find { it.festival == ChineseFestival.LABA_FESTIVAL }
        
        assertNotNull(laba)
        assertEquals(2025, laba!!.date.year)
        assertEquals(1, laba.date.monthValue)
        assertEquals(7, laba.date.dayOfMonth)
    }

    @Test
    fun `除夕 - 年初查询应返回当年日期`() {
        // 2025年除夕是公历1月28日（农历2024年12月30日）
        val fromDate = LocalDate.of(2025, 1, 15)
        val result = ChineseFestival.getAllNextOccurrences(fromDate)
        val chineseNewYearEve = result.find { it.festival == ChineseFestival.CHINESE_NEW_YEAR_EVE }
        
        assertNotNull(chineseNewYearEve)
        assertEquals(2025, chineseNewYearEve!!.date.year)
        assertEquals(1, chineseNewYearEve.date.monthValue)
        assertEquals(28, chineseNewYearEve.date.dayOfMonth)
    }

    @Test
    fun `春节 - 年初查询应返回当年日期`() {
        // 2025年春节是公历1月29日
        val fromDate = LocalDate.of(2025, 1, 15)
        val result = ChineseFestival.getAllNextOccurrences(fromDate)
        val springFestival = result.find { it.festival == ChineseFestival.SPRING_FESTIVAL }
        
        assertNotNull(springFestival)
        assertEquals(2025, springFestival!!.date.year)
        assertEquals(1, springFestival.date.monthValue)
        assertEquals(29, springFestival.date.dayOfMonth)
    }

    @Test
    fun `中秋节 - 年中查询应返回当年日期`() {
        // 2025年中秋节是公历10月6日
        val fromDate = LocalDate.of(2025, 6, 1)
        val result = ChineseFestival.getAllNextOccurrences(fromDate)
        val midAutumn = result.find { it.festival == ChineseFestival.MID_AUTUMN_FESTIVAL }
        
        assertNotNull(midAutumn)
        assertEquals(2025, midAutumn!!.date.year)
        assertEquals(10, midAutumn.date.monthValue)
        assertEquals(6, midAutumn.date.dayOfMonth)
    }
}
```

## 影响范围

- **修改范围**: 仅修改 `ChineseFestival.kt` 的 `getNextLunarOccurrence` 方法
- **影响功能**: 节假日列表中农历节日的"下一次出现"计算
- **向后兼容**: 是，纯逻辑修复，无接口变更

## 验证方式

1. 运行新增的单元测试
2. 手动验证：设置 fromDate 为 2025-01-15，检查腊八、小年、除夕是否返回 2025 年的日期
