package com.morningzeng.ktools.service.retrofit

import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * 签到 API 接口定义。
 *
 * 所有方法通过 [Header] 参数注入 [com.morningzeng.ktools.di.CheckinCookieInterceptor.HEADER_SITE_ID]，
 * 供拦截器路由到正确的站点。
 *
 * @author Morning Zeng
 * @since 2026-06-29
 */
interface CheckinService {

    /** 登录 */
    @POST("api/user/login")
    suspend fun login(
        @Body body: RequestBody,
        @Header("X-Checkin-Site-Id") siteId: Long,
    ): Response<ResponseBody>

    /** 查询当月签到状态 */
    @GET("api/user/checkin")
    suspend fun getStatus(
        @Query("month") month: String,
        @Header("X-Checkin-Site-Id") siteId: Long,
    ): Response<ResponseBody>

    /** 执行签到 */
    @POST("api/user/checkin")
    suspend fun checkin(
        @Header("X-Checkin-Site-Id") siteId: Long,
    ): Response<ResponseBody>

    /** 查询当前用户信息（余额等） */
    @GET("api/user/self")
    suspend fun getUserSelf(
        @Header("X-Checkin-Site-Id") siteId: Long,
    ): Response<ResponseBody>
}
