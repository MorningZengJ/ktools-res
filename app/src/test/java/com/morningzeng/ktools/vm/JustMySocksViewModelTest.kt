package com.morningzeng.ktools.vm

import android.app.Application
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.morningzeng.ktools.enums.LoadState
import com.morningzeng.ktools.model.dto.JustMySocksConfigDTO
import com.morningzeng.ktools.model.dto.JustMySocksDTO
import com.morningzeng.ktools.model.entity.JustMySocksHistory
import com.morningzeng.ktools.model.seal.OperationResult
import com.morningzeng.ktools.service.repository.JustMySocksHistoryRepository
import com.morningzeng.ktools.service.repository.JustMySocksRepository
import com.morningzeng.ktools.service.repository.PreferencesRepository
import io.mockk.*
import io.mockk.impl.annotations.MockK
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * JustMySocksViewModel 真实单元测试
 *
 * 构造真实 ViewModel 实例，验证 execute / refresh / saveConfig 等业务行为。
 * DTO 和 Entity 测试已在各自的测试文件中覆盖。
 *
 * @author Morning Zeng
 * @since 2026-07-01
 */
@OptIn(ExperimentalCoroutinesApi::class)
class JustMySocksViewModelTest {

    @MockK
    private lateinit var application: Application

    @MockK
    private lateinit var repository: JustMySocksRepository

    @MockK
    private lateinit var historyRepository: JustMySocksHistoryRepository

    @MockK
    private lateinit var preferencesRepository: PreferencesRepository

    private val testDispatcher = UnconfinedTestDispatcher()

    // 模拟 config 变更 — 直接控制 PreferencesRepository 暴露的 dataStore
    private val configFlow = MutableStateFlow<Preferences>(emptyPreferences())

    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var viewModel: JustMySocksViewModel

    @Before
    fun setup() {
        MockKAnnotations.init(this, relaxUnitFun = true)
        mockkStatic(Log::class)
        every { Log.e(any(), any(), any()) } returns 0
        every { Log.e(any(), any()) } returns 0
        Dispatchers.setMain(testDispatcher)

        // mock DataStore.data
        dataStore = mockk(relaxed = true)
        every { dataStore.data } returns configFlow
        every { preferencesRepository.dataStore } returns dataStore

        coEvery { preferencesRepository.setJustMySocksConfig(any(), any(), any()) } just runs

        // 默认无缓存
        coEvery { historyRepository.getLatest(any(), any()) } returns null
        coEvery { historyRepository.getHistory(any(), any()) } returns flowOf(emptyList())

        viewModel = JustMySocksViewModel(application, preferencesRepository, repository, historyRepository)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
        unmockkStatic(Log::class)
    }

    /** 便捷方法：设置配置 */
    private fun setConfig(host: String = "test.example.com", serviceId: String = "svc-1", subscriptionId: String = "sub-1") {
        val hostKey = stringPreferencesKey("just-my-socks-host")
        val serviceKey = stringPreferencesKey("service")
        val idKey = stringPreferencesKey("id")

        val mockPrefs = mockk<Preferences>(relaxed = true)
        every { mockPrefs[hostKey] } returns host
        every { mockPrefs[serviceKey] } returns serviceId
        every { mockPrefs[idKey] } returns subscriptionId
        every { mockPrefs.contains(hostKey) } returns true
        every { mockPrefs.contains(serviceKey) } returns true
        every { mockPrefs.contains(idKey) } returns true
        configFlow.value = mockPrefs
    }

    // ========== execute 成功流程 ==========

    @Test
    fun `execute - 成功时更新 data 和 loadState`() = runTest {
        // Given
        setConfig()
        val dto = JustMySocksDTO(total = 1000, counter = 500, reset = 1)
        coEvery { repository.getBandwidth("svc-1", "sub-1") } returns OperationResult.Success(dto)

        // When
        viewModel.execute()

        // Then
        assertEquals(dto, viewModel.data.value)
        assertEquals(LoadState.FINISH, viewModel.loadState.value)
        assertFalse(viewModel.isFromCache.value)
        coVerify { repository.getBandwidth("svc-1", "sub-1") }
    }

    @Test
    fun `execute - 成功后保存到历史记录`() = runTest {
        // Given
        setConfig()
        val dto = JustMySocksDTO(total = 1000, counter = 500, reset = 1)
        coEvery { repository.getBandwidth("svc-1", "sub-1") } returns OperationResult.Success(dto)

        // When
        viewModel.execute()

        // Then
        coVerify { historyRepository.save(dto, "svc-1", "sub-1") }
    }

    // ========== execute 失败流程 ==========

    @Test
    fun `execute - 网络错误时 loadState 变为 FAILED`() = runTest {
        // Given
        setConfig()
        coEvery { repository.getBandwidth("svc-1", "sub-1") } returns
                OperationResult.Error("Network unreachable", code = 0)

        // When
        viewModel.execute()

        // Then
        assertEquals(LoadState.FAILED, viewModel.loadState.value)
    }

    @Test
    fun `execute - serviceId 为空时 loadState 为 FAILED`() = runTest {
        // Given — 配置中 serviceId 为空
        setConfig(serviceId = "", subscriptionId = "")

        // When
        viewModel.execute()

        // Then
        assertEquals(LoadState.FAILED, viewModel.loadState.value)
    }

    // ========== refresh ==========

    @Test
    fun `refresh - 调用 execute 并更新 data`() = runTest {
        // Given
        setConfig()
        val dto = JustMySocksDTO(total = 1000, counter = 500, reset = 1)
        coEvery { repository.getBandwidth("svc-1", "sub-1") } returns OperationResult.Success(dto)

        // When
        viewModel.refresh()

        // Then — refreshing 在 finally 块中被重置为 false，所以验证最终结果即可
        assertEquals(dto, viewModel.data.value)
        assertEquals(LoadState.FINISH, viewModel.loadState.value)
        coVerify { repository.getBandwidth("svc-1", "sub-1") }
    }

    // ========== saveConfig ==========

    @Test
    fun `saveConfig - 调用 preferencesRepository 写入配置`() = runTest {
        // When
        viewModel.saveConfig("new.example.com", "svc-new", "sub-new")

        // Then
        coVerify { preferencesRepository.setJustMySocksConfig("new.example.com", "svc-new", "sub-new") }
    }

    // ========== 初始状态 ==========

    @Test
    fun `初始状态 - data 为默认 DTO`() {
        val defaultDto = viewModel.data.value
        assertEquals(-1L, defaultDto.total)
        assertEquals(0L, defaultDto.counter)
    }

    @Test
    fun `初始状态 - history 为空列表`() {
        assertTrue(viewModel.history.value.isEmpty())
    }

    @Test
    fun `初始状态 - isFromCache 为 false`() {
        assertFalse(viewModel.isFromCache.value)
    }

    @Test
    fun `初始状态 - loadState 为 FAILED（无配置）`() = runTest {
        // init 触发 monitorConfigAndExecute，空配置下 execute 设置 FAILED
        assertEquals(LoadState.FAILED, viewModel.loadState.value)
    }
}
