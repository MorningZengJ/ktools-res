package com.morningzeng.ktools.model.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import com.squareup.moshi.JsonClass

/**
 * 签到登录会话持久化实体。
 *
 * 复合主键 (id, site_id)，支持多站点独立登录。
 * id 固定为 0，siteId 对应 [CheckinSite.id]。
 * 供 [com.morningzeng.ktools.di.CheckinCookieInterceptor] 在后续请求中注入请求头。
 *
 * @author Morning Zeng
 * @since 2026-06-29
 */
@Entity(
    tableName = "checkin_auth",
    primaryKeys = ["id", "site_id"]
)
@JsonClass(generateAdapter = true)
data class CheckinAuth(
    @ColumnInfo(name = "id")
    val id: Int = 0,

    @ColumnInfo(name = "site_id")
    val siteId: Long = 0,

    @ColumnInfo(name = "cookie")
    val cookie: String = "",

    @ColumnInfo(name = "user_id")
    val userId: String = "",

    @ColumnInfo(name = "is_logged_in")
    val isLoggedIn: Boolean = false,

    @ColumnInfo(name = "username")
    val username: String = "",

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = 0L,
)
