package com.morningzeng.ktools.dao

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.morningzeng.ktools.config.DatabaseConfig
import com.morningzeng.ktools.model.entity.SyncHistory
import com.morningzeng.ktools.model.seal.MergeMode
import com.morningzeng.ktools.model.seal.SyncDirection
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * SyncHistoryDAO 集成测试
 *
 * @author Morning Zeng
 * @since 2026-07-14
 */
@RunWith(AndroidJUnit4::class)
class SyncHistoryDAOTest {

    private lateinit var database: DatabaseConfig
    private lateinit var syncHistoryDAO: SyncHistoryDAO

    @Before
    fun setup() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, DatabaseConfig::class.java)
            .allowMainThreadQueries()
            .build()
        syncHistoryDAO = database.syncHistoryDAO()
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun insertThenGetAll() = runTest {
        // Given
        val now = System.currentTimeMillis()
        val history = SyncHistory(
            timestamp = now,
            remoteDeviceName = "Test Device",
            direction = SyncDirection.SENT,
            mergeMode = MergeMode.INCREMENTAL,
            holidaysAdded = 5,
            holidaysUpdated = 2,
            holidaysSkipped = 1
        )

        // When
        syncHistoryDAO.insert(history)
        val all = syncHistoryDAO.getAll().first()

        // Then
        assertEquals(1, all.size)
        assertEquals("Test Device", all[0].remoteDeviceName)
        assertEquals(SyncDirection.SENT, all[0].direction)
        assertEquals(5, all[0].holidaysAdded)
    }

    @Test
    fun getRecent_returnsLimitedCount() = runTest {
        // Given
        val now = System.currentTimeMillis()
        repeat(5) { i ->
            syncHistoryDAO.insert(
                SyncHistory(
                    timestamp = now + i,
                    remoteDeviceName = "Device $i",
                    direction = SyncDirection.SENT,
                    mergeMode = MergeMode.INCREMENTAL,
                    holidaysAdded = i
                )
            )
        }

        // When
        val recent = syncHistoryDAO.getRecent(3)

        // Then
        assertEquals(3, recent.size)
        // 应该是最新的 3 条（按时间戳降序）
        assertEquals("Device 4", recent[0].remoteDeviceName)
        assertEquals("Device 3", recent[1].remoteDeviceName)
        assertEquals("Device 2", recent[2].remoteDeviceName)
    }

    @Test
    fun deleteOlderThan_removesOldRecords() = runTest {
        // Given
        val now = System.currentTimeMillis()
        syncHistoryDAO.insert(
            SyncHistory(timestamp = now - 86400000 * 40, direction = SyncDirection.SENT, mergeMode = MergeMode.INCREMENTAL, remoteDeviceName = "Old")
        )
        syncHistoryDAO.insert(
            SyncHistory(timestamp = now - 1000, direction = SyncDirection.SENT, mergeMode = MergeMode.INCREMENTAL, remoteDeviceName = "Recent")
        )

        // When：删除 30 天前的记录
        val cutoff = now - 86400000L * 30
        val deleted = syncHistoryDAO.deleteOlderThan(cutoff)

        // Then
        assertEquals(1, deleted)
        val remaining = syncHistoryDAO.getAll().first()
        assertEquals(1, remaining.size)
        assertEquals("Recent", remaining[0].remoteDeviceName)
    }
}
