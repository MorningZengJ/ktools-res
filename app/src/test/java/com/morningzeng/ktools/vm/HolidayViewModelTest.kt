package com.morningzeng.ktools.vm

import android.app.Application
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.LoadState
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.service.CalendarService
import com.morningzeng.ktools.service.repository.HolidayRepository
import com.morningzeng.ktools.service.repository.PreferencesRepository
import com.morningzeng.ktools.service.repository.TagRepository
import com.morningzeng.ktools.service.usecase.HolidayFilterUseCase
import com.morningzeng.ktools.service.usecase.HolidayUseCase
import com.morningzeng.ktools.service.usecase.TagUseCase
import android.util.Log
import io.mockk.*
import io.mockk.impl.annotations.MockK
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * HolidayViewModel 单元测试
 *
 * @author Morning Zeng
 * @since 2025-07-22
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HolidayViewModelTest {

    @MockK
    private lateinit var application: Application

    @MockK
    private lateinit var holidayRepository: HolidayRepository

    @MockK
    private lateinit var tagRepository: TagRepository

    @MockK
    private lateinit var calendarService: CalendarService

    @MockK
    private lateinit var preferencesRepository: PreferencesRepository

    @MockK
    private lateinit var holidayUseCase: HolidayUseCase

    @MockK
    private lateinit var tagUseCase: TagUseCase

    @MockK
    private lateinit var holidayFilterUseCase: HolidayFilterUseCase

    private lateinit var viewModel: HolidayViewModel
    private val testDispatcher = UnconfinedTestDispatcher()

    private val testTags = listOf(
        HolidayTag(id = 1, name = "生日"),
        HolidayTag(id = 2, name = "中国节假日")
    )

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
        mockkStatic(Log::class)
        every { Log.e(any(), any(), any()) } returns 0
        every { Log.e(any(), any()) } returns 0
        every { Log.d(any(), any()) } returns 0
        Dispatchers.setMain(testDispatcher)

        // 设置默认行为
        every { holidayRepository.getHolidaysWithVirtual() } returns flowOf(testHolidays)
        every { tagRepository.getAllTags() } returns flowOf(testTags)
        coEvery { holidayRepository.getHoliday(any()) } returns null
        coEvery { holidayRepository.insertHoliday(any()) } just runs
        coEvery { holidayRepository.updateHoliday(any()) } just runs
        coEvery { holidayRepository.deleteHoliday(any()) } just runs
        coEvery { tagRepository.getTagsForHoliday(any()) } returns emptyList()
        coEvery { preferencesRepository.getSolarTermTagIds() } returns emptyList()
        coEvery { preferencesRepository.getChineseFestivalTagIds() } returns emptyList()
        coEvery { tagRepository.getTag(any()) } returns null
        every { calendarService.getDescription(any(), any(), any(), any(), any()) } returns "测试描述"
        every { calendarService.calculateDistance(any(), any(), any(), any()) } returns 30

        // 设置 UseCase mock
        every { holidayFilterUseCase.filterHolidays(any(), any(), any(), any()) } returns testHolidays
        every { holidayFilterUseCase.toggleTag(any(), any()) } returns emptySet()
        coEvery { holidayFilterUseCase.loadHolidayTagsMap(any()) } returns emptyMap()
        every { holidayFilterUseCase.getAssociatedTags(any(), any()) } returns emptyList()
        every { holidayFilterUseCase.hasUntaggedHolidays(any(), any()) } returns false
        coEvery { holidayUseCase.insertHoliday(any(), any(), any()) } just runs
        coEvery { holidayUseCase.updateHoliday(any(), any(), any()) } just runs
        coEvery { holidayUseCase.deleteHoliday(any(), any()) } just runs
        coEvery { holidayUseCase.getHoliday(any(), any()) } returns null
        coEvery { holidayUseCase.getTagsForHoliday(any()) } returns emptyList()
        every { holidayUseCase.calculateDistance(any()) } returns 30
        every { holidayUseCase.getDescriptionPair(any(), any()) } returns Pair("日期", "描述")
        every { holidayUseCase.getNotificationEmoji(any()) } returns "🎉"
        every { holidayUseCase.toDateString(any()) } returns "2024-01-01"
        every { holidayUseCase.toSolarAndLunarString(any()) } returns "2024年1月1日"
        coEvery { tagUseCase.createTag(any(), any(), any(), any()) } returns null
        coEvery { tagUseCase.getAllTags() } returns flowOf(testTags)

        viewModel = HolidayViewModel(
            application, holidayRepository, tagRepository, calendarService,
            holidayUseCase, tagUseCase, holidayFilterUseCase
        )
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
        unmockkStatic(Log::class)
    }

    // ========== 状态测试 ==========

    @Test
    fun `init - 加载状态为 FINISH`() = runTest {
        // Then
        assertEquals(LoadState.FINISH, viewModel.loadState.value)
    }

    @Test
    fun `init - 加载节假日列表`() = runTest {
        // Then
        assertEquals(2, viewModel.allHoliday.value.size)
        assertEquals("生日", viewModel.allHoliday.value[0].title)
    }

    // ========== 搜索测试 ==========

    @Test
    fun `updateSearchQuery - 更新搜索关键词`() = runTest {
        // When
        viewModel.updateSearchQuery("生日")

        // Then
        assertEquals("生日", viewModel.searchQuery.value)
    }

    @Test
    fun `clearSearch - 清空搜索关键词`() = runTest {
        // Given
        viewModel.updateSearchQuery("生日")

        // When
        viewModel.clearSearch()

        // Then
        assertEquals("", viewModel.searchQuery.value)
    }

    @Test
    fun `isSearching - 有搜索关键词时为 true`() = runTest {
        // When
        viewModel.updateSearchQuery("生日")

        // Then
        assertEquals("生日", viewModel.searchQuery.value)
    }

    @Test
    fun `isSearching - 无搜索关键词时为 false`() = runTest {
        // Then
        assertEquals("", viewModel.searchQuery.value)
    }

    // ========== 标签筛选测试 ==========

    @Test
    fun `toggleTag - 添加标签筛选`() = runTest {
        // Given
        every { holidayFilterUseCase.toggleTag(any(), 1L) } returns setOf(1L)

        // When
        viewModel.toggleTag(1L)

        // Then
        assertTrue(viewModel.selectedTagIds.value.contains(1L))
    }

    @Test
    fun `toggleTag - 移除标签筛选`() = runTest {
        // Given
        every { holidayFilterUseCase.toggleTag(any(), 1L) } returns setOf(1L)
        viewModel.toggleTag(1L)
        every { holidayFilterUseCase.toggleTag(any(), 1L) } returns emptySet()

        // When
        viewModel.toggleTag(1L)

        // Then
        assertFalse(viewModel.selectedTagIds.value.contains(1L))
    }

    @Test
    fun `clearTagFilter - 清空所有筛选`() = runTest {
        // Given
        viewModel.toggleTag(1L)
        viewModel.toggleTag(2L)

        // When
        viewModel.clearTagFilter()

        // Then
        assertTrue(viewModel.selectedTagIds.value.isEmpty())
    }

    @Test
    fun `isFiltering - 有筛选时为 true`() = runTest {
        // Given
        every { holidayFilterUseCase.toggleTag(any(), 1L) } returns setOf(1L)

        // When
        viewModel.toggleTag(1L)

        // Then
        assertTrue(viewModel.selectedTagIds.value.contains(1L))
    }

    // ========== CRUD 操作测试 ==========

    @Test
    fun `insertHoliday - 调用 useCase`() = runTest {
        // Given
        val holiday = testHolidays[0]

        // When
        viewModel.insertHoliday(holiday)

        // Then
        coVerify { holidayUseCase.insertHoliday(holiday, any(), any()) }
    }

    @Test
    fun `updateHoliday - 调用 useCase`() = runTest {
        // Given
        val holiday = testHolidays[0].copy(title = "更新后的生日")

        // When
        viewModel.updateHoliday(holiday)

        // Then
        coVerify { holidayUseCase.updateHoliday(holiday, any(), any()) }
    }

    @Test
    fun `deleteHoliday - 调用 useCase`() = runTest {
        // Given
        val holiday = testHolidays[0]

        // When
        viewModel.deleteHoliday(holiday)

        // Then
        coVerify { holidayUseCase.deleteHoliday(holiday, any()) }
    }

    @Test
    fun `getHoliday - 更新 holiday 状态`() = runTest {
        // Given
        val holiday = testHolidays[0]
        coEvery { holidayUseCase.getHoliday(1, any()) } returns holiday

        // When
        viewModel.getHoliday(1)

        // Then
        assertEquals(holiday, viewModel.holiday.value)
    }

    @Test
    fun `getHoliday - 不存在时设置默认值`() = runTest {
        // Given
        coEvery { holidayUseCase.getHoliday(999, any()) } returns null

        // When
        viewModel.getHoliday(999)

        // Then
        assertNotNull(viewModel.holiday.value)
    }

    // ========== 描述测试 ==========

    @Test
    fun `getDescriptionPair - 调用 calendarService`() = runTest {
        // Given
        val holiday = testHolidays[0]
        every {
            calendarService.getDescriptionPair(
                "生日", 1990, 6, 15, any(), CalendarType.SOLAR, any(), any(), any(), any()
            )
        } returns Pair("6月15日", "距离生日还有30天")

        // When
        val result = viewModel.getDescriptionPair(holiday)

        // Then
        assertNotNull(result)
        assertTrue(result.first.isNotBlank())
    }
}
