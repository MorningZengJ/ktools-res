package com.morningzeng.ktools.service.repository

import com.morningzeng.ktools.dao.HolidayTagRelationDAO
import com.morningzeng.ktools.dao.TagDAO
import com.morningzeng.ktools.enums.TagType
import com.morningzeng.ktools.model.entity.HolidayTag
import io.mockk.MockKAnnotations
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.impl.annotations.MockK
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * TagRepository 单元测试
 *
 * 覆盖标签 CRUD、关联查询、名称唯一性校验等逻辑。
 *
 * @author Morning Zeng
 * @since 2026-06-09
 */
class TagRepositoryTest {

    @MockK
    private lateinit var tagDAO: TagDAO

    @MockK
    private lateinit var relationDAO: HolidayTagRelationDAO

    private lateinit var repository: TagRepository

    @Before
    fun setUp() {
        MockKAnnotations.init(this)
        repository = TagRepository(tagDAO, relationDAO)
    }

    // ========== createTag 测试 ==========

    @Test
    fun `createTag - new name inserts tag`() = runTest {
        coEvery { tagDAO.getByName("生日") } returns null
        coEvery { tagDAO.insert(any()) } returns 1L

        val result = repository.createTag("生日", TagType.JOYFUL)

        assertEquals(1L, result.id)
        assertEquals("生日", result.name)
        assertEquals(TagType.JOYFUL, result.type)
        coVerify { tagDAO.insert(any()) }
    }

    @Test
    fun `createTag - existing name returns existing tag`() = runTest {
        val existing = HolidayTag(id = 5, name = "生日", type = TagType.JOYFUL)
        coEvery { tagDAO.getByName("生日") } returns existing

        val result = repository.createTag("生日", TagType.WARM)

        assertEquals(5L, result.id)
        assertEquals("生日", result.name)
        // 不应调用 insert
        coVerify(exactly = 0) { tagDAO.insert(any()) }
    }

