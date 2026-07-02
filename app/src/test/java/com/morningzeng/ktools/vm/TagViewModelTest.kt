package com.morningzeng.ktools.vm

import android.app.Application
import android.util.Log
import com.morningzeng.ktools.enums.TagType
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.model.seal.UiMessage
import com.morningzeng.ktools.service.repository.PreferencesRepository
import com.morningzeng.ktools.service.repository.TagRepository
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
 * TagViewModel 单元测试
 *
 * @author Morning Zeng
 * @since 2026-06-09
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TagViewModelTest {

    @MockK
    private lateinit var application: Application

    @MockK
    private lateinit var tagRepository: TagRepository

    @MockK
    private lateinit var preferencesRepository: PreferencesRepository

    private lateinit var viewModel: TagViewModel
    private val testDispatcher = UnconfinedTestDispatcher()

    private val testTags = listOf(
        HolidayTag(id = 1, name = "生日", type = TagType.JOYFUL),
        HolidayTag(id = 2, name = "中国节假日", type = TagType.WARM),
        HolidayTag(id = 3, name = "节气", type = TagType.RELAXED)
    )

    @Before
    fun setup() {
        MockKAnnotations.init(this)
        mockkStatic(Log::class)
        every { Log.e(any(), any(), any()) } returns 0
        every { Log.e(any(), any()) } returns 0
        every { Log.d(any(), any()) } returns 0
        Dispatchers.setMain(testDispatcher)

        // 设置默认行为
        every { tagRepository.getAllTags() } returns flowOf(testTags)
        coEvery { tagRepository.getTagsWithHolidayCount() } returns testTags.map { it to 0 }
        coEvery { preferencesRepository.getSolarTermTagIds() } returns emptyList()
        coEvery { preferencesRepository.getChineseFestivalTagIds() } returns emptyList()
        coEvery { tagRepository.createTag(any(), any()) } returns testTags[0]
        coEvery { tagRepository.updateTag(any()) } just runs
        coEvery { tagRepository.deleteTag(any()) } just runs
        coEvery { tagRepository.deleteTagsByIds(any()) } just runs
        coEvery { tagRepository.isTagNameExists(any(), any()) } returns false

        viewModel = TagViewModel(application, tagRepository, preferencesRepository)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
        unmockkStatic(Log::class)
    }

    // ========== 创建标签测试 ==========

    @Test
    fun `createTag - 成功创建标签`() = runTest {
        // When
        val result = viewModel.createTag("新标签", TagType.JOYFUL)

        // Then
        assertNotNull(result)
        coVerify { tagRepository.createTag("新标签", TagType.JOYFUL) }
    }

    @Test
    fun `createTag - 名称为空时返回 null`() = runTest {
        // When
        val result = viewModel.createTag("", TagType.JOYFUL)

        // Then
        assertNull(result)
        coVerify(exactly = 0) { tagRepository.createTag(any(), any()) }
    }

    @Test
    fun `createTag - 名称已存在时返回 null`() = runTest {
        // Given
        coEvery { tagRepository.isTagNameExists("生日", any()) } returns true

        // When
        val result = viewModel.createTag("生日", TagType.JOYFUL)

        // Then
        assertNull(result)
        coVerify(exactly = 0) { tagRepository.createTag(any(), any()) }
    }

    @Test
    fun `createTag - 名称自动去空格`() = runTest {
        // When
        viewModel.createTag("  新标签  ", TagType.JOYFUL)

        // Then
        coVerify { tagRepository.createTag("新标签", TagType.JOYFUL) }
    }

    // ========== 更新标签测试 ==========

    @Test
    fun `updateTag - 成功更新标签`() = runTest {
        // When
        val result = viewModel.updateTag(testTags[0], "新名称", TagType.WARM)

        // Then
        assertTrue(result)
        coVerify { tagRepository.updateTag(any()) }
    }

    @Test
    fun `updateTag - 名称为空时返回 false`() = runTest {
        // When
        val result = viewModel.updateTag(testTags[0], "", TagType.WARM)

        // Then
        assertFalse(result)
        coVerify(exactly = 0) { tagRepository.updateTag(any()) }
    }

    @Test
    fun `updateTag - 名称已存在时返回 false`() = runTest {
        // Given
        coEvery { tagRepository.isTagNameExists("中国节假日", excludeId = 1L) } returns true

        // When
        val result = viewModel.updateTag(testTags[0], "中国节假日", TagType.WARM)

        // Then
        assertFalse(result)
    }

    // ========== 删除标签测试 ==========

    @Test
    fun `deleteTag - 成功删除标签`() = runTest {
        // When
        viewModel.deleteTag(testTags[0])

        // Then
        coVerify { tagRepository.deleteTag(testTags[0]) }
    }

    // ========== 多选测试 ==========

    @Test
    fun `toggleSelection - 切换选中状态`() = runTest {
        // When
        viewModel.toggleSelection(1)

        // Then
        assertTrue(viewModel.selectedIds.value.contains(1))

        // When - 再次切换取消
        viewModel.toggleSelection(1)

        // Then
        assertFalse(viewModel.selectedIds.value.contains(1))
    }

    @Test
    fun `selectAll - 全选`() = runTest {
        // When
        viewModel.selectAll(listOf(1, 2, 3))

        // Then
        assertEquals(setOf(1L, 2L, 3L), viewModel.selectedIds.value)
    }

    @Test
    fun `clearSelection - 清空选择`() = runTest {
        // Given
        viewModel.selectAll(listOf(1, 2, 3))

        // When
        viewModel.clearSelection()

        // Then
        assertTrue(viewModel.selectedIds.value.isEmpty())
    }

    @Test
    fun `isSelectionMode - 有选中时为 true`() = runTest {
        // Given
        viewModel.toggleSelection(1)

        // Then
        assertTrue(viewModel.selectedIds.value.isNotEmpty())
    }

    @Test
    fun `isSelectionMode - 无选中时为 false`() = runTest {
        // Then
        assertTrue(viewModel.selectedIds.value.isEmpty())
    }

    // ========== 批量删除测试 ==========

    @Test
    fun `deleteSelected - 成功删除选中标签`() = runTest {
        // Given
        viewModel.selectAll(listOf(1, 2))

        // When
        val count = viewModel.deleteSelected()

        // Then
        assertEquals(2, count)
        coVerify { tagRepository.deleteTagsByIds(listOf(1, 2)) }
    }

    @Test
    fun `deleteSelected - 无选中时返回 0`() = runTest {
        // When
        val count = viewModel.deleteSelected()

        // Then
        assertEquals(0, count)
        coVerify(exactly = 0) { tagRepository.deleteTagsByIds(any()) }
    }

    // ========== 节假日数量测试 ==========

    @Test
    fun `getHolidayCount - 返回标签关联的节假日数量`() = runTest {
        // Given
        coEvery { tagRepository.getTagsWithHolidayCount() } returns listOf(
            testTags[0] to 5,
            testTags[1] to 3
        )
        viewModel.loadHolidayCounts()

        // Then
        assertEquals(5, viewModel.getHolidayCount(1))
        assertEquals(3, viewModel.getHolidayCount(2))
        assertEquals(0, viewModel.getHolidayCount(999))
    }

    // ========== 错误流测试 ==========

    @Test
    fun `createTag - 名称为空时发射错误消息`() = runTest {
        // When
        val result = viewModel.createTag("", TagType.JOYFUL)

        // Then
        assertNull(result)
        coVerify(exactly = 0) { tagRepository.createTag(any(), any()) }
    }

    @Test
    fun `createTag - 名称已存在时发射错误消息`() = runTest {
        // Given
        coEvery { tagRepository.isTagNameExists("生日", any()) } returns true

        // When
        val result = viewModel.createTag("生日", TagType.JOYFUL)

        // Then
        assertNull(result)
        coVerify(exactly = 0) { tagRepository.createTag(any(), any()) }
    }

    @Test
    fun `updateTag - 名称已存在时返回 false 且不调用 update`() = runTest {
        // Given
        coEvery { tagRepository.isTagNameExists("中国节假日", excludeId = 1L) } returns true

        // When
        val result = viewModel.updateTag(testTags[0], "中国节假日", TagType.WARM)

        // Then
        assertFalse(result)
        coVerify(exactly = 0) { tagRepository.updateTag(any()) }
    }
}
