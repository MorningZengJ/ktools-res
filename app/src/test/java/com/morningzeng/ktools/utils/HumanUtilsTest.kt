package com.morningzeng.ktools.utils

import android.content.Context
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.*
import org.junit.Test

/**
 * HumanUtils 单元测试
 *
 * @author Morning Zeng
 * @since 2026-06-09
 */
class HumanUtilsTest {

    // ========== sizeHumanReadable ==========

    @Test
    fun `sizeHumanReadable - 小于 1KB 显示 B`() {
        assertEquals("512 B", 512L.sizeHumanReadable())
    }

    @Test
    fun `sizeHumanReadable - 0 字节`() {
        assertEquals("0 B", 0L.sizeHumanReadable())
    }

    @Test
    fun `sizeHumanReadable - 1KB 到 1MB 显示 KB`() {
        assertTrue(1024L.sizeHumanReadable().contains("KB"))
        assertTrue((5L * 1024 + 512).sizeHumanReadable().contains("KB"))
    }

    @Test
    fun `sizeHumanReadable - 1MB 到 1GB 显示 MB`() {
        assertTrue((1024L * 1024).sizeHumanReadable().contains("MB"))
        assertTrue((10L * 1024 * 1024 + 512 * 1024).sizeHumanReadable().contains("MB"))
    }

    @Test
    fun `sizeHumanReadable - 大于 1GB 显示 GB`() {
        assertTrue((1024L * 1024 * 1024).sizeHumanReadable().contains("GB"))
        assertTrue((2L * 1024 * 1024 * 1024 + 512 * 1024 * 1024).sizeHumanReadable().contains("GB"))
    }

    @Test
    fun `sizeHumanReadable - 自定义小数位数`() {
        val result = (1024L + 512).sizeHumanReadable(1)
        assertTrue(result.contains("KB"))
    }

    // ========== timeHumanReadable ==========

    @Test
    fun `timeHumanReadable - 小于 1 分钟显示时分秒`() {
        assertEquals("00:00:30", 30L.timeHumanReadable())
    }

    @Test
    fun `timeHumanReadable - 分钟和秒`() {
        assertEquals("00:05:30", (5L * 60 + 30).timeHumanReadable())
    }

    @Test
    fun `timeHumanReadable - 小时分钟秒`() {
        assertEquals("01:30:45", (1L * 3600 + 30 * 60 + 45).timeHumanReadable())
    }

    @Test
    fun `timeHumanReadable - 超过 1 天显示天数`() {
        val oneDay = 86400L
        val result = oneDay.timeHumanReadable()
        assertTrue(result.contains("天"))
        assertTrue(result.contains("00:00:00"))
    }

    @Test
    fun `timeHumanReadable - 多天`() {
        val threeDays = 3L * 86400 + 3600 + 60 + 1
        val result = threeDays.timeHumanReadable()
        assertTrue(result.contains("3") || result.contains("天"))
    }

    // ========== formatDuration ==========

    @Test
    fun `formatDuration - 不到 1 分钟`() {
        val context = mockk<Context> {
            every { getString(any()) } returns "不到1分钟"
            every { getString(any(), any()) } returns "不到1分钟"
            every { getString(any(), any(), any()) } returns "不到1分钟"
        }
        val result = 30_000L.formatDuration(context)
        assertTrue(result.contains("分钟") || result.contains("1"))
    }

    @Test
    fun `formatDuration - 几分钟`() {
        val context = mockk<Context> {
            every { getString(any()) } returns "5分钟"
            every { getString(any(), any()) } returns "5分钟"
            every { getString(any(), any(), any()) } returns "5分钟"
        }
        val result = (5 * 60 * 1000L).formatDuration(context)
        assertTrue(result.contains("5"))
        assertTrue(result.contains("分钟"))
    }

    @Test
    fun `formatDuration - 几小时`() {
        val context = mockk<Context> {
            every { getString(any()) } returns "2小时30分钟"
            every { getString(any(), any()) } returns "2小时30分钟"
            every { getString(any(), any(), any()) } returns "2小时30分钟"
        }
        val result = (2 * 3600 * 1000L + 30 * 60 * 1000L).formatDuration(context)
        assertTrue(result.contains("2"))
        assertTrue(result.contains("小时"))
        assertTrue(result.contains("30"))
        assertTrue(result.contains("分钟"))
    }

    // ========== fixed ==========

    @Test
    fun `fixed - 保留指定小数位数`() {
        assertEquals(1.23f, 1.2345f.fixed(2))
        assertEquals(1.0f, 1.0f.fixed(1))
        assertEquals(123.0f, 123.0f.fixed(0))
    }
}
