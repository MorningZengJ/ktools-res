package com.morningzeng.ktools.service

import android.content.Context
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.TagType
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.model.seal.DescriptionResult
import io.mockk.*
import io.mockk.impl.annotations.MockK
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * CalendarService 单元测试
 *
 * CalendarService 是委托代理类，测试重点验证：
 * 1. 方法调用正确委托给 calculator / descriptionBuilder
 * 2. Context.getString 被正确 stub，避免严格模式下崩溃
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
class CalendarServiceTest {

    @MockK
    private lateinit var context: Context

    @MockK
    private lateinit var calculator: CalendarCalculator

    @MockK
    private lateinit var descriptionBuilder: HolidayDescriptionBuilder

    private lateinit var calendarService: CalendarService

    @Before
    fun setUp() {
        MockKAnnotations.init(this)
        // stub Context.getString 避免严格模式下因未 stub 而崩溃
        every { context.getString(any()) } returns "测试"
        every { context.getString(any(), any()) } returns "测试"
        every { context.getString(any(), any(), any()) } returns "测试"
        every { context.getString(any(), any(), any(), any()) } returns "测试"
        // stub calculator 4 参数 calculateDistance（getTopBarTitleData 内部使用简化版）
        every { calculator.calculateDistance(any(), any(), any(), any()) } returns 0
        calendarService = CalendarService(context, calculator, descriptionBuilder)
    }

    // ========== 委托测试 — 每个测试都验证调用确实发生了 ==========

    @Test
    fun `toSolarString - delegates to calculator`() {
        // Given
        every { calculator.toSolarString(2025, 6, 25, CalendarType.SOLAR) } returns "阳历：2025-6-25"

        // When
        val result = calendarService.toSolarString(2025, 6, 25, CalendarType.SOLAR)

        // Then
        assertEquals("阳历：2025-6-25", result)
        verify { calculator.toSolarString(2025, 6, 25, CalendarType.SOLAR) }
    }

    @Test
    fun `toLunarString - delegates to calculator`() {
        // Given
        every { calculator.toLunarString(2025, 6, 15, CalendarType.LUNAR) } returns "阴历：六月十五"

        // When
        val result = calendarService.toLunarString(2025, 6, 15, CalendarType.LUNAR)

        // Then
        assertEquals("阴历：六月十五", result)
        verify { calculator.toLunarString(2025, 6, 15, CalendarType.LUNAR) }
    }

    @Test
    fun `toDateString - solar type delegates to calculator`() {
        // Given
        every { calculator.toDateString(2025, 6, 25, CalendarType.SOLAR) } returns "阳历：2025-6-25"

        // When
        val result = calendarService.toDateString(2025, 6, 25, CalendarType.SOLAR)

        // Then
        assertEquals("阳历：2025-6-25", result)
        verify { calculator.toDateString(2025, 6, 25, CalendarType.SOLAR) }
    }

    @Test
    fun `toDateString - lunar type delegates to calculator`() {
        // Given
        every { calculator.toDateString(2025, 6, 15, CalendarType.LUNAR) } returns "阴历：六月十五"

        // When
        val result = calendarService.toDateString(2025, 6, 15, CalendarType.LUNAR)

        // Then
        assertEquals("阴历：六月十五", result)
        verify { calculator.toDateString(2025, 6, 15, CalendarType.LUNAR) }
    }

    @Test
    fun `calculateDistance - delegates to calculator`() {
        // Given
        every { calculator.calculateDistance(2025, 6, 25, CalendarType.SOLAR) } returns 10

        // When
        val result = calendarService.calculateDistance(2025, 6, 25, CalendarType.SOLAR)

        // Then
        assertEquals(10, result)
        verify { calculator.calculateDistance(2025, 6, 25, CalendarType.SOLAR) }
    }

