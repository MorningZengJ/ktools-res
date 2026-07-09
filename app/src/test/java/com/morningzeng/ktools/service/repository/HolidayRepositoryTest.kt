package com.morningzeng.ktools.service.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.morningzeng.ktools.dao.HolidayDAO
import com.morningzeng.ktools.dao.HolidayTagRelationDAO
import com.morningzeng.ktools.dao.TagDAO
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.TagType
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.model.seal.HolidayDistanceCache
import com.morningzeng.ktools.service.CalendarService
import io.mockk.*
import io.mockk.impl.annotations.MockK
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * HolidayRepository 单元测试
 *
 * 注意：本测试使用真实 HolidayRepository 实例，仅 mock DAO 层。
 * 验证仓库的业务逻辑（虚拟节日合并、标签关联、报表聚合等）。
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

    @MockK
    private lateinit var dataStore: DataStore<Preferences>

    @MockK
    private lateinit var context: android.content.Context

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
        MockKAnnotations.init(this, relaxUnitFun = true)

        // stub Context.getString 避免虚拟节日构建时崩溃
        every { context.getString(any()) } returns "测试节日"

        repository = HolidayRepository(
            context = context,
            holidayDAO = holidayDAO,
            relationDAO = relationDAO,
            tagDAO = tagDAO,
            dataStore = dataStore,
            calendarService = calendarService
        )
    }

    @Test
    fun `getAllHolidays - 返回数据库中的节假日`() = runTest {
        // Given
        coEvery { holidayDAO.getAll() } returns flowOf(testHolidays)

        // When
        val result = repository.getAllHolidays().first()

        // Then
        assertEquals(2, result.size)
        assertEquals("生日", result[0].title)
        assertEquals("春节", result[1].title)

        // Verify DAO was called
        coVerify { holidayDAO.getAll() }
    }

    @Test
    fun `getHoliday - 存在时返回节假日`() = runTest {
        // Given
        val holiday = testHolidays[0]
        coEvery { holidayDAO.get(1L) } returns holiday

        // When
        val result = repository.getHoliday(1)

        // Then
        assertNotNull(result)
        assertEquals("生日", result?.title)
        coVerify { holidayDAO.get(1L) }
    }

    @Test
    fun `getHoliday - 不存在时返回 null`() = runTest {
        // Given
        coEvery { holidayDAO.get(999L) } returns null

        // When
        val result = repository.getHoliday(999)

        // Then
        assertNull(result)
        coVerify { holidayDAO.get(999L) }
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

        // When
        repository.insertHoliday(newHoliday)

        // Then
        coVerify { holidayDAO.insert(newHoliday) }
    }

    @Test
    fun `updateHoliday - 调用 DAO 更新`() = runTest {
        // Given
        val holiday = testHolidays[0].copy(title = "更新后的生日")

        // When
        repository.updateHoliday(holiday)

        // Then
        coVerify { holidayDAO.update(holiday) }
    }

    @Test
    fun `deleteHoliday - 调用 DAO 删除`() = runTest {
        // Given
        val holiday = testHolidays[0]

        // When
        repository.deleteHoliday(holiday)

        // Then
        coVerify { holidayDAO.delete(holiday) }
    }

    @Test
    fun `deleteHolidaysByIds - 调用 DAO 批量删除`() = runTest {
        // When
        repository.deleteHolidaysByIds(listOf(1L, 2L))

        // Then
        coVerify { holidayDAO.deleteByIds(listOf(1L, 2L)) }
    }

    @Test
    fun `getAllSync - 返回数据库中的所有节假日`() = runTest {
        // Given
        coEvery { holidayDAO.getAllSync() } returns testHolidays

        // When
        val result = repository.getAllSync()

        // Then
        assertEquals(2, result.size)
        coVerify { holidayDAO.getAllSync() }
    }

    @Test
    fun `getBySyncId - 存在时返回节假日`() = runTest {
        // Given
        val holiday = testHolidays[0].copy(syncId = "sync-001")
        coEvery { holidayDAO.getBySyncId("sync-001") } returns holiday

        // When
        val result = repository.getBySyncId("sync-001")

        // Then
        assertNotNull(result)
        assertEquals("生日", result?.title)
        coVerify { holidayDAO.getBySyncId("sync-001") }
    }

    @Test
    fun `getBySyncId - 不存在时返回 null`() = runTest {
        // Given
        coEvery { holidayDAO.getBySyncId("nonexistent") } returns null

        // When
        val result = repository.getBySyncId("nonexistent")

        // Then
        assertNull(result)
        coVerify { holidayDAO.getBySyncId("nonexistent") }
    }

    @Test
    fun `count - 返回数据库中的节假日总数`() = runTest {
        // Given
        coEvery { holidayDAO.count() } returns 42

        // When
        val result = repository.count()

        // Then
        assertEquals(42, result)
        coVerify { holidayDAO.count() }
    }

    @Test
    fun `deleteAll - 调用 DAO 删除所有`() = runTest {
        // When
        repository.deleteAll()

        // Then
        coVerify { holidayDAO.deleteAll() }
    }

    @Test
    fun `insertHolidayReturning - 插入后通过 syncId 查找`() = runTest {
        // Given
        val holiday = Holiday(
            id = 0,
            title = "新节日",
            year = 2025,
            month = 12,
            day = 25,
            calendarType = CalendarType.SOLAR,
            syncId = "sync-new"
        )
        val persisted = holiday.copy(id = 100L)
        coEvery { holidayDAO.insert(any()) } returns Unit
        coEvery { holidayDAO.getBySyncId("sync-new") } returns persisted

        // When
        val result = repository.insertHolidayReturning(holiday)

        // Then
        assertNotNull(result)
        assertEquals(100L, result?.id)
        coVerify { holidayDAO.insert(holiday.copy(id = 0)) }
        coVerify { holidayDAO.getBySyncId("sync-new") }
    }

    @Test
    fun `syncMerge - 调用 DAO 同步合并`() = runTest {
        // Given
        val incoming = listOf(
            Holiday(id = 0, title = "同步节日", calendarType = CalendarType.SOLAR, syncId = "sync-1"),
            Holiday(id = 0, title = "另一个", calendarType = CalendarType.LUNAR, syncId = "sync-2")
        )

        // When
        repository.syncMerge(incoming)

        // Then
        coVerify { holidayDAO.syncMerge(incoming) }
    }

    @Test
    fun `getTagIdsForHoliday - 返回标签 ID 列表`() = runTest {
        // Given
        val tagIds = listOf(10L, 20L)
        coEvery { relationDAO.getTagIdsByHolidayId(1L) } returns tagIds

        // When
        val result = repository.getTagIdsForHoliday(1)

        // Then
        assertEquals(tagIds, result)
        coVerify { relationDAO.getTagIdsByHolidayId(1L) }
    }

    @Test
    fun `setTagsForHoliday - 替换标签`() = runTest {
        // When
        repository.setTagsForHoliday(1L, listOf(10L, 20L, 30L))

        // Then
        coVerify { relationDAO.replaceTagsForHoliday(1L, listOf(10L, 20L, 30L)) }
    }

    @Test
    fun `getHolidaysByTagIds - 空标签列表返回所有节假日`() = runTest {
        // Given
        coEvery { holidayDAO.getAllSync() } returns testHolidays

        // When
        val result = repository.getHolidaysByTagIds(emptyList())

        // Then
        assertEquals(2, result.size)
        coVerify { holidayDAO.getAllSync() }
    }

    @Test
    fun `getHolidaysByTagIds - 多标签交集筛选`() = runTest {
        // Given
        val holiday1 = testHolidays[0]
        val holiday2 = testHolidays[1]

        // 两个标签都关联了 holiday1
        coEvery { relationDAO.getHolidayIdsByTagId(1L) } returns listOf(holiday1.id)
        coEvery { relationDAO.getHolidayIdsByTagId(2L) } returns listOf(holiday1.id)
        coEvery { holidayDAO.get(holiday1.id) } returns holiday1

        // When
        val result = repository.getHolidaysByTagIds(listOf(1L, 2L))

        // Then
        assertEquals(1, result.size)
        assertEquals("生日", result[0].title)

        coVerify { relationDAO.getHolidayIdsByTagId(1L) }
        coVerify { relationDAO.getHolidayIdsByTagId(2L) }
    }

    @Test
    fun `getHolidaysByTagIds - 无交集返回空列表`() = runTest {
        // Given
        coEvery { relationDAO.getHolidayIdsByTagId(1L) } returns listOf(100L)
        coEvery { relationDAO.getHolidayIdsByTagId(2L) } returns listOf(200L)

        // When
        val result = repository.getHolidaysByTagIds(listOf(1L, 2L))

        // Then
        assertTrue(result.isEmpty())
    }

    @Test
    fun `getReportData - 返回完整报表数据`() = runTest {
        // Given
        coEvery { holidayDAO.count() } returns 2
        coEvery { holidayDAO.countByMonth() } returns emptyList()
        coEvery { holidayDAO.countByCalendarType() } returns emptyList()
        coEvery { holidayDAO.countByRepeatType() } returns emptyList()
        coEvery { tagDAO.count() } returns 1
        coEvery { holidayDAO.getAllWithDate() } returns testHolidays
        coEvery { relationDAO.countByTagType() } returns emptyList()
        coEvery { relationDAO.getAllSync() } returns emptyList()
        coEvery { relationDAO.getTagIdsByHolidayId(any()) } returns emptyList()
        coEvery { calendarService.calculateDistance(any(), any(), any(), any()) } returns 0
        coEvery { calendarService.calculateDistance(any(), any(), any(), any(), any(), any(), any(), any()) } returns 0
        coEvery { calendarService.toDateString(any(), any(), any(), any()) } returns "6月15日"

        // When
        val result = repository.getReportData()

        // Then
        assertNotNull(result)
        assertEquals(2, result.totalCount)
        assertEquals(1, result.tagCount)
        assertEquals(2, result.yearlyTimeline.size)

        coVerify { holidayDAO.count() }
        coVerify { holidayDAO.countByMonth() }
        coVerify { holidayDAO.countByCalendarType() }
        coVerify { holidayDAO.countByRepeatType() }
        coVerify { tagDAO.count() }
        coVerify { relationDAO.countByTagType() }
        coVerify { relationDAO.getTagIdsByHolidayId(any()) }
        coVerify { holidayDAO.getAllWithDate() }
    }

    @Test
    fun `getReportDataByTagIds - 空标签集委托给 getReportData`() = runTest {
        // Given
        coEvery { holidayDAO.count() } returns 2
        coEvery { holidayDAO.countByMonth() } returns emptyList()
        coEvery { holidayDAO.countByCalendarType() } returns emptyList()
        coEvery { holidayDAO.countByRepeatType() } returns emptyList()
        coEvery { tagDAO.count() } returns 1
        coEvery { holidayDAO.getAllWithDate() } returns testHolidays
        coEvery { relationDAO.countByTagType() } returns emptyList()
        coEvery { relationDAO.getAllSync() } returns emptyList()
        coEvery { relationDAO.getTagIdsByHolidayId(any()) } returns emptyList()
        coEvery { calendarService.calculateDistance(any(), any(), any(), any()) } returns 0
        coEvery { calendarService.calculateDistance(any(), any(), any(), any(), any(), any(), any(), any()) } returns 0
        coEvery { calendarService.toDateString(any(), any(), any(), any()) } returns "6月15日"

        // When
        val result = repository.getReportDataByTagIds(emptySet())

        // Then
        assertNotNull(result)
        assertEquals(2, result.totalCount)
    }

    @Test
    fun `getReportDataByTagIds - 按标签筛选报表`() = runTest {
        // Given
        val holiday1 = testHolidays[0]
        val holiday2 = testHolidays[1]

        coEvery { relationDAO.getHolidayIdsByTagId(1L) } returns listOf(holiday1.id)
        coEvery { relationDAO.getTagIdsByHolidayId(any()) } returns emptyList()
        coEvery { holidayDAO.getAllSync() } returns testHolidays
        coEvery { relationDAO.getAllSync() } returns emptyList()
        coEvery { calendarService.calculateDistance(any(), any(), any(), any()) } returns 0
        coEvery { calendarService.calculateDistance(any(), any(), any(), any(), any(), any(), any(), any()) } returns 0
        coEvery { calendarService.toDateString(any(), any(), any(), any()) } returns "6月15日"

        // When
        val result = repository.getReportDataByTagIds(setOf(1L))

        // Then
        assertNotNull(result)
        assertEquals(1, result.totalCount)
    }

    @Test
    fun `getHolidaysWithVirtual - 关闭虚拟节日时只返回数据库数据并排序`() = runTest {
        // Given
        val prefs = mockk<Preferences>()
        every { prefs.contains<Boolean>(Constants.Settings.showSolarTermsKey) } returns false
        every { prefs.contains<Boolean>(Constants.Settings.showChineseFestivalsKey) } returns false
        every { prefs[Constants.Settings.showSolarTermsKey] } returns false
        every { prefs[Constants.Settings.showChineseFestivalsKey] } returns false
        every { dataStore.data } returns flowOf(prefs)
        coEvery { holidayDAO.getAll() } returns flowOf(testHolidays)
        coEvery { calendarService.calculateDistance(any(), any(), any(), any()) } returns 0

        // When
        val result = repository.getHolidaysWithVirtual().first()

        // Then
        assertEquals(2, result.holidays.size)
        coVerify { holidayDAO.getAll() }
    }

    @Test
    fun `getHolidaysWithVirtual - 启用节气时添加虚拟节假日`() = runTest {
        // Given
        val prefs = mockk<Preferences>()
        every { prefs.contains<Boolean>(Constants.Settings.showSolarTermsKey) } returns true
        every { prefs[Constants.Settings.showSolarTermsKey] } returns true
        every { prefs.contains<Boolean>(Constants.Settings.showChineseFestivalsKey) } returns false
        every { prefs[Constants.Settings.showChineseFestivalsKey] } returns false
        every { dataStore.data } returns flowOf(prefs)
        coEvery { holidayDAO.getAll() } returns flowOf(testHolidays)
        coEvery { calendarService.calculateDistance(any(), any(), any(), any()) } returns 0

        // When
        val result = repository.getHolidaysWithVirtual().first()

        // Then
        // 数据库节假日 + 节气虚拟节假日
        assertTrue(result.holidays.size > 2)
        coVerify { holidayDAO.getAll() }
    }

    @Test
    fun `getHolidaysWithVirtual - 启用中国节日时添加虚拟节假日`() = runTest {
        // Given
        val prefs = mockk<Preferences>()
        every { prefs.contains<Boolean>(Constants.Settings.showSolarTermsKey) } returns false
        every { prefs[Constants.Settings.showSolarTermsKey] } returns false
        every { prefs.contains<Boolean>(Constants.Settings.showChineseFestivalsKey) } returns true
        every { prefs[Constants.Settings.showChineseFestivalsKey] } returns true
        every { dataStore.data } returns flowOf(prefs)
        coEvery { holidayDAO.getAll() } returns flowOf(testHolidays)
        coEvery { calendarService.calculateDistance(any(), any(), any(), any()) } returns 0

        // When
        val result = repository.getHolidaysWithVirtual().first()

        // Then
        // 数据库节假日 + 中国节日虚拟节假日
        assertTrue(result.holidays.size > 2)
        coVerify { holidayDAO.getAll() }
    }
}
