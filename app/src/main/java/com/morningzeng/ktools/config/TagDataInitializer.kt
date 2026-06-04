package com.morningzeng.ktools.config

import com.morningzeng.ktools.dao.TagDAO
import com.morningzeng.ktools.model.entity.HolidayTag
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 标签数据初始化器
 *
 * 在应用启动时确保默认标签存在。
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
@Singleton
class TagDataInitializer @Inject constructor(
    private val tagDAO: TagDAO
) {

    companion object {
        /**
         * 默认标签列表
         */
        private val DEFAULT_TAGS = listOf(
            "生日",
            "红节",
            "其他节日",
            "营销节日",
            "逝世周年纪念日",
            "续订",
            "中国节假日",
            "节气"
        )
    }

    /**
     * 初始化默认标签（如果不存在）
     */
    suspend fun initializeIfNeeded() {
        val now = System.currentTimeMillis()

        for (tagName in DEFAULT_TAGS) {
            val existing = tagDAO.getByName(tagName)
            if (existing == null) {
                tagDAO.insert(
                    HolidayTag(
                        name = tagName,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }
        }
    }
}