    @Test
    fun `getDescription - delegates to descriptionBuilder`() {
        // Given
        every {
            descriptionBuilder.getDescription("测试", 2025, 6, 25, CalendarType.SOLAR)
        } returns "距离测试还有10天"

        // When
        val result = calendarService.getDescription("测试", 2025, 6, 25, CalendarType.SOLAR)

        // Then
        assertEquals("距离测试还有10天", result)
        verify {
            descriptionBuilder.getDescription("测试", 2025, 6, 25, CalendarType.SOLAR)
        }
    }

    @Test
    fun `getDescriptionPair - delegates to descriptionBuilder`() {
        // Given
        val expectedResult = DescriptionResult("6月25日", "五月三十", "距离测试还有10天", 10)
        every {
            descriptionBuilder.getDescriptionPair(
                "测试", null, 6, 25, emptyList(), CalendarType.SOLAR
            )
        } returns expectedResult

        // When
        val result = calendarService.getDescriptionPair("测试", null, 6, 25, emptyList(), CalendarType.SOLAR)

        // Then
        assertEquals("6月25日", result.dateLine)
        assertEquals("五月三十", result.secondaryDateLine)
        assertEquals("距离测试还有10天", result.contextLine)
        assertEquals(10, result.distance)
        verify {
            descriptionBuilder.getDescriptionPair(
                "测试", null, 6, 25, emptyList(), CalendarType.SOLAR
            )
        }
    }

    @Test
    fun `getDescription with repeat type - delegates to descriptionBuilder`() {
        // Given
        every {
            descriptionBuilder.getDescription(
                "生日", 1990, 6, 15, CalendarType.SOLAR,
                repeatType = com.morningzeng.ktools.enums.RepeatType.YEARLY
            )
        } returns "每年6月15日"

        // When
        val result = calendarService.getDescription(
            "生日", 1990, 6, 15, CalendarType.SOLAR,
            repeatType = com.morningzeng.ktools.enums.RepeatType.YEARLY
        )

        // Then
        assertEquals("每年6月15日", result)
        verify {
            descriptionBuilder.getDescription(
                "生日", 1990, 6, 15, CalendarType.SOLAR,
                repeatType = com.morningzeng.ktools.enums.RepeatType.YEARLY
            )
        }
    }

    @Test
    fun `toSolarAndLunarString - contains both labels`() {
        // Given
        every { calculator.toSolarAndLunarString(2025, 6, 25, CalendarType.SOLAR) } returns "阳历：2025-6-25\n阴历：五月三十"

        // When
        val result = calendarService.toSolarAndLunarString(2025, 6, 25, CalendarType.SOLAR)

        // Then
        assertTrue(result.contains("阳历："))
        assertTrue(result.contains("阴历："))
        verify { calculator.toSolarAndLunarString(2025, 6, 25, CalendarType.SOLAR) }
    }

    // ========== TopBar 标题测试 ==========

    @Test
    fun `getTopBarTitleData - empty holidays returns primary line only`() {
        // When
        val result = calendarService.getTopBarTitleData(emptyList())

        // Then
        assertNotNull(result.primaryLine)
        assertTrue(result.primaryLine.contains("测试")) // context.getString returns "测试"
        assertNull(result.secondaryLine)
    }

    @Test
    fun `getTopBarTitleData - today holiday with warm tag`() {
        // Given
        every { calculator.calculateDistance(any(), any(), any(), any(), any(), any(), any(), any(), any()) } returns 0
        every { descriptionBuilder.getNotificationEmoji(any()) } returns "🎂"

        val holidays = listOf(
            Holiday(id = 1, title = "生日", year = 1990, month = 6, day = 15, calendarType = CalendarType.SOLAR)
        )
        val tags = listOf(HolidayTag(id = 1, name = "生日", type = TagType.WARM))
        val tagsMap = mapOf(1L to tags)

        // When
        val result = calendarService.getTopBarTitleData(holidays, tagsMap)

        // Then
        assertNotNull(result.secondaryLine)
        assertTrue(result.secondaryLine!!.isNotBlank())
    }

