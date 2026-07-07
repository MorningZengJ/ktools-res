package com.morningzeng.ktools.notification

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.work.WorkerParameters
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.service.CalendarService
import com.morningzeng.ktools.service.repository.HolidayRepository
import com.morningzeng.ktools.service.repository.TagRepository
import io.mockk.*
import io.mockk.impl.annotations.MockK
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert
import org.junit.Before
import org.junit.Test
import android.content.Context

/**
 * HolidayReminderWorker 单元测试
 *
 * 验证通知消息构建逻辑：当 advanceDays > 0 时，应显示范围内所有即将到来的节日，
 * 而非仅显示距离最近的一个节日。
 *
 * @author Morning Zeng
 * @since 2025-07-22
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HolidayReminderWorkerTest {

    @MockK
    private lateinit var holidayRepository: HolidayRepository

    @MockK
    private lateinit var tagRepository: TagRepository

    @MockK
    private lateinit var calendarService: CalendarService

    @MockK
    private lateinit var dataStore: DataStore<Preferences>

    @MockK(relaxed = true)
    private lateinit var context: Context

    @MockK
    private lateinit var workerParams: WorkerParameters

    private lateinit var worker: HolidayReminderWorker

    @Before
    fun setup() {
        MockKAnnotations.init(this)
        clearAllMocks()

        worker = HolidayReminderWorker(
            appContext = context,
            workerParams = workerParams,
            holidayRepository = holidayRepository,
            tagRepository = tagRepository,
            calendarService = calendarService,
            dataStore = dataStore
        )
    }

    private fun setupCommonMocks() {
        coEvery { calendarService.calculateDistance(any(), any(), any(), any(), any(), any(), any()) } returns 5
        coEvery { calendarService.getNotificationEmoji(any()) } returns "🎉"
        coEvery { tagRepository.getTagIdsForHoliday(any()) } returns emptyList()
        coEvery { tagRepository.getTag(any()) } returns null
    }

    private fun setupStringMocks() {
        // buildUpcomingMessage 使用的字符串资源 - 统一返回含标题的字符串
        every { context.getString(R.string.notification_upcoming_normal, any<String>(), any<Int>()) } returns "mock_upcoming"
        every { context.getString(R.string.notification_upcoming_tomorrow, any<String>()) } returns "mock_upcoming"
        every { context.getString(R.string.notification_upcoming_3days, any<String>(), any<Int>()) } returns "mock_upcoming"
        every { context.getString(R.string.notification_upcoming_week, any<String>(), any<Int>()) } returns "mock_upcoming"
        every { context.getString(R.string.notification_upcoming_tomorrow_memorial, any<String>()) } returns "mock_upcoming"

        // buildTodayMessage 使用的字符串资源 - 统一返回含标题的字符串
        every { context.getString(R.string.notification_today_festival_with_emoji, any<String>(), any<String>()) } returns "mock_today"
        every { context.getString(R.string.notification_today_multiple, any<String>(), any<Int>(), any<String>()) } returns "mock_today"
        every { context.getString(R.string.list_separator) } returns "、"

        // no holidays fallback
        every { context.getString(R.string.notification_no_holidays) } returns "mock_no_holidays"
    }

    @Test
    fun `advanceDays greater than zero with multiple upcoming holidays shows all holidays`() = runTest {
        setupCommonMocks()
        setupStringMocks()

        val upcomingHolidays = listOf(
            Holiday(id = 1, title = "端午节", year = 2025, month = 5, day = 31, calendarType = CalendarType.SOLAR) to 7,
            Holiday(id = 2, title = "中秋节", year = 2025, month = 10, day = 6, calendarType = CalendarType.SOLAR) to 5,
            Holiday(id = 3, title = "国庆节", year = 2025, month = 10, day = 1, calendarType = CalendarType.SOLAR) to 7
        )

        val message = worker.buildNotificationMessage(emptyList(), upcomingHolidays)

        // 通过统计 "mock_upcoming" 的出现次数验证所有节日都被包含
        val upcomingLines = message.split("\n").count { it == "mock_upcoming" }
        Assert.assertEquals(
            "Should have 3 upcoming holiday entries, but got: $message",
            3, upcomingLines
        )
    }

    @Test
    fun `advanceDays greater than zero with today holiday and multiple upcoming shows all`() = runTest {
        setupCommonMocks()
        setupStringMocks()

        val todayHolidays = listOf(
            Holiday(id = 1, title = "生日", year = 1990, month = 7, day = 7, calendarType = CalendarType.SOLAR)
        )
        val upcomingHolidays = listOf(
            Holiday(id = 2, title = "端午节", year = 2025, month = 5, day = 31, calendarType = CalendarType.SOLAR) to 1,
            Holiday(id = 3, title = "中秋节", year = 2025, month = 10, day = 6, calendarType = CalendarType.SOLAR) to 5
        )

        val message = worker.buildNotificationMessage(todayHolidays, upcomingHolidays)

        // 验证包含 1 个今日节日和 2 个未来节日
        val todayLines = message.split("\n").count { it == "mock_today" }
        val upcomingLines = message.split("\n").count { it == "mock_upcoming" }
        Assert.assertEquals("Should have 1 today holiday entry", 1, todayLines)
        Assert.assertEquals("Should have 2 upcoming holiday entries", 2, upcomingLines)
    }

    @Test
    fun `advanceDays zero shows only today holidays`() = runTest {
        setupCommonMocks()
        setupStringMocks()

        val todayHolidays = listOf(
            Holiday(id = 1, title = "生日", year = 1990, month = 7, day = 7, calendarType = CalendarType.SOLAR)
        )
        // advanceDays = 0 时 upcomingHolidays 为空列表
        val upcomingHolidays = emptyList<Pair<Holiday, Int>>()

        val message = worker.buildNotificationMessage(todayHolidays, upcomingHolidays)

        // advanceDays=0 时只显示今日节日
        Assert.assertEquals("Should have exactly 1 today entry", "mock_today", message)
    }

    @Test
    fun `no holidays in range returns non-empty fallback message`() = runTest {
        setupCommonMocks()
        setupStringMocks()

        val todayHolidays = emptyList<Holiday>()
        val upcomingHolidays = emptyList<Pair<Holiday, Int>>()

        val message = worker.buildNotificationMessage(todayHolidays, upcomingHolidays)

        Assert.assertEquals("Should show no holidays fallback", "mock_no_holidays", message)
    }

    @Test
    fun `single upcoming holiday still works correctly`() = runTest {
        setupCommonMocks()
        setupStringMocks()

        val upcomingHolidays = listOf(
            Holiday(id = 1, title = "端午节", year = 2025, month = 5, day = 31, calendarType = CalendarType.SOLAR) to 1
        )

        val message = worker.buildNotificationMessage(emptyList(), upcomingHolidays)

        Assert.assertEquals("Should have exactly 1 upcoming entry", "mock_upcoming", message)
    }
}
