package com.morningzeng.ktools.dao

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.morningzeng.ktools.config.DatabaseConfig
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.HolidayType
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

    @Test
    fun insertAndGetHoliday() = runTest {
        val holiday = Holiday(
            title = "Birthday",
            year = 1990,
            month = 6,
            day = 15,
            holidayType = HolidayType.BIRTHDAY,
            calendarType = CalendarType.SOLAR
        )
        holidayDAO.insert(holiday)
        val retrieved = holidayDAO.get(1)
        assertNotNull(retrieved)
        assertEquals("Birthday", retrieved?.title)
        assertEquals(1990, retrieved?.year)
        assertEquals(6, retrieved?.month)
        assertEquals(15, retrieved?.day)
    }

    @Test
    fun insertMultipleAndGetAll() = runTest {
        val holidays = listOf(
            Holiday(title = "Birthday", month = 6, day = 15, holidayType = HolidayType.BIRTHDAY),
            Holiday(title = "Christmas", month = 12, day = 25, holidayType = HolidayType.OTHER_FESTIVAL),
            Holiday(title = "New Year", month = 1, day = 1, holidayType = HolidayType.OTHER_FESTIVAL)
        )
        holidays.forEach { holidayDAO.insert(it) }
        val allHolidays = holidayDAO.getAll().first()
        assertEquals(3, allHolidays.size)
    }

    @Test
    fun updateHoliday() = runTest {
        val holiday = Holiday(title = "Birthday", month = 6, day = 15)
        holidayDAO.insert(holiday)
        val inserted = holidayDAO.get(1)!!
        val updated = inserted.copy(title = "My Birthday")
        holidayDAO.update(updated)
        val retrieved = holidayDAO.get(1)!!
        assertEquals("My Birthday", retrieved.title)
    }

    @Test
    fun deleteHoliday() = runTest {
        val holiday = Holiday(title = "Birthday", month = 6, day = 15)
        holidayDAO.insert(holiday)
        val inserted = holidayDAO.get(1)!!
        holidayDAO.delete(inserted)
        val retrieved = holidayDAO.get(1)
        assertNull(retrieved)
    }

    @Test
    fun deleteAll() = runTest {
        val holidays = listOf(
            Holiday(title = "Birthday", month = 6, day = 15),
            Holiday(title = "Christmas", month = 12, day = 25)
        )
        holidays.forEach { holidayDAO.insert(it) }
        holidayDAO.deleteAll()
        val allHolidays = holidayDAO.getAll().first()
        assertTrue(allHolidays.isEmpty())
    }

    @Test
    fun insertAll() = runTest {
        val holidays = listOf(
            Holiday(title = "Birthday", month = 6, day = 15),
            Holiday(title = "Christmas", month = 12, day = 25),
            Holiday(title = "New Year", month = 1, day = 1)
        )
        holidayDAO.insertAll(holidays)
        val allHolidays = holidayDAO.getAll().first()
        assertEquals(3, allHolidays.size)
    }

    @Test
    fun importAll() = runTest {
        // 先插入一些数据
        val existingHolidays = listOf(
            Holiday(title = "Old Holiday", month = 1, day = 1)
        )
        existingHolidays.forEach { holidayDAO.insert(it) }

        // 导入新数据（应该清空旧数据）
        val newHolidays = listOf(
            Holiday(title = "New Birthday", month = 6, day = 15),
            Holiday(title = "New Christmas", month = 12, day = 25)
        )
        holidayDAO.importAll(newHolidays)

        val allHolidays = holidayDAO.getAll().first()
        assertEquals(2, allHolidays.size)
        assertTrue(allHolidays.any { it.title == "New Birthday" })
        assertTrue(allHolidays.any { it.title == "New Christmas" })
        assertFalse(allHolidays.any { it.title == "Old Holiday" })
    }

    @Test
    fun count() = runTest {
        val holidays = listOf(
            Holiday(title = "Birthday", month = 6, day = 15),
            Holiday(title = "Christmas", month = 12, day = 25)
        )
        holidays.forEach { holidayDAO.insert(it) }
        val count = holidayDAO.count()
        assertEquals(2, count)
    }

    @Test
    fun getNonExistentHoliday() = runTest {
        val retrieved = holidayDAO.get(999)
        assertNull(retrieved)
    }

    @Test
    fun insertWithReplace() = runTest {
        val holiday1 = Holiday(id = 1, title = "Birthday", month = 6, day = 15)
        val holiday2 = Holiday(id = 1, title = "Updated Birthday", month = 7, day = 20)
        holidayDAO.insert(holiday1)
        holidayDAO.insert(holiday2)
        val retrieved = holidayDAO.get(1)
        assertNotNull(retrieved)
        assertEquals("Updated Birthday", retrieved?.title)
        assertEquals(7, retrieved?.month)
    }
}
