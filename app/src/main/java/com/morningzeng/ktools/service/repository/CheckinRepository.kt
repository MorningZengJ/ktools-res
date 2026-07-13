package com.morningzeng.ktools.service.repository

import com.morningzeng.ktools.di.annotations.CheckinRetrofit
import com.morningzeng.ktools.dao.CheckinAuthDAO
import com.morningzeng.ktools.dao.CheckinSiteDAO
import com.morningzeng.ktools.model.dto.ApiResponse
import com.morningzeng.ktools.model.dto.CheckinResultData
import com.morningzeng.ktools.model.dto.CheckinStatusData
import com.morningzeng.ktools.model.dto.LoginRequestDTO
import com.morningzeng.ktools.model.dto.LoginResponseDTO
import com.morningzeng.ktools.model.dto.UserSelfData
import com.morningzeng.ktools.model.dto.UserSelfResponse
import com.morningzeng.ktools.model.entity.CheckinAuth
import com.morningzeng.ktools.model.entity.CheckinSite
import com.morningzeng.ktools.model.seal.OperationResult
import com.morningzeng.ktools.service.retrofit.CheckinService
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.flow.Flow
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Retrofit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 签到 Repository。
 *
 * 支持多站点独立登录和签到管理。
 *
 * @author Morning Zeng
 * @since 2026-06-29
 */
