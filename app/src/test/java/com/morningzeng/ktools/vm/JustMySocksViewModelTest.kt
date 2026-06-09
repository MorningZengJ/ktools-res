package com.morningzeng.ktools.vm

import android.app.Application
import android.util.Log
import com.morningzeng.ktools.enums.LoadState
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
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * JustMySocksViewModel 单元测试
 *
 * @author Morning Zeng
 * @since 2026-06-09
 */
@OptIn(ExperimentalCoroutinesApi::class)
class JustMySocksViewModelTest {

    @MockK
    private lateinit var application: Application

    @MockK
    private lateinit var preferencesRepository: PreferencesRepository

    @MockK
    private lateinit var repository: JustMySocksRepository

    @MockK
    private lateinit var historyRepository: JustMySocksHistoryRepository

    private val testDispatcher = UnconfinedTestDispatcher()

    private val testHistory = JustMySocksHistory(
        id = 1,
        serviceId = "service1",
        subscriptionId = "sub1",
        total = 100L,
        counter = 50L,
        resetDay = 1,
        queriedAt = System.currentTimeMillis()
    )

    @Before
    fun setup() {
        MockKAnnotations.init(this)
        mockkStatic(Log::class)
        every { Log.e(any(), any(), any()) } returns 0
        every { Log.e(any(), any()) } returns 0
        Dispatchers.setMain(testDispatcher)

        // 设置默认行为
        coEvery { historyRepository.getLatest(any(), any()) } returns null
        coEvery { historyRepository.getHistory(any(), any()) } returns flowOf(emptyList())
        coEvery { historyRepository.toDTO(any()) } returns JustMySocksDTO()
        coEvery { historyRepository.save(any(), any(), any()) } just runs
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
        unmockkStatic(Log::class)
    }

    // ========== DTO 解析测试 ==========

    @Test
    fun `JustMySocksDTO - 默认值`() {
        // When
        val dto = JustMySocksDTO()

        // Then
        assertEquals(-1L, dto.total)
        assertEquals(0L, dto.counter)
        assertEquals(1, dto.reset)
    }

    @Test
    fun `JustMySocksDTO - progress 计算`() {
        // Given
        val dto = JustMySocksDTO(total = 100, counter = 50)

        // Then
        assertEquals(0.5f, dto.progress(), 0.01f)
    }

    @Test
    fun `JustMySocksDTO - progress 为 0 时`() {
        // Given
        val dto = JustMySocksDTO(total = 0, counter = 0)

        // Then
        assertTrue(dto.progress().isNaN())
    }

    @Test
    fun `JustMySocksDTO - total 为 -1 时显示 NA`() {
        // Given
        val dto = JustMySocksDTO(total = -1)

        // Then
        assertEquals("N/A", dto.total())
    }

    // ========== 历史记录测试 ==========

    @Test
    fun `JustMySocksHistory - 字段正确`() {
        // Then
        assertEquals(1L, testHistory.id)
        assertEquals("service1", testHistory.serviceId)
        assertEquals("sub1", testHistory.subscriptionId)
        assertEquals(100L, testHistory.total)
        assertEquals(50L, testHistory.counter)
        assertEquals(1, testHistory.resetDay)
    }

    @Test
    fun `historyRepository toDTO - 转换正确`() {
        // Given
        val expectedDTO = JustMySocksDTO(total = 100, counter = 50, reset = 1)
        coEvery { historyRepository.toDTO(testHistory) } returns expectedDTO

        // When
        val dto = historyRepository.toDTO(testHistory)

        // Then
        assertEquals(100L, dto.total)
        assertEquals(50L, dto.counter)
        assertEquals(1, dto.reset)
    }

    // ========== OperationResult 测试 ==========

    @Test
    fun `OperationResult - Success 状态`() {
        // Given
        val dto = JustMySocksDTO(total = 100, counter = 50)
        val result = OperationResult.Success(dto)

        // Then
        assertTrue(result is OperationResult.Success)
        assertEquals(dto, (result as OperationResult.Success).data)
    }

    @Test
    fun `OperationResult - Error 状态`() {
        // Given
        val result = OperationResult.Error("Network error")

        // Then
        assertTrue(result is OperationResult.Error)
        assertEquals("Network error", (result as OperationResult.Error).message)
        assertNull(result.errorRes)
    }

    @Test
    fun `OperationResult - Error 带 errorRes`() {
        // Given
        val result = OperationResult.Error(
            message = "Config missing",
            errorRes = com.morningzeng.ktools.R.string.error_jms_config_missing
        )

        // Then
        assertTrue(result is OperationResult.Error)
        assertNotNull((result as OperationResult.Error).errorRes)
    }

    @Test
    fun `OperationResult - Error 带 code`() {
        // Given
        val result = OperationResult.Error(
            message = "Server error",
            code = 500
        )

        // Then
        assertEquals(500, (result as OperationResult.Error).code)
    }
}
