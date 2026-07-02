package com.morningzeng.ktools.model.dto

import org.junit.Assert.*
import org.junit.Test

/**
 * JustMySocksDTO 单元测试
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
class JustMySocksDTOTest {

    // ========== 默认值测试 ==========

    @Test
    fun `default values`() {
        val dto = JustMySocksDTO()
        assertEquals(-1, dto.total)
        assertEquals(0, dto.counter)
        assertEquals(1, dto.reset)
    }

    @Test
    fun `custom values`() {
        val dto = JustMySocksDTO(
            total = 500_000_000_000,
            counter = 250_000_000_000,
            reset = 15
        )
        assertEquals(500_000_000_000, dto.total)
        assertEquals(250_000_000_000, dto.counter)
        assertEquals(15, dto.reset)
    }

    // ========== progress 测试 ==========

    @Test
    fun `progress with half used`() {
        val dto = JustMySocksDTO(
            total = 1000,
            counter = 500,
            reset = 1
        )
        assertEquals(0.5f, dto.progress(), 0.01f)
    }

    @Test
    fun `progress with zero usage`() {
        val dto = JustMySocksDTO(
            total = 1000,
            counter = 0,
            reset = 1
        )
        assertEquals(0.0f, dto.progress(), 0.01f)
    }

    @Test
    fun `progress with full usage`() {
        val dto = JustMySocksDTO(
            total = 1000,
            counter = 1000,
            reset = 1
        )
        assertEquals(1.0f, dto.progress(), 0.01f)
    }

    @Test
    fun `progress with no total`() {
        val dto = JustMySocksDTO(
            total = -1,
            counter = 500,
            reset = 1
        )
        // 当 total 为 -1 时，progress 应该是负数
        assertTrue(dto.progress() < 0)
    }

    @Test
    fun `progress with zero total returns Infinity`() {
        val dto = JustMySocksDTO(
            total = 0,
            counter = 500,
            reset = 1
        )
        assertEquals(Float.POSITIVE_INFINITY, dto.progress())
    }

    // ========== total 测试 ==========

    @Test
    fun `total returns N A when minus one`() {
        val dto = JustMySocksDTO(total = -1, counter = 0, reset = 1)
        assertEquals("N/A", dto.total())
    }

    @Test
    fun `total returns formatted string`() {
        val dto = JustMySocksDTO(total = 500_000_000_000, counter = 0, reset = 1)
        val total = dto.total()
        assertNotNull(total)
        assertNotEquals("N/A", total)
    }

    // ========== used 测试 ==========

    @Test
    fun `used returns formatted string`() {
        val dto = JustMySocksDTO(total = 500_000_000_000, counter = 250_000_000_000, reset = 1)
        val used = dto.used()
        assertNotNull(used)
    }

    @Test
    fun `used with zero counter`() {
        val dto = JustMySocksDTO(total = 500_000_000_000, counter = 0, reset = 1)
        val used = dto.used()
        assertNotNull(used)
    }

    // ========== remaining 测试 ==========

    @Test
    fun `remaining returns N A when total is minus one`() {
        val dto = JustMySocksDTO(total = -1, counter = 500, reset = 1)
        assertEquals("N/A", dto.remaining())
    }

    @Test
    fun `remaining returns formatted string`() {
        val dto = JustMySocksDTO(total = 500_000_000_000, counter = 250_000_000_000, reset = 1)
        val remaining = dto.remaining()
        assertNotNull(remaining)
        assertNotEquals("N/A", remaining)
    }

    @Test
    fun `remaining with full usage`() {
        val dto = JustMySocksDTO(total = 1000, counter = 1000, reset = 1)
        val remaining = dto.remaining()
        assertNotNull(remaining)
    }

    // ========== countdown 测试 ==========

    @Test
    fun `countdown returns positive value`() {
        val dto = JustMySocksDTO(total = 1000, counter = 500, reset = 15)
        val countdown = dto.countdown()
        assertTrue(countdown >= 0)
    }

    @Test
    fun `countdown with reset day 1`() {
        val dto = JustMySocksDTO(total = 1000, counter = 500, reset = 1)
        val countdown = dto.countdown()
        assertTrue(countdown >= 0)
    }

    // ========== toString 测试 ==========

    @Test
    fun `toString with no total returns empty`() {
        val dto = JustMySocksDTO(total = -1, counter = 500, reset = 1)
        val str = dto.toString(100)
        assertEquals("", str)
    }

    @Test
    fun `toString with valid data returns formatted string`() {
        val dto = JustMySocksDTO(total = 500_000_000_000, counter = 250_000_000_000, reset = 15)
        val str = dto.toString(100000)
        assertNotNull(str)
        assertTrue(str.contains("总共"))
        assertTrue(str.contains("已使用"))
        assertTrue(str.contains("重置"))
    }

    // ========== 数据类特性测试 ==========

    @Test
    fun `equals and hashCode`() {
        val dto1 = JustMySocksDTO(total = 1000, counter = 500, reset = 1)
        val dto2 = JustMySocksDTO(total = 1000, counter = 500, reset = 1)
        assertEquals(dto1, dto2)
        assertEquals(dto1.hashCode(), dto2.hashCode())
    }

    @Test
    fun `copy creates new instance`() {
        val dto = JustMySocksDTO(total = 1000, counter = 500, reset = 1)
        val copied = dto.copy(counter = 750)
        assertEquals(1000, copied.total)
        assertEquals(750, copied.counter)
        assertEquals(1, copied.reset)
    }
}
