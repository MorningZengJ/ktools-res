package com.morningzeng.ktools.service.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.morningzeng.ktools.enums.ThemeMode
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.io.File
import kotlin.io.path.createTempDirectory

/**
 * PreferencesRepository 单元测试
 *
 * @author Morning Zeng
 * @since 2025-07-22
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PreferencesRepositoryTest {

    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var repository: PreferencesRepository
    private lateinit var tempDir: File
    private val testScope = TestScope(UnconfinedTestDispatcher())

    @Before
    fun setup() {
        tempDir = createTempDirectory(prefix = "test_datastore").toFile()
        dataStore = PreferenceDataStoreFactory.create(
            scope = testScope,
            produceFile = { File(tempDir, "test.preferences_pb") }
        )
        repository = PreferencesRepository(dataStore)
    }

    @After
    fun teardown() {
        tempDir.deleteRecursively()
    }

    // ========== 主题模式测试 ==========

    @Test
    fun `getThemeMode - 默认返回 SYSTEM`() = testScope.runTest {
        val result = repository.getThemeMode()
        assertEquals(ThemeMode.SYSTEM, result)
    }

    // ========== 节气显示测试 ==========

    @Test
    fun `getShowSolarTerms - 默认返回 false`() = testScope.runTest {
        val result = repository.getShowSolarTerms()
        assertEquals(false, result)
    }

    @Test
    fun `setShowSolarTerms - 保存后可读取`() = testScope.runTest {
        repository.setShowSolarTerms(true)
        val result = repository.getShowSolarTerms()
        assertEquals(true, result)
    }

    // ========== 中国节日显示测试 ==========

    @Test
    fun `getShowChineseFestivals - 默认返回 false`() = testScope.runTest {
        val result = repository.getShowChineseFestivals()
        assertEquals(false, result)
    }

    @Test
    fun `setShowChineseFestivals - 保存后可读取`() = testScope.runTest {
        repository.setShowChineseFestivals(true)
        val result = repository.getShowChineseFestivals()
        assertEquals(true, result)
    }

    // ========== JustMySocks 配置测试 ==========

    @Test
    fun `getJustMySocksHost - 返回默认值`() = testScope.runTest {
        val result = repository.getJustMySocksHost()
        assertEquals("justmysocks6.net", result)
    }

    @Test
    fun `getJustMySocksConfig - 返回默认值`() = testScope.runTest {
        val result = repository.getJustMySocksConfig()
        assertEquals("justmysocks6.net", result.host)
        assertEquals("", result.serviceId)
        assertEquals("", result.subscriptionId)
    }

    @Test
    fun `setJustMySocksConfig - 保存后可读取`() = testScope.runTest {
        repository.setJustMySocksConfig("example.com", "service_123", "sub_456")
        val result = repository.getJustMySocksConfig()
        assertEquals("example.com", result.host)
        assertEquals("service_123", result.serviceId)
        assertEquals("sub_456", result.subscriptionId)
    }

    // ========== 异常回退测试 ==========

    @Test
    fun `getThemeMode - DataStore 异常时返回默认值 SYSTEM`() = runTest {
        // Given — 创建一个收集时立即抛异常的 Flow
        val badDataStore = mockk<DataStore<Preferences>>()
        every { badDataStore.data } returns kotlinx.coroutines.flow.flow { throw RuntimeException("DataStore corruption") }
        val badRepo = PreferencesRepository(badDataStore)

        // When
        val result = badRepo.getThemeMode()

        // Then — 异常应被 catch 并返回默认值
        assertEquals(ThemeMode.SYSTEM, result)
    }

    @Test
    fun `getShowSolarTerms - DataStore 异常时返回默认值 false`() = runTest {
        // Given
        val badDataStore = mockk<DataStore<Preferences>>()
        every { badDataStore.data } returns kotlinx.coroutines.flow.flow { throw RuntimeException("DataStore corruption") }
        val badRepo = PreferencesRepository(badDataStore)

        // When
        val result = badRepo.getShowSolarTerms()

        // Then
        assertEquals(false, result)
    }

    @Test
    fun `getJustMySocksHost - DataStore 异常时返回默认值`() = runTest {
        // Given
        val badDataStore = mockk<DataStore<Preferences>>()
        every { badDataStore.data } returns kotlinx.coroutines.flow.flow { throw RuntimeException("DataStore corruption") }
        val badRepo = PreferencesRepository(badDataStore)

        // When
        val result = badRepo.getJustMySocksHost()

        // Then
        assertEquals("justmysocks6.net", result)
    }
}
