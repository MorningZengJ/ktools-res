package com.morningzeng.ktools.service

import com.morningzeng.ktools.model.ProfileData
import com.morningzeng.ktools.model.dto.AIServiceConfigDTO
import com.morningzeng.ktools.model.dto.BackupSettings
import com.morningzeng.ktools.model.dto.JustMySocksConfigDTO
import com.morningzeng.ktools.model.dto.SyncHolidayTag
import com.morningzeng.ktools.model.dto.SyncSelectionConfig
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.model.entity.HolidayTagRelation
import com.morningzeng.ktools.model.seal.MergeMode
import com.morningzeng.ktools.model.seal.SyncDirection
import com.morningzeng.ktools.service.repository.AIServiceRepository
import com.morningzeng.ktools.service.repository.CheckinRepository
import com.morningzeng.ktools.service.repository.HolidayRepository
import com.morningzeng.ktools.service.repository.PreferencesRepository
import com.morningzeng.ktools.service.repository.TagRepository
import com.morningzeng.ktools.service.repository.WatchlistRepository
import io.mockk.MockKAnnotations
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.impl.annotations.MockK
import io.mockk.*
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * SyncDataMerger 单元测试
 *
 * @author Morning Zeng
 * @since 2026-07-14
 */
class SyncDataMergerTest {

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

    private lateinit var merger: SyncDataMerger

    @Before
    fun setup() {
        MockKAnnotations.init(this, relaxUnitFun = true)
        merger = SyncDataMerger(
            holidayRepository = holidayRepository,
            tagRepository = tagRepository,
            preferencesRepository = preferencesRepository,
            checkinRepository = checkinRepository,
            aiServiceRepository = aiServiceRepository,
            watchlistRepository = watchlistRepository
        )
    }

    // ==================== JustMySocks 配置 ====================

    @Test
    fun `applyJustMySocksConfig returns false when includeConfig is false`() = runTest {
        val result = merger.applyJustMySocksConfig(
            config = JustMySocksConfigDTO(host = "test.com"),
            includeConfig = false
        )
        assertFalse(result)
        coVerify(exactly = 0) { preferencesRepository.setJustMySocksConfig(any(), any(), any()) }
    }

    @Test
    fun `applyJustMySocksConfig returns false when config is null`() = runTest {
        val result = merger.applyJustMySocksConfig(
            config = null,
            includeConfig = true
        )
        assertFalse(result)
    }

    @Test
    fun `applyJustMySocksConfig saves config when both present`() = runTest {
        val config = JustMySocksConfigDTO(
            host = "test.example.com",
            serviceId = "svc-123",
            subscriptionId = "sub-456"
        )
        val result = merger.applyJustMySocksConfig(config, includeConfig = true)
        assertTrue(result)
        coVerify { preferencesRepository.setJustMySocksConfig("test.example.com", "svc-123", "sub-456") }
    }

    // ==================== 个人信息 ====================

    @Test
    fun `applyProfile returns false when includeProfile is false`() = runTest {
        val result = merger.applyProfile(ProfileData(nickname = "Test"), includeProfile = false)
        assertFalse(result)
    }

    @Test
    fun `applyProfile returns false when profile is null`() = runTest {
        val result = merger.applyProfile(null, includeProfile = true)
        assertFalse(result)
    }

    @Test
    fun `applyProfile saves profile data`() = runTest {
        val profile = ProfileData(
            nickname = "TestUser",
            email = "test@example.com",
            signature = "Hello",
            avatarUri = "content://avatar"
        )
        val result = merger.applyProfile(profile, includeProfile = true)
        assertTrue(result)
        coVerify { preferencesRepository.updateNickname("TestUser") }
        coVerify { preferencesRepository.updateEmail("test@example.com") }
        coVerify { preferencesRepository.updateSignature("Hello") }
        coVerify { preferencesRepository.updateAvatarUri("content://avatar") }
    }

    // ==================== 设置导入 ====================

    @Test
    fun `applySettings returns empty when includeSettings is false`() = runTest {
        val result = merger.applySettings(
            settings = BackupSettings(themeMode = "DARK"),
            includeSettings = false
        )
        assertTrue(result.changes.isEmpty())
    }

    @Test
    fun `applySettings returns empty when settings is null`() = runTest {
        val result = merger.applySettings(
            settings = null,
            includeSettings = true
        )
        assertTrue(result.changes.isEmpty())
    }

    @Test
    fun `applySettings saves non-null fields`() = runTest {
        val result = merger.applySettings(
            settings = BackupSettings(
                themeMode = "DARK",
                dynamicColor = true,
                glassEffect = false,
                reminderHour = 9,
                advanceDays = 1
            ),
            includeSettings = true
        )
        assertTrue(result.changes.isNotEmpty())
        assertTrue(result.changes.contains("theme"))
        assertTrue(result.changes.contains("dynamic_color"))
        assertTrue(result.changes.contains("glass"))
        assertTrue(result.changes.contains("reminder"))
        assertTrue(result.changes.contains("advance_days"))
    }

    // ==================== AI 配置 ====================

    @Test
    fun `mergeAIConfigs returns 0 when includeAIConfigs is false`() = runTest {
        val configs = listOf(AIServiceConfigDTO(provider = com.morningzeng.ktools.enums.AIProvider.OPENAI))
        val result = merger.mergeAIConfigs(configs, includeAIConfigs = false)
        assertEquals(0, result)
    }

    @Test
    fun `mergeAIConfigs returns 0 when configs is null`() = runTest {
        val result = merger.mergeAIConfigs(null, includeAIConfigs = true)
        assertEquals(0, result)
    }

    @Test
    fun `mergeAIConfigs saves all configs`() = runTest {
        val configs = listOf(
            AIServiceConfigDTO(provider = com.morningzeng.ktools.enums.AIProvider.OPENAI),
            AIServiceConfigDTO(provider = com.morningzeng.ktools.enums.AIProvider.ANTHROPIC)
        )
        val result = merger.mergeAIConfigs(configs, includeAIConfigs = true)
        assertEquals(2, result)
        coVerify(exactly = 2) { aiServiceRepository.updateConfig(any()) }
    }

    // ==================== 孤儿标签清理 ====================

    @Test
    fun `cleanupOrphanedTags calls tagRepository deleteUnused`() = runTest {
        coEvery { tagRepository.deleteUnused() } returns 3
        val result = merger.cleanupOrphanedTags()
        assertEquals(3, result)
        coVerify { tagRepository.deleteUnused() }
    }
}
