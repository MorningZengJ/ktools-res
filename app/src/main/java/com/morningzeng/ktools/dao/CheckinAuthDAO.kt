package com.morningzeng.ktools.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.morningzeng.ktools.model.entity.CheckinAuth
import kotlinx.coroutines.flow.Flow

/**
 * 签到登录会话 DAO。
 *
 * 支持多站点独立会话管理，通过 siteId 区分不同站点。
 * 提供同步读取方法供 Interceptor 使用，以及 Flow 观测方法供 ViewModel 使用。
 *
 * @author Morning Zeng
 * @since 2026-06-29
 */
@Dao
interface CheckinAuthDAO {

    /** 按站点同步获取会话（供 Interceptor 使用） */
    @Query("SELECT * FROM checkin_auth WHERE site_id = :siteId AND id = 0")
    fun getAuth(siteId: Long): CheckinAuth?

    /** 按站点异步获取会话（供 Repository / ViewModel 使用） */
    @Query("SELECT * FROM checkin_auth WHERE site_id = :siteId AND id = 0")
    suspend fun getAuthAsync(siteId: Long): CheckinAuth?

    /** 按站点观察会话（供 ViewModel 使用） */
    @Query("SELECT * FROM checkin_auth WHERE site_id = :siteId AND id = 0")
    fun observeAuth(siteId: Long): Flow<CheckinAuth?>

    /** 插入或替换会话 */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAuth(auth: CheckinAuth)

    /** 清除指定站点的会话 */
    @Query("DELETE FROM checkin_auth WHERE site_id = :siteId")
    suspend fun clearAuth(siteId: Long)
}
