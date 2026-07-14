package com.morningzeng.ktools.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.morningzeng.ktools.model.entity.CheckinSite
import kotlinx.coroutines.flow.Flow

/**
 * 签到站点配置 DAO。
 *
 * 提供站点 CRUD 和拦截器同步查询方法。
 *
 * @author Morning Zeng
 * @since 2026-06-29
 */
@Dao
interface CheckinSiteDAO {

    /** 观察所有站点（按排序权重升序，供 ViewModel 使用） */
    @Query("SELECT * FROM checkin_site ORDER BY sort_order ASC, id ASC")
    fun observeAll(): Flow<List<CheckinSite>>

    /** 同步获取所有站点（供拦截器使用） */
    @Query("SELECT * FROM checkin_site ORDER BY sort_order ASC, id ASC")
    fun getAll(): List<CheckinSite>

    /** 异步获取所有站点（供 Repository 使用） */
    @Query("SELECT * FROM checkin_site ORDER BY sort_order ASC, id ASC")
    suspend fun getAllAsync(): List<CheckinSite>

    /** 按 ID 查询站点 */
    @Query("SELECT * FROM checkin_site WHERE id = :id")
    fun getById(id: Long): CheckinSite?

    /** 按 host 模糊匹配站点（拦截器用） */
    @Query("SELECT * FROM checkin_site WHERE base_url LIKE '%' || :host || '%' LIMIT 1")
    fun getByHost(host: String): CheckinSite?

    /** 插入或替换站点，返回分配的 ID */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(site: CheckinSite): Long

    /** 删除站点 */
    @Delete
    suspend fun delete(site: CheckinSite)

    /** 更新单个站点的排序权重 */
    @Query("UPDATE checkin_site SET sort_order = :sortOrder, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateSortOrder(id: Long, sortOrder: Int, updatedAt: Long = System.currentTimeMillis())

    /** 批量更新站点排序权重（事务） */
    @Transaction
    suspend fun batchUpdateSortOrders(sites: List<CheckinSite>) {
        sites.forEach { site ->
            updateSortOrder(site.id, site.sortOrder, site.updatedAt)
        }
    }
}