    @Test
    fun `getTopBarTitleData - today holiday with solemn tag`() {
        // Given
        every { calculator.calculateDistance(any(), any(), any(), any(), any(), any(), any(), any(), any()) } returns 0
        every { descriptionBuilder.getNotificationEmoji(any()) } returns "🕯️"

        val holidays = listOf(
            Holiday(id = 1, title = "忌日", year = 2020, month = 1, day = 1, calendarType = CalendarType.SOLAR)
        )
        val tags = listOf(HolidayTag(id = 1, name = "纪念", type = TagType.SOLEMN))
        val tagsMap = mapOf(1L to tags)

        // When
        val result = calendarService.getTopBarTitleData(holidays, tagsMap)

        // Then
        assertNotNull(result.secondaryLine)
        assertTrue(result.secondaryLine!!.isNotBlank())
    }

    @Test
    fun `getTopBarTitleData - today holiday with dignified tag`() {
        // Given
        every { calculator.calculateDistance(any(), any(), any(), any(), any(), any(), any(), any(), any()) } returns 0
        every { descriptionBuilder.getNotificationEmoji(any()) } returns "🏛️"

        val holidays = listOf(
            Holiday(id = 1, title = "国庆节", year = 1949, month = 10, day = 1, calendarType = CalendarType.SOLAR)
        )
        val tags = listOf(HolidayTag(id = 1, name = "节日", type = TagType.DIGNIFIED))
        val tagsMap = mapOf(1L to tags)

        // When
        val result = calendarService.getTopBarTitleData(holidays, tagsMap)

        // Then
        assertNotNull(result.secondaryLine)
        assertTrue(result.secondaryLine!!.isNotBlank())
    }

    @Test
    fun `getTopBarTitleData - today holiday default tag`() {
        // Given
        every { calculator.calculateDistance(any(), any(), any(), any(), any(), any(), any(), any(), any()) } returns 0
        every { descriptionBuilder.getNotificationEmoji(any()) } returns "🎉"

        val holidays = listOf(
            Holiday(id = 1, title = "普通节日", year = 2025, month = 6, day = 25, calendarType = CalendarType.SOLAR)
        )
        val tags = listOf(HolidayTag(id = 1, name = "默认", type = TagType.JOYFUL))
        val tagsMap = mapOf(1L to tags)

        // When
        val result = calendarService.getTopBarTitleData(holidays, tagsMap)

        // Then
        assertNotNull(result.secondaryLine)
        assertTrue(result.secondaryLine!!.isNotBlank())
    }

    @Test
    fun `getTopBarTitleData - upcoming holiday tomorrow`() {
        // Given
        every { calculator.calculateDistance(any(), any(), any(), any(), any(), any(), any(), any(), any()) } answers {
            val year = firstArg<Int>()
            val month = firstArg<Int>()
            val day = firstArg<Int>()
            // 返回 1 表示明天
            1
        }
        every { descriptionBuilder.getNotificationEmoji(any()) } returns "🎂"

        val holidays = listOf(
            Holiday(id = 1, title = "明天生日", year = 1990, month = 6, day = 26, calendarType = CalendarType.SOLAR)
        )
        val tagsMap = emptyMap<Long, List<HolidayTag>>()

        // When
        val result = calendarService.getTopBarTitleData(holidays, tagsMap)

        // Then
        assertNotNull(result.secondaryLine)
        assertTrue(result.secondaryLine!!.isNotBlank())
    }

    @Test
    fun `getTopBarTitleData - upcoming holiday within 7 days`() {
        // Given
        every { calculator.calculateDistance(any(), any(), any(), any(), any(), any(), any(), any(), any()) } returns 3
        every { descriptionBuilder.getNotificationEmoji(any()) } returns "🎂"

        val holidays = listOf(
            Holiday(id = 1, title = "三天后节日", year = 2025, month = 6, day = 28, calendarType = CalendarType.SOLAR)
        )
        val tagsMap = emptyMap<Long, List<HolidayTag>>()

        // When
        val result = calendarService.getTopBarTitleData(holidays, tagsMap)

        // Then
        assertNotNull(result.secondaryLine)
        assertTrue(result.secondaryLine!!.isNotBlank())
    }
}
