package com.morningzeng.ktools.service

import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.morningzeng.ktools.config.KeyStoreManager
import com.morningzeng.ktools.dao.CheckinAuthDAO
import com.morningzeng.ktools.dao.HolidayDAO
import com.morningzeng.ktools.dao.HolidayTagRelationDAO
import com.morningzeng.ktools.dao.TagDAO
import com.morningzeng.ktools.enums.TagType
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.dto.AIServiceConfigDTO
import com.morningzeng.ktools.model.dto.BackupData
import com.morningzeng.ktools.model.dto.ExportOptions
import com.morningzeng.ktools.model.dto.ImportOptions
import com.morningzeng.ktools.model.entity.CheckinAuth
import com.morningzeng.ktools.model.entity.CheckinSite
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.model.entity.HolidayTagRelation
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
 * DataImportService 单元测试
 *
 * @author Morning Zeng
 * @since 2026-07-13
 */
class DataImportServiceTest {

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
    private lateinit var inputStream: java.io.InputStream

    private lateinit var service: DataImportService

    private val testHoliday = Holiday(
        id = 1,
        title = "测试节日",
        year = 2025,
        month = 6,
        day = 15,
        calendarType = com.morningzeng.ktools.enums.CalendarType.SOLAR,
        syncId = "sync-1",
        updatedAt = 1700000000000
    )

    private val testTag = HolidayTag(id = 1, name = "喜庆", type = TagType.JOYFUL)

    @Before
    fun setup() {
        MockKAnnotations.init(this, relaxUnitFun = true)
        every { context.contentResolver } returns contentResolver
        every { contentResolver.openInputStream(any()) } returns inputStream
        every { dataStore.data } returns flowOf(emptyPreferences())
        coEvery { checkinRepository.getAllSites() } returns emptyList()

        service = DataImportService(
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
    fun `migrateV1ToV2 upgrades version`() {
        val v1Data = BackupData(version = 1)
        val result = service.migrateV1ToV2(v1Data)
        assertEquals(2, result.version)
    }

    @Test
    fun `migrateV1ToV2 preserves existing data`() {
        val v1Data = BackupData(
            version = 1,
            holidays = listOf(testHoliday),
            holidayTags = listOf(testTag),
        )
        val result = service.migrateV1ToV2(v1Data)
        assertEquals(2, result.version)
        assertEquals(1, result.holidays.size)
        assertEquals("测试节日", result.holidays[0].title)
        assertEquals(1, result.holidayTags.size)
    }

    @Test
    fun `default ImportOptions has all features enabled`() {
        val options = ImportOptions()
        assertTrue(options.includeHolidays)
        assertTrue(options.includeTags)
        assertTrue(options.includeSocksConfig)
        assertTrue(options.includeCheckin)
        assertTrue(options.includeProfile)
        assertTrue(options.includeSettings)
        assertTrue(options.includeAIConfigs)
        assertEquals(com.morningzeng.ktools.model.seal.MergeMode.INCREMENTAL, options.holidayMergeMode)
    }

    @Test
    fun `ImportOptions with overwrite mode`() {
        val options = ImportOptions(holidayMergeMode = com.morningzeng.ktools.model.seal.MergeMode.OVERWRITE)
        assertEquals(com.morningzeng.ktools.model.seal.MergeMode.OVERWRITE, options.holidayMergeMode)
    }

    @Test
    fun `ExportOptions default includes all`() {
        val options = ExportOptions()
        assertTrue(options.hasAnySelection())
        assertTrue(options.includeHolidays)
        assertTrue(options.includeTags)
        assertTrue(options.includeSocksConfig)
        assertTrue(options.includeCheckin)
        assertTrue(options.includeProfile)
        assertTrue(options.includeSettings)
        assertTrue(options.includeAIConfigs)
    }

    @Test
    fun `import checkin auths with siteId remapping`() = runTest {
        val backupJson = MoshiUtils.toJson(
            BackupData(
                version = 2,
                checkinSites = listOf(
                    CheckinSite(id = 100, name = "SiteA", baseUrl = "https://a.test")
                ),
                checkinAuths = listOf(
                    CheckinAuth(siteId = 100, cookie = "cookieA", username = "userA", isLoggedIn = true)
                ),
            )
        )
        every { contentResolver.openInputStream(any()) } returns java.io.ByteArrayInputStream(backupJson.toByteArray())
        coEvery { checkinRepository.getAllSites() } returns emptyList()
        coEvery { checkinRepository.upsertSite(any()) } returns 1L

        val uri = mockk<Uri>()
        service.importFromUri(uri, ImportOptions(includeCheckin = true))

        coVerify { checkinRepository.upsertAuth(match { it.siteId == 1L && it.cookie == "cookieA" }) }
    }

    @Test
    fun `import checkin auths skipped when siteId not in map`() = runTest {
        val backupJson = MoshiUtils.toJson(
            BackupData(
                version = 2,
                checkinSites = listOf(
                    CheckinSite(id = 1, name = "SiteA", baseUrl = "https://a.test")
                ),
                checkinAuths = listOf(
                    CheckinAuth(siteId = 999, cookie = "orphan_cookie", username = "userX")
                ),
            )
        )
        every { contentResolver.openInputStream(any()) } returns java.io.ByteArrayInputStream(backupJson.toByteArray())
        coEvery { checkinRepository.getAllSites() } returns emptyList()
        coEvery { checkinRepository.upsertSite(any()) } returns 1L

        val uri = mockk<Uri>()
        service.importFromUri(uri, ImportOptions(includeCheckin = true))

        coVerify(exactly = 0) { checkinRepository.upsertAuth(any()) }
    }

    @Test
    fun `import remaps virtual holiday tag ids through oldTagIdToNewTagIdMap`() = runTest {
        // Backup: tag "喜庆" has oldId=5, solarTermTagIds references [5]
        val backupJson = MoshiUtils.toJson(
            BackupData(
                version = 2,
                holidayTags = listOf(HolidayTag(id = 5, name = "喜庆", type = TagType.JOYFUL)),
                holidayTagRelations = emptyList(),
                holidays = emptyList(),
                settings = com.morningzeng.ktools.model.dto.BackupSettings(
                    solarTermTagIds = listOf(5L),
                    chineseFestivalTagIds = listOf(5L)
                )
            )
        )
        // Target device already has "喜庆" with newId=10
        every { contentResolver.openInputStream(any()) } returns java.io.ByteArrayInputStream(backupJson.toByteArray())
        coEvery { tagRepository.getTagByName("喜庆") } returns HolidayTag(id = 10, name = "喜庆", type = TagType.JOYFUL)
        coEvery { holidayRepository.getAllSync() } returns emptyList()
        coEvery { checkinRepository.getAllSites() } returns emptyList()
        coEvery { tagRepository.getAllTagsSync() } returns emptyList()
        coEvery { tagRepository.getAllRelationsSync() } returns emptyList()
        coEvery { aiServiceRepository.getConfigs() } returns emptyList()

        val uri = mockk<Uri>()
        service.importFromUri(uri, ImportOptions(includeSettings = true, includeTags = true))

        coVerify {
            preferencesRepository.setSolarTermTagIds(listOf(10L))
            preferencesRepository.setChineseFestivalTagIds(listOf(10L))
        }
    }
}
