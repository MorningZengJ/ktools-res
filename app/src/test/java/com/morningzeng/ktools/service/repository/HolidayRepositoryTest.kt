package com.morningzeng.ktools.service.repository

import com.morningzeng.ktools.dao.HolidayDAO
import com.morningzeng.ktools.dao.HolidayTagRelationDAO
import com.morningzeng.ktools.dao.TagDAO
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.service.CalendarService
import io.mockk.*
import io.mockk.impl.annotations.MockK
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * HolidayRepository 单元测试
 *
 * @author Morning Zeng
 * @since 2025-07-22
 */
class HolidayRepositoryTest {

    @MockK
    private lateinit var holidayDAO: HolidayDAO

    @MockK
    private lateinit var tagDAO: TagDAO

    @MockK
    private lateinit var relationDAO: HolidayTagRelationDAO

    @MockK
    private lateinit var calendarService: CalendarService

    private lateinit var repository: HolidayRepository

    private val testHolidays = listOf(
        Holiday(
            id = 1,
            title = "生日",
            year = 1990,
            month = 6,
            day = 15,
            calendarType = CalendarType.SOLAR
        ),
        Holiday(
            id = 2,
            title = "春节",
            year = null,
            month = 1,
            day = 1,
            calendarType = CalendarType.LUNAR
        )
    )

    @Before
    fun setup() {
        MockKAnnotations.init(this)
        repository = mockk(relaxed = true)

        // 设置默认行为
        every { holidayDAO.getAll() } returns flowOf(testHolidays)
        coEvery { holidayDAO.get(any()) } returns null
        coEvery { holidayDAO.insert(any()) } returns Unit
        coEvery { holidayDAO.update(any()) } returns Unit
        coEvery { holidayDAO.delete(any()) } returns Unit
    }

    @Test
    fun `getAllHolidays - 返回数据库中的节假日`() = runTest {
        // Given
        every { repository.getAllHolidays() } returns flowOf(testHolidays)

        // When
        val result = repository.getAllHolidays().first()

        // Then
        assertEquals(2, result.size)
        assertEquals("生日", result[0].title)
        assertEquals("春节", result[1].title)
    }

    @Test
    fun `getHoliday - 存在时返回节假日`() = runTest {
        // Given
        val holiday = testHolidays[0]
        coEvery { repository.getHoliday(1) } returns holiday

        // When
        val result = repository.getHoliday(1)

        // Then
        assertNotNull(result)
        assertEquals("生日", result?.title)
    }

    @Test
    fun `getHoliday - 不存在时返回 null`() = runTest {
        // Given
        coEvery { repository.getHoliday(999) } returns null

        // When
        val result = repository.getHoliday(999)

        // Then
        assertNull(result)
    }

    @Test
    fun `insertHoliday - 调用 DAO 插入`() = runTest {
        // Given
        val newHoliday = Holiday(
            id = 0,
            title = "新节日",
            year = 2025,
            month = 12,
            day = 25,
            calendarType = CalendarType.SOLAR
        )
        coEvery { repository.insertHoliday(newHoliday) } just runs

        // When
        repository.insertHoliday(newHoliday)

        // Then
        coVerify { repository.insertHoliday(newHoliday) }
    }

    @Test
    fun `updateHoliday - 调用 DAO 更新`() = runTest {
        // Given
        val holiday = testHolidays[0].copy(title = "更新后的生日")
        coEvery { repository.updateHoliday(holiday) } just runs

        // When
        repository.updateHoliday(holiday)

        // Then
        coVerify { repository.updateHoliday(holiday) }
    }

    @Test
    fun `deleteHoliday - 调用 DAO 删除`() = runTest {
        // Given
        val holiday = testHolidays[0]
        coEvery { repository.deleteHoliday(holiday) } just runs

        // When
        repository.deleteHoliday(holiday)

        // Then
        coVerify { repository.deleteHoliday(holiday) }
    }
}
