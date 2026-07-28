package com.morningzeng.ktools.service

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.morningzeng.ktools.dao.CheckinAuthDAO
import com.morningzeng.ktools.dao.HolidayDAO
import com.morningzeng.ktools.dao.HolidayTagRelationDAO
import com.morningzeng.ktools.dao.TagDAO
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.TagType
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.dto.AIServiceConfigDTO
import com.morningzeng.ktools.model.dto.BackupData
import com.morningzeng.ktools.model.dto.ExportOptions
import com.morningzeng.ktools.model.dto.JustMySocksConfigDTO
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.model.entity.HolidayTagRelation
import com.morningzeng.ktools.model.ProfileData
import com.morningzeng.ktools.service.repository.AIServiceRepository
import com.morningzeng.ktools.service.repository.CheckinRepository
import com.morningzeng.ktools.service.repository.HolidayRepository
import com.morningzeng.ktools.service.repository.PreferencesRepository
import com.morningzeng.ktools.service.repository.TagRepository
import com.morningzeng.ktools.service.repository.WatchlistRepository
import com.morningzeng.ktools.utils.MoshiUtils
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
 * DataExportService 单元测试
 *
 * @author Morning Zeng
 * @since 2026-07-13
 */
class DataExportServiceTest {

    @MockK
    private lateinit var context: android.content.Context

    @MockK
    private lateinit var holidayRepository: HolidayRepository

    @MockK
    private lateinit var tagRepository: TagRepository

    @MockK
    private lateinit var preferencesRepository: PreferencesRepository

    @MockK
    private lateinit var checkinRepository: CheckinRepository

    @MockK
    private lateinit var aiServiceRepository: AIServiceRepository

    @MockK
    private lateinit var watchlistRepository: WatchlistRepository

    @MockK
    private lateinit var dataStore: DataStore<Preferences>

    @MockK
    private lateinit var contentResolver: android.content.ContentResolver

    @MockK
    private lateinit var outputStream: java.io.OutputStream

    private lateinit var service: DataExportService

    private val testHoliday = Holiday(
        id = 1,
        title = "测试节日",
        year = 2025,
        month = 6,
        day = 15,
        calendarType = CalendarType.SOLAR,
        syncId = "sync-1",
        updatedAt = 1700000000000
    )

    private val testTag = HolidayTag(id = 1, name = "喜庆", type = TagType.JOYFUL)

    @Before
    fun setup() {
        MockKAnnotations.init(this, relaxUnitFun = true)
        every { dataStore.data } returns flowOf(emptyPreferences())
        every { preferencesRepository.profileData } returns flowOf(ProfileData())
        every { context.contentResolver } returns contentResolver
        every { contentResolver.insert(any(), any()) } returns mockk(relaxed = true)
        every { contentResolver.openOutputStream(any()) } returns outputStream
        coEvery { holidayRepository.getAllSync() } returns emptyList()
        coEvery { tagRepository.getAllTagsSync() } returns emptyList()
        coEvery { tagRepository.getAllRelationsSync() } returns emptyList()
        coEvery { checkinRepository.getAllSites() } returns emptyList()
        coEvery { aiServiceRepository.getConfigs() } returns emptyList()

        service = DataExportService(
            context = context,
            holidayRepository = holidayRepository,
            tagRepository = tagRepository,
            preferencesRepository = preferencesRepository,
            checkinRepository = checkinRepository,
            aiServiceRepository = aiServiceRepository,
            watchlistRepository = watchlistRepository,
            dataStore = dataStore
        )
    }

    @Test
    fun `ExportOptions default includes all`() {
        val options = ExportOptions()
        assertTrue(options.includeHolidays)
        assertTrue(options.includeTags)
        assertTrue(options.includeSocksConfig)
        assertTrue(options.includeCheckin)
        assertTrue(options.includeProfile)
        assertTrue(options.includeSettings)
        assertTrue(options.includeAIConfigs)
    }

    @Test
    fun `ExportOptions selective export`() {
        val options = ExportOptions(
            includeHolidays = true,
            includeTags = false,
            includeSocksConfig = true,
        )
        assertTrue(options.includeHolidays)
        assertFalse(options.includeTags)
        assertTrue(options.includeSocksConfig)
        assertTrue(options.includeCheckin) // default is true
    }

    @Test
    fun `ExportOptions hasAnySelection returns true when any selected`() {
        assertTrue(ExportOptions(includeHolidays = true).hasAnySelection())
        assertTrue(ExportOptions(includeProfile = true).hasAnySelection())
        assertTrue(ExportOptions().hasAnySelection())
    }

    @Test
    fun `ExportOptions hasAnySelection returns false when none selected`() {
        val options = ExportOptions(
            includeHolidays = false,
            includeTags = false,
            includeSocksConfig = false,
            includeCheckin = false,
            includeProfile = false,
            includeSettings = false,
            includeAIConfigs = false,
        )
        assertFalse(options.hasAnySelection())
    }

    @Test
    fun `CURRENT_VERSION is 2`() {
        assertEquals(2, DataExportService.CURRENT_VERSION)
    }

    @Test
    fun `BackupData serialization roundtrip`() {
        val data = BackupData(
            version = 2,
            holidays = listOf(testHoliday),
            holidayTags = listOf(testTag),
            holidayTagRelations = listOf(HolidayTagRelation(holidayId = 1, tagId = 1)),
        )
        val json = MoshiUtils.toJson(data)
        val deserialized = MoshiUtils.fromJson<BackupData>(json)
        assertNotNull(deserialized)
        assertEquals(2, deserialized?.version)
        assertEquals(1, deserialized?.holidays?.size)
        assertEquals("测试节日", deserialized?.holidays?.first()?.title)
        assertEquals("sync-1", deserialized?.holidays?.first()?.syncId)
    }
}
