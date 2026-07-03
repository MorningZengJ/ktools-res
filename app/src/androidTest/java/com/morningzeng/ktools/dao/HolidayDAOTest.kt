package com.morningzeng.ktools.dao

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.morningzeng.ktools.config.DatabaseConfig
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.model.entity.Holiday
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * HolidayDAO 集成测试
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
@RunWith(AndroidJUnit4::class)
class HolidayDAOTest {

    private lateinit var database: DatabaseConfig
    private lateinit var holidayDAO: HolidayDAO

    @Before
    fun setup() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, DatabaseConfig::class.java)
            .allowMainThreadQueries()
            .build()
        holidayDAO = database.holidayDAO()
    }

    @After
    fun teardown() {
        database.close()
    }

    // ========== 插入与查询 ==========

    @Test
    fun insertThenGet() = runTest {
        // Given
        val holiday = Holiday.new(
            title = "Birthday",
            year = 1990,
            month = 6,
            day = 15,
            calendarType = CalendarType.SOLAR
        )

        // When
        holidayDAO.insert(holiday)
        val retrieved = holidayDAO.get(1)

        // Then
        assertNotNull(retrieved)
        assertEquals("Birthday", retrieved?.title)
        assertEquals(1990, retrieved?.year)
        assertEquals(6, retrieved?.month)
        assertEquals(15, retrieved?.day)
        assertEquals(CalendarType.SOLAR, retrieved?.calendarType)
    }

    @Test
    fun insertMultipleThenGetAll() = runTest {
        // Given
        val holidays = listOf(
            Holiday.new(title = "Birthday", year = null, month = 6, day = 15, calendarType = CalendarType.SOLAR),
            Holiday.new(title = "Christmas", year = null, month = 12, day = 25, calendarType = CalendarType.SOLAR),
            Holiday.new(title = "New Year", year = null, month = 1, day = 1, calendarType = CalendarType.SOLAR)
        )

        // When
        holidays.forEach { holidayDAO.insert(it) }
        val allHolidays = holidayDAO.getAll().first()

        // Then
        assertEquals(3, allHolidays.size)
    }

    @Test
    fun getAllSync_returnsAllRecords() = runTest {
        // Given
        val holidays = listOf(
            Holiday.new(title = "Birthday", year = null, month = 6, day = 15, calendarType = CalendarType.SOLAR),
            Holiday.new(title = "Christmas", year = null, month = 12, day = 25, calendarType = CalendarType.SOLAR)
        )
        holidays.forEach { holidayDAO.insert(it) }

        // When
        val allHolidays = holidayDAO.getAllSync()

        // Then
        assertEquals(2, allHolidays.size)
    }

    @Test
    fun getAllWithDate_onlyReturnsRecordsWithDate() = runTest {
        // Given
        val holidays = listOf(
            Holiday.new(title = "Birthday", year = 1990, month = 6, day = 15, calendarType = CalendarType.SOLAR),
            Holiday.new(title = "No Date", year = null, month = null, day = null, calendarType = CalendarType.SOLAR)
        )
        holidays.forEach { holidayDAO.insert(it) }

        // When
        val result = holidayDAO.getAllWithDate()

        // Then
        assertEquals(1, result.size)
        assertEquals("Birthday", result[0].title)
    }

    @Test
    fun get_nonExistentId_returnsNull() = runTest {
        // When
        val retrieved = holidayDAO.get(999)

        // Then
        assertNull(retrieved)
    }

    // ========== 搜索 ==========

    @Test
    fun searchByTitle_matchingKeyword_returnsMatches() = runTest {
        // Given
        val holidays = listOf(
            Holiday.new(title = "Birthday", year = null, month = 6, day = 15, calendarType = CalendarType.SOLAR),
            Holiday.new(title = "Birthday Party", year = null, month = 7, day = 20, calendarType = CalendarType.SOLAR),
            Holiday.new(title = "Christmas", year = null, month = 12, day = 25, calendarType = CalendarType.SOLAR)
        )
        holidays.forEach { holidayDAO.insert(it) }

        // When
        val result = holidayDAO.searchByTitle("Birthday").first()

        // Then
        assertEquals(2, result.size)
    }

    // ========== 按 syncId 查询 ==========

    @Test
    fun getBySyncId_existingSyncId_returnsRecord() = runTest {
        // Given
        val holiday = Holiday.new(
            title = "Birthday",
            year = null,
            month = 6,
            day = 15,
            calendarType = CalendarType.SOLAR
        )
        holidayDAO.insert(holiday)
        val inserted = holidayDAO.get(1)!!
        val syncId = inserted.syncId

        // When
        val retrieved = holidayDAO.getBySyncId(syncId)

        // Then
        assertNotNull(retrieved)
        assertEquals("Birthday", retrieved!!.title)
    }

    @Test
    fun getWithoutSyncId_emptySyncId_returnsRecord() = runTest {
        // Given
        val holiday = Holiday(
            id = 0,
            title = "No Sync",
            month = 6,
            day = 15,
            calendarType = CalendarType.SOLAR,
            syncId = "",
            updatedAt = 0L
        )
        holidayDAO.insert(holiday)

        // When
        val result = holidayDAO.getWithoutSyncId()

        // Then
        assertEquals(1, result.size)
        assertEquals("No Sync", result[0].title)
    }

    // ========== 更新 ==========

    @Test
    fun update_titleChanged_persistsUpdate() = runTest {
        // Given
        val holiday = Holiday.new(title = "Birthday", year = null, month = 6, day = 15, calendarType = CalendarType.SOLAR)
        holidayDAO.insert(holiday)
        val inserted = holidayDAO.get(1)!!

        // When
        val updated = inserted.copy(title = "My Birthday")
        holidayDAO.update(updated)
        val retrieved = holidayDAO.get(1)!!

        // Then
        assertEquals("My Birthday", retrieved.title)
    }

    // ========== 删除 ==========

    @Test
    fun delete_existingRecord_returnsNullAfter() = runTest {
        // Given
        val holiday = Holiday.new(title = "Birthday", year = null, month = 6, day = 15, calendarType = CalendarType.SOLAR)
        holidayDAO.insert(holiday)
        val inserted = holidayDAO.get(1)!!

        // When
        holidayDAO.delete(inserted)
        val retrieved = holidayDAO.get(1)

        // Then
        assertNull(retrieved)
    }

    @Test
    fun deleteAll_afterClear_getAllReturnsEmpty() = runTest {
        // Given
        val holidays = listOf(
            Holiday.new(title = "Birthday", year = null, month = 6, day = 15, calendarType = CalendarType.SOLAR),
            Holiday.new(title = "Christmas", year = null, month = 12, day = 25, calendarType = CalendarType.SOLAR)
        )
        holidays.forEach { holidayDAO.insert(it) }

        // When
        holidayDAO.deleteAll()
        val allHolidays = holidayDAO.getAll().first()

        // Then
        assertTrue(allHolidays.isEmpty())
    }

    @Test
    fun deleteByIds_selectedIds_removesOnlyThose() = runTest {
        // Given
        val holidays = listOf(
            Holiday.new(title = "A", year = null, month = 1, day = 1, calendarType = CalendarType.SOLAR),
            Holiday.new(title = "B", year = null, month = 2, day = 2, calendarType = CalendarType.SOLAR),
            Holiday.new(title = "C", year = null, month = 3, day = 3, calendarType = CalendarType.SOLAR)
        )
        holidayDAO.insertAll(holidays)

        // When
        holidayDAO.deleteByIds(listOf(1, 3))
        val remaining = holidayDAO.getAll().first()

        // Then
        assertEquals(1, remaining.size)
        assertEquals("B", remaining[0].title)
    }

    // ========== 计数 ==========

    @Test
    fun count_insertedRecords_returnsCorrectCount() = runTest {
        // Given
        val holidays = listOf(
            Holiday.new(title = "Birthday", year = null, month = 6, day = 15, calendarType = CalendarType.SOLAR),
            Holiday.new(title = "Christmas", year = null, month = 12, day = 25, calendarType = CalendarType.SOLAR)
        )
        holidays.forEach { holidayDAO.insert(it) }

        // When
        val count = holidayDAO.count()

        // Then
        assertEquals(2, count)
    }

    // ========== 导入 ==========

    @Test
    fun importAll_clearsOldAndInsertsNew() = runTest {
        // Given
        val existing = listOf(
            Holiday.new(title = "Old Holiday", year = null, month = 1, day = 1, calendarType = CalendarType.SOLAR)
        )
        existing.forEach { holidayDAO.insert(it) }

        // When
        val newHolidays = listOf(
            Holiday.new(title = "New Birthday", year = null, month = 6, day = 15, calendarType = CalendarType.SOLAR),
            Holiday.new(title = "New Christmas", year = null, month = 12, day = 25, calendarType = CalendarType.SOLAR)
        )
        holidayDAO.importAll(newHolidays)
        val allHolidays = holidayDAO.getAll().first()

        // Then
        assertEquals(2, allHolidays.size)
        assertTrue(allHolidays.any { it.title == "New Birthday" })
        assertTrue(allHolidays.any { it.title == "New Christmas" })
        assertFalse(allHolidays.any { it.title == "Old Holiday" })
    }

    // ========== 批量插入与 Replace ==========

    @Test
    fun insertAll_multipleRecords_insertsAll() = runTest {
        // Given
        val holidays = listOf(
            Holiday.new(title = "Birthday", year = null, month = 6, day = 15, calendarType = CalendarType.SOLAR),
            Holiday.new(title = "Christmas", year = null, month = 12, day = 25, calendarType = CalendarType.SOLAR),
            Holiday.new(title = "New Year", year = null, month = 1, day = 1, calendarType = CalendarType.SOLAR)
        )

        // When
        holidayDAO.insertAll(holidays)
        val allHolidays = holidayDAO.getAll().first()

        // Then
        assertEquals(3, allHolidays.size)
    }

    @Test
    fun insert_sameId_replaceStrategy_overwritesOld() = runTest {
        // Given
        val holiday1 = Holiday(
            id = 1,
            title = "Birthday",
            month = 6,
            day = 15,
            calendarType = CalendarType.SOLAR,
            syncId = "sync-1",
            updatedAt = 1000L
        )
        val holiday2 = Holiday(
            id = 1,
            title = "Updated Birthday",
            month = 7,
            day = 20,
            calendarType = CalendarType.SOLAR,
            syncId = "sync-1",
            updatedAt = 2000L
        )

        // When
        holidayDAO.insert(holiday1)
        holidayDAO.insert(holiday2)
        val retrieved = holidayDAO.get(1)

        // Then
        assertNotNull(retrieved)
        assertEquals("Updated Birthday", retrieved?.title)
        assertEquals(7, retrieved?.month)
    }

    // ========== 同步合并 ==========

    @Test
    fun syncMerge_newRecord_insertsAndUpdatedRecordOverwrites() = runTest {
        // Given: 本地已存在一条记录
        val local = Holiday.new(
            title = "Local Birthday",
            year = null,
            month = 6,
            day = 15,
            calendarType = CalendarType.SOLAR
        )
        holidayDAO.insert(local)
        val inserted = holidayDAO.get(1)!!
        val localSyncId = inserted.syncId

        // 远端记录：同一 syncId 但 updatedAt 更新 → 应覆盖
        val remoteUpdated = Holiday(
            id = 0,
            title = "Remote Updated Birthday",
            month = 6,
            day = 16,
            calendarType = CalendarType.SOLAR,
            syncId = localSyncId,
            updatedAt = inserted.updatedAt + 1000
        )

        // 远端新记录：不同 syncId → 应插入
        val remoteNew = Holiday.new(
            title = "Remote New",
            year = null,
            month = 12,
            day = 25,
            calendarType = CalendarType.SOLAR
        )

        // When
        holidayDAO.syncMerge(listOf(remoteUpdated, remoteNew))
        val allHolidays = holidayDAO.getAll().first()

        // Then
        assertEquals(2, allHolidays.size)
        val updatedRecord = allHolidays.find { it.syncId == localSyncId }
        assertNotNull(updatedRecord)
        assertEquals("Remote Updated Birthday", updatedRecord?.title)
        assertEquals(6, updatedRecord?.month)
        assertEquals(16, updatedRecord?.day)
    }

    @Test
    fun syncMerge_remoteOlder_skipsOverwrite() = runTest {
        // Given: 本地已存在一条记录，updatedAt 较大
        val local = Holiday.new(
            title = "Local Birthday",
            year = null,
            month = 6,
            day = 15,
            calendarType = CalendarType.SOLAR
        )
        holidayDAO.insert(local)
        val inserted = holidayDAO.get(1)!!
        val localSyncId = inserted.syncId

        // 远端记录：同一 syncId 但 updatedAt 更旧 → 应跳过
        val remoteOlder = Holiday(
            id = 0,
            title = "Remote Older",
            month = 6,
            day = 10,
            calendarType = CalendarType.SOLAR,
            syncId = localSyncId,
            updatedAt = inserted.updatedAt - 1000
        )

        // When
        holidayDAO.syncMerge(listOf(remoteOlder))
        val retrieved = holidayDAO.get(1)!!

        // Then
        assertEquals("Local Birthday", retrieved.title)
        assertEquals(15, retrieved.day)
    }

    // ========== 报表查询 ==========

    @Test
    fun countByMonth_groupsByMonth() = runTest {
        // Given
        val holidays = listOf(
            Holiday.new(title = "A", year = null, month = 1, day = 1, calendarType = CalendarType.SOLAR),
            Holiday.new(title = "B", year = null, month = 1, day = 2, calendarType = CalendarType.SOLAR),
            Holiday.new(title = "C", year = null, month = 6, day = 15, calendarType = CalendarType.SOLAR)
        )
        holidayDAO.insertAll(holidays)

        // When
        val result = holidayDAO.countByMonth()

        // Then
        assertEquals(2, result.size)
        val january = result.find { it.month == 1 }
        assertNotNull(january)
        assertEquals(2, january?.count)
    }

    @Test
    fun countByCalendarType_groupsByType() = runTest {
        // Given
        val holidays = listOf(
            Holiday.new(title = "A", year = null, month = 1, day = 1, calendarType = CalendarType.SOLAR),
            Holiday.new(title = "B", year = null, month = 1, day = 1, calendarType = CalendarType.LUNAR),
            Holiday.new(title = "C", year = null, month = 1, day = 1, calendarType = CalendarType.SOLAR)
        )
        holidayDAO.insertAll(holidays)

        // When
        val result = holidayDAO.countByCalendarType()

        // Then
        assertEquals(2, result.size)
        val solar = result.find { it.calendarType == CalendarType.SOLAR }
        assertNotNull(solar)
        assertEquals(2, solar?.count)
    }
}