@Singleton
class CheckinRepository @Inject constructor(
    @CheckinRetrofit private val retrofit: Retrofit,
    private val moshi: Moshi,
    private val authDAO: CheckinAuthDAO,
    private val siteDAO: CheckinSiteDAO,
) {
    private val service by lazy { retrofit.create(CheckinService::class.java) }
    private val loginAdapter by lazy { moshi.adapter(LoginResponseDTO::class.java) }
    private val statusAdapter by lazy {
        moshi.adapter<ApiResponse<CheckinStatusData>>(
            Types.newParameterizedType(ApiResponse::class.java, CheckinStatusData::class.java)
        )
    }
    private val resultAdapter by lazy {
        moshi.adapter<ApiResponse<CheckinResultData>>(
            Types.newParameterizedType(ApiResponse::class.java, CheckinResultData::class.java)
        )
    }
    private val loginRequestAdapter by lazy { moshi.adapter(LoginRequestDTO::class.java) }
    private val userSelfAdapter by lazy { moshi.adapter(UserSelfResponse::class.java) }

    // ==================== Site Management ====================

    /** 观察所有站点 */
    fun observeSites(): Flow<List<CheckinSite>> = siteDAO.observeAll()

    /** 获取所有站点（异步） */
    suspend fun getAllSites(): List<CheckinSite> = siteDAO.getAllAsync()

    /** 按站点异步获取会话（供导出/导入使用） */
    suspend fun getAuth(siteId: Long): CheckinAuth? = authDAO.getAuthAsync(siteId)

    /** 直接 upsert 认证会话（供导入备份数据使用） */
    suspend fun upsertAuth(auth: CheckinAuth) = authDAO.upsertAuth(auth)

    /** 添加或更新站点，返回分配的 ID */
    suspend fun upsertSite(site: CheckinSite): Long = siteDAO.upsert(site)

    /** 删除站点 */
    suspend fun deleteSite(site: CheckinSite) {
        authDAO.clearAuth(site.id)
        siteDAO.delete(site)
    }

    /** 持久化站点排序顺序 */
    suspend fun reorderSites(sites: List<CheckinSite>) {
        sites.forEach { siteDAO.updateSortOrder(it.id, it.sortOrder, it.updatedAt) }
    }

    /** 复制站点及其认证状态，返回新站点 */
    suspend fun copySite(sourceSite: CheckinSite): CheckinSite {
        val sourceAuth = authDAO.getAuthAsync(sourceSite.id)

        val newSite = sourceSite.copy(
            id = 0,
            name = "${sourceSite.name} (副本)",
            sortOrder = sourceSite.sortOrder + 1,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        val newId = siteDAO.upsert(newSite)

        if (sourceAuth != null && sourceAuth.isLoggedIn) {
            authDAO.upsertAuth(
                sourceAuth.copy(
                    siteId = newId,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }

        return newSite.copy(id = newId)
    }

    // ==================== Auth Management ====================

    /** 当前站点是否已登录 */
    suspend fun isLoggedIn(siteId: Long): Boolean = authDAO.getAuthAsync(siteId)?.isLoggedIn == true

    /** 观察站点登录状态 */
    fun observeAuth(siteId: Long): Flow<CheckinAuth?> = authDAO.observeAuth(siteId)

    /** 退出站点登录 */
    suspend fun logout(siteId: Long) = authDAO.clearAuth(siteId)

    /**
     * 登录。
     *
     * 成功时从响应头 Set-Cookie 提取第一段存为 cookie，
     * 从响应体提取 data.data.id 存为 userId，持久化到 Room。
     */
    suspend fun login(siteId: Long, username: String, password: String): OperationResult<Boolean> {
        return try {
            val requestDTO = LoginRequestDTO(username, password)
            val jsonBody = loginRequestAdapter.toJson(requestDTO)
            val requestBody = jsonBody.toRequestBody(MIME_TYPE_JSON)

            val response = service.login(requestBody, siteId)
            if (!response.isSuccessful) {
                return OperationResult.Error(
                    "Login failed: ${response.code()}",
                    code = response.code()
                )
            }

            // 提取 Set-Cookie 第一段
            val setCookie = response.headers().values(SET_COOKIE_HEADER)
                .firstOrNull()
                ?.substringBefore(";")
                ?.trim()
                ?: ""

            // 解析响应体获取用户 ID
            val bodyString = response.body()?.string() ?: ""
            val loginResponse = loginAdapter.fromJson(bodyString)
                ?: return OperationResult.Error("Failed to parse login response")

            val userId = loginResponse.data?.id?.toString() ?: ""
            if (userId.isBlank()) {
                return OperationResult.Error("Login response missing user id")
            }

            // 持久化到 Room
            authDAO.upsertAuth(
                CheckinAuth(
                    siteId = siteId,
                    cookie = setCookie,
                    userId = userId,
                    isLoggedIn = true,
                    username = username,
                    updatedAt = System.currentTimeMillis()
                )
            )

            OperationResult.Success(true)
        } catch (e: Exception) {
            OperationResult.Error(
                e.message ?: "Network error",
                cause = e
            )
        }
    }

    // ==================== Checkin Operations ====================

    /** 获取指定站点当月签到状态 */
    suspend fun getStatus(siteId: Long, month: String): OperationResult<CheckinStatusData> {
        return try {
            val response = service.getStatus(month, siteId)
            if (!response.isSuccessful) {
                return OperationResult.Error(
                    "Request failed: ${response.code()}",
                    code = response.code()
                )
            }

            val bodyString = response.body()?.string() ?: ""
            val apiResponse = statusAdapter.fromJson(bodyString)
                ?: return OperationResult.Error("Failed to parse check-in status")

            if (!apiResponse.success) {
                return OperationResult.Error(apiResponse.message ?: "Request failed")
            }

            val data = apiResponse.data
                ?: return OperationResult.Error("Empty check-in status data")

            OperationResult.Success(data)
        } catch (e: Exception) {
            OperationResult.Error(
                e.message ?: "Network error",
                cause = e
            )
        }
    }

    /** 执行签到 */
    suspend fun checkin(siteId: Long): OperationResult<CheckinResultData> {
        return try {
            val response = service.checkin(siteId)
            if (!response.isSuccessful) {
                return OperationResult.Error(
                    "Request failed: ${response.code()}",
                    code = response.code()
                )
            }

            val bodyString = response.body()?.string() ?: ""
            val apiResponse = resultAdapter.fromJson(bodyString)
                ?: return OperationResult.Error("Failed to parse check-in result")

            if (!apiResponse.success) {
                return OperationResult.Error(apiResponse.message ?: "Request failed")
            }

            val data = apiResponse.data
                ?: return OperationResult.Error("Empty check-in result data")

            OperationResult.Success(data)
        } catch (e: Exception) {
            OperationResult.Error(
                e.message ?: "Network error",
                cause = e
            )
        }
    }

    /** 查询当前用户信息 */
    suspend fun getUserSelf(siteId: Long): OperationResult<UserSelfData> {
        return try {
            val response = service.getUserSelf(siteId)
            if (!response.isSuccessful) {
                return OperationResult.Error(
                    "Request failed: ${response.code()}",
                    code = response.code()
                )
            }

            val bodyString = response.body()?.string() ?: ""
            val apiResponse = userSelfAdapter.fromJson(bodyString)
                ?: return OperationResult.Error("Failed to parse user self")

            if (!apiResponse.success) {
                return OperationResult.Error(apiResponse.message ?: "Request failed")
            }

            val data = apiResponse.data
                ?: return OperationResult.Error("Empty user data")

            OperationResult.Success(data)
        } catch (e: Exception) {
            OperationResult.Error(
                e.message ?: "Network error",
                cause = e
            )
        }
    }

    companion object {
        private const val SET_COOKIE_HEADER = "Set-Cookie"
        private val MIME_TYPE_JSON = "application/json".toMediaTypeOrNull()
    }
}