    @Test
    fun `createTag - trims whitespace from name`() = runTest {
        coEvery { tagDAO.getByName("生日") } returns null
        coEvery { tagDAO.insert(any()) } returns 1L

        val result = repository.createTag("  生日  ", TagType.JOYFUL)

        assertEquals("生日", result.name)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `createTag - blank name throws exception`() = runTest {
        repository.createTag("   ", TagType.JOYFUL)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `createTag - empty name throws exception`() = runTest {
        repository.createTag("", TagType.JOYFUL)
    }

    // ========== getTagsForHoliday 测试 ==========

    @Test
    fun `getTagsForHoliday - no tags returns empty list`() = runTest {
        coEvery { relationDAO.getTagIdsByHolidayId(1L) } returns emptyList()

        val result = repository.getTagsForHoliday(1L)

        assertTrue(result.isEmpty())
    }

    @Test
    fun `getTagsForHoliday - returns tags for valid ids`() = runTest {
        val tag1 = HolidayTag(id = 1, name = "生日", type = TagType.JOYFUL)
        val tag2 = HolidayTag(id = 2, name = "纪念日", type = TagType.WARM)
        coEvery { relationDAO.getTagIdsByHolidayId(1L) } returns listOf(1L, 2L)
        coEvery { tagDAO.get(1L) } returns tag1
        coEvery { tagDAO.get(2L) } returns tag2

        val result = repository.getTagsForHoliday(1L)

        assertEquals(2, result.size)
        assertEquals("生日", result[0].name)
        assertEquals("纪念日", result[1].name)
    }

    @Test
    fun `getTagsForHoliday - handles missing tag gracefully`() = runTest {
        coEvery { relationDAO.getTagIdsByHolidayId(1L) } returns listOf(1L, 999L)
        coEvery { tagDAO.get(1L) } returns HolidayTag(id = 1, name = "生日", type = TagType.JOYFUL)
        coEvery { tagDAO.get(999L) } returns null

        val result = repository.getTagsForHoliday(1L)

        assertEquals(1, result.size)
        assertEquals("生日", result[0].name)
    }

    // ========== setTagsForHoliday 测试 ==========

    @Test
    fun `setTagsForHoliday - delegates to relationDAO`() = runTest {
        coEvery { relationDAO.replaceTagsForHoliday(1L, listOf(1L, 2L)) } returns Unit

        repository.setTagsForHoliday(1L, listOf(1L, 2L))

        coVerify { relationDAO.replaceTagsForHoliday(1L, listOf(1L, 2L)) }
    }

    // ========== isTagNameExists 测试 ==========

    @Test
    fun `isTagNameExists - existing name returns true`() = runTest {
        coEvery { tagDAO.getByName("生日") } returns HolidayTag(id = 1, name = "生日", type = TagType.JOYFUL)

        val result = repository.isTagNameExists("生日")

        assertTrue(result)
    }

    @Test
    fun `isTagNameExists - non-existing name returns false`() = runTest {
        coEvery { tagDAO.getByName("不存在") } returns null

        val result = repository.isTagNameExists("不存在")

        assertFalse(result)
    }

    @Test
    fun `isTagNameExists - existing name with excludeId returns false`() = runTest {
        coEvery { tagDAO.getByName("生日") } returns HolidayTag(id = 1, name = "生日", type = TagType.JOYFUL)

        val result = repository.isTagNameExists("生日", excludeId = 1L)

        assertFalse(result)
    }

    @Test
    fun `isTagNameExists - trims whitespace`() = runTest {
        coEvery { tagDAO.getByName("生日") } returns HolidayTag(id = 1, name = "生日", type = TagType.JOYFUL)

        val result = repository.isTagNameExists("  生日  ")

        assertTrue(result)
    }

    // ========== getTagsWithHolidayCount 测试 ==========

    @Test
    fun `getTagsWithHolidayCount - returns correct counts`() = runTest {
        val tag1 = HolidayTag(id = 1, name = "生日", type = TagType.JOYFUL)
        val tag2 = HolidayTag(id = 2, name = "纪念日", type = TagType.WARM)
        coEvery { tagDAO.getAllSync() } returns listOf(tag1, tag2)
        coEvery { relationDAO.countHolidaysByTagId(1L) } returns 5
        coEvery { relationDAO.countHolidaysByTagId(2L) } returns 3

        val result = repository.getTagsWithHolidayCount()

        assertEquals(2, result.size)
        assertEquals(5, result[0].second)
        assertEquals(3, result[1].second)
    }

    @Test
    fun `getTagsWithHolidayCount - empty tags returns empty list`() = runTest {
        coEvery { tagDAO.getAllSync() } returns emptyList()

        val result = repository.getTagsWithHolidayCount()

        assertTrue(result.isEmpty())
    }

    // ========== deleteTag 测试 ==========

    @Test
    fun `deleteTag - delegates to tagDAO`() = runTest {
        val tag = HolidayTag(id = 1, name = "生日", type = TagType.JOYFUL)
        coEvery { tagDAO.delete(tag) } returns Unit

        repository.deleteTag(tag)

        coVerify { tagDAO.delete(tag) }
    }

    // ========== deleteTagsByIds 测试 ==========

    @Test
    fun `deleteTagsByIds - delegates to tagDAO`() = runTest {
        coEvery { tagDAO.deleteByIds(listOf(1L, 2L)) } returns Unit

        repository.deleteTagsByIds(listOf(1L, 2L))

        coVerify { tagDAO.deleteByIds(listOf(1L, 2L)) }
    }

    // ========== updateTag 测试 ==========

    @Test
    fun `updateTag - updates timestamp`() = runTest {
        val tag = HolidayTag(id = 1, name = "生日", type = TagType.JOYFUL)
        val now = System.currentTimeMillis()
        coEvery { tagDAO.update(any()) } returns Unit

        repository.updateTag(tag)

        coVerify {
            tagDAO.update(match { actual ->
                actual.id == 1L && actual.updatedAt >= now
            })
        }
    }
}
