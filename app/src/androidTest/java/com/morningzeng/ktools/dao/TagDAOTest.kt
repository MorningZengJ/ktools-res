package com.morningzeng.ktools.dao

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.morningzeng.ktools.config.DatabaseConfig
import com.morningzeng.ktools.enums.TagType
import com.morningzeng.ktools.model.entity.HolidayTag
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * TagDAO 集成测试
 *
 * @author Morning Zeng
 * @since 2026-07-14
 */
@RunWith(AndroidJUnit4::class)
class TagDAOTest {

    private lateinit var database: DatabaseConfig
    private lateinit var tagDAO: TagDAO

    @Before
    fun setup() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, DatabaseConfig::class.java)
            .allowMainThreadQueries()
            .build()
        tagDAO = database.tagDAO()
    }

    @After
    fun teardown() {
        database.close()
    }

    // ========== 插入与查询 ==========

    @Test
    fun insertThenGet() = runTest {
        val tag = HolidayTag(name = "测试标签", type = TagType.JOYFUL)
        val id = tagDAO.insert(tag)
        val retrieved = tagDAO.get(id)

        assertNotNull(retrieved)
        assertEquals("测试标签", retrieved?.name)
        assertEquals(TagType.JOYFUL, retrieved?.type)
    }

    @Test
    fun getByName_returnsCorrectTag() = runTest {
        // Given
        tagDAO.insert(HolidayTag(name = "生日", type = TagType.JOYFUL))
        tagDAO.insert(HolidayTag(name = "工作", type = TagType.SOLEMN))

        // When
        val result = tagDAO.getByName("生日")

        // Then
        assertNotNull(result)
        assertEquals("生日", result?.name)
        assertEquals(TagType.JOYFUL, result?.type)
    }

    @Test
    fun getByName_returnsNullForNonExistent() = runTest {
        val result = tagDAO.getByName("不存在的标签")
        assertNull(result)
    }

    @Test
    fun getByNames_batchLookup() = runTest {
        // Given
        tagDAO.insert(HolidayTag(name = "生日", type = TagType.JOYFUL))
        tagDAO.insert(HolidayTag(name = "工作", type = TagType.SOLEMN))
        tagDAO.insert(HolidayTag(name = "纪念日", type = TagType.SORROWFUL))

        // When
        val results = tagDAO.getByNames(listOf("生日", "纪念日"))

        // Then
        assertEquals(2, results.size)
        val names = results.map { it.name }.toSet()
        assertTrue(names.contains("生日"))
        assertTrue(names.contains("纪念日"))
    }

    @Test
    fun getByNames_emptyInputReturnsEmpty() = runTest {
        val results = tagDAO.getByNames(emptyList())
        assertTrue(results.isEmpty())
    }

    @Test
    fun getAllByIds_batchLookup() = runTest {
        // Given
        val id1 = tagDAO.insert(HolidayTag(name = "生日", type = TagType.JOYFUL))
        val id2 = tagDAO.insert(HolidayTag(name = "工作", type = TagType.SOLEMN))
        val id3 = tagDAO.insert(HolidayTag(name = "纪念日", type = TagType.SORROWFUL))

        // When
        val results = tagDAO.getAllByIds(listOf(id1, id3))

        // Then
        assertEquals(2, results.size)
        val names = results.map { it.name }.toSet()
        assertTrue(names.contains("生日"))
        assertTrue(names.contains("纪念日"))
    }

    // ========== CRUD 操作 ==========

    @Test
    fun insertThenDelete() = runTest {
        val id = tagDAO.insert(HolidayTag(name = "临时标签", type = TagType.JOYFUL))
        val count1 = tagDAO.count()

        tagDAO.deleteById(id)
        val count2 = tagDAO.count()

        assertEquals(count1 - 1, count2)
        assertNull(tagDAO.get(id))
    }

    @Test
    fun deleteByIds_batch() = runTest {
        val id1 = tagDAO.insert(HolidayTag(name = "A", type = TagType.JOYFUL))
        val id2 = tagDAO.insert(HolidayTag(name = "B", type = TagType.JOYFUL))
        val id3 = tagDAO.insert(HolidayTag(name = "C", type = TagType.JOYFUL))

        tagDAO.deleteByIds(listOf(id1, id3))

        assertNull(tagDAO.get(id1))
        assertNotNull(tagDAO.get(id2))
        assertNull(tagDAO.get(id3))
    }

    @Test
    fun update_changesName() = runTest {
        val id = tagDAO.insert(HolidayTag(name = "旧名称", type = TagType.JOYFUL))
        val updated = HolidayTag(id = id, name = "新名称", type = TagType.SOLEMN)

        tagDAO.update(updated)
        val retrieved = tagDAO.get(id)

        assertEquals("新名称", retrieved?.name)
        assertEquals(TagType.SOLEMN, retrieved?.type)
    }

    // ========== 流式查询 ==========

    @Test
    fun getAll_flowEmitsInsertedTags() = runTest {
        tagDAO.insert(HolidayTag(name = "标签A", type = TagType.JOYFUL))
        tagDAO.insert(HolidayTag(name = "标签B", type = TagType.SOLEMN))

        val all = tagDAO.getAll().first()

        assertEquals(2, all.size)
    }

    // ========== 计数 ==========

    @Test
    fun count_returnsCorrectNumber() = runTest {
        assertEquals(0, tagDAO.count())

        tagDAO.insert(HolidayTag(name = "A", type = TagType.JOYFUL))
        tagDAO.insert(HolidayTag(name = "B", type = TagType.JOYFUL))

        assertEquals(2, tagDAO.count())
    }
}
