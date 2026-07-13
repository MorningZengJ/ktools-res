package com.morningzeng.ktools.model.dto

import com.morningzeng.ktools.model.ProfileData
import com.morningzeng.ktools.model.entity.CheckinAuth
import com.morningzeng.ktools.model.entity.CheckinSite
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.model.entity.HolidayTagRelation
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.enums.TagType
import com.morningzeng.ktools.utils.MoshiUtils
import org.junit.Assert.*
import org.junit.Test

/**
 * BackupData 序列化/反序列化测试
 *
 * @author Morning Zeng
 * @since 2026-07-13
 */
class BackupDataTest {

    @Test
    fun `serialize and deserialize v2 BackupData`() {
        val data = BackupData(
            version = 2,
            holidays = listOf(
                Holiday(title = "生日", year = 1990, month = 6, day = 15, calendarType = CalendarType.SOLAR)
            ),
            holidayTags = listOf(
                HolidayTag(name = "喜庆", type = TagType.JOYFUL)
            ),
            holidayTagRelations = listOf(
                HolidayTagRelation(holidayId = 1, tagId = 1)
            ),
            profile = ProfileData(nickname = "MorningZeng", email = "test@example.com"),
            settings = BackupSettings(
                themeMode = "SYSTEM",
                dynamicColor = true,
                glassEffect = true,
                reminderHour = 8,
                advanceDays = 3
            ),
            checkinSites = listOf(
                CheckinSite(name = "Test Site", baseUrl = "https://example.com")
            ),
            checkinAuths = listOf(
                CheckinAuth(siteId = 1, cookie = "test_cookie", username = "user")
            ),
        )

        val json = MoshiUtils.toJson(data)
        val deserialized = MoshiUtils.fromJson<BackupData>(json)

        assertNotNull(deserialized)
        assertEquals(2, deserialized?.version)
        assertEquals(1, deserialized?.holidays?.size)
        assertEquals("生日", deserialized?.holidays?.first()?.title)
        assertEquals(1, deserialized?.holidayTags?.size)
        assertEquals("喜庆", deserialized?.holidayTags?.first()?.name)
        assertEquals("MorningZeng", deserialized?.profile?.nickname)
        assertEquals("SYSTEM", deserialized?.settings?.themeMode)
        assertTrue(deserialized?.settings?.dynamicColor == true)
        assertEquals(1, deserialized?.checkinSites?.size)
        assertEquals("Test Site", deserialized?.checkinSites?.first()?.name)
    }

    @Test
    fun `deserialize v1 BackupData with migration`() {
        // v1 JSON 只有基础字段
        val v1Json = """
            {
                "version": 1,
                "exportTime": 1700000000000,
                "holidays": [],
                "holidayTags": [],
                "holidayTagRelations": [],
                "justMySocksConfig": null
            }
        """.trimIndent()

        val data = MoshiUtils.fromJson<BackupData>(v1Json)
        assertNotNull(data)
        assertEquals(1, data?.version)
        // v1 解析后新字段为 null（Moshi 忽略未知/缺失字段）
        assertNull(data?.profile)
        assertNull(data?.settings)
    }

    @Test
    fun `deserialize v1 BackupData with holidays`() {
        val v1Json = """
            {
                "version": 1,
                "exportTime": 1700000000000,
                "holidays": [
                    {
                        "id": 0,
                        "title": "春节",
                        "year": null,
                        "month": 1,
                        "day": 1,
                        "calendarType": "LUNAR",
                        "repeatType": "YEARLY",
                        "repeatInterval": null,
                        "dayOfWeek": null,
                        "repeatCount": null,
                        "syncId": "abc-123",
                        "updatedAt": 1700000000000
                    }
                ],
                "holidayTags": [],
                "holidayTagRelations": [],
                "justMySocksConfig": null
            }
        """.trimIndent()

        val data = MoshiUtils.fromJson<BackupData>(v1Json)
        assertNotNull(data)
        assertEquals(1, data?.version)
        assertEquals(1, data?.holidays?.size)
        assertEquals("春节", data?.holidays?.first()?.title)
        assertEquals("abc-123", data?.holidays?.first()?.syncId)
    }

    @Test
    fun `BackupData default values`() {
        val data = BackupData()
        assertEquals(2, data.version)
        assertTrue(data.holidays.isEmpty())
        assertTrue(data.holidayTags.isEmpty())
        assertTrue(data.holidayTagRelations.isEmpty())
        assertNull(data.justMySocksConfig)
        assertNull(data.profile)
        assertNull(data.settings)
        assertNull(data.checkinSites)
        assertNull(data.checkinAuths)
        assertNull(data.aiConfigs)
    }
}
