package com.morningzeng.ktools.di

import android.util.Log
import com.morningzeng.ktools.dao.CheckinAuthDAO
import com.morningzeng.ktools.dao.CheckinSiteDAO
import com.morningzeng.ktools.di.CheckinCookieInterceptor.Companion.HEADER_SITE_ID
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 签到请求拦截器。
 *
 * 对携带 [HEADER_SITE_ID] 请求头的签到 API 请求：
 * 1. 根据 siteId 查找对应站点配置
 * 2. 将请求 URL 重写为站点实际的 base URL
 * 3. 从 Room 读取该站点的登录会话，注入 Cookie 和 new-api-user 请求头
 * 4. 移除内部使用的 [HEADER_SITE_ID] 请求头
 * 5. 打印完整请求体和响应体到控制台
 *
 * 使用 DAO 同步方法（非 suspend），无需 runBlocking。
 *
 * @author Morning Zeng
 * @since 2026-06-29
 */
@Singleton
class CheckinCookieInterceptor @Inject constructor(
    private val authDAO: CheckinAuthDAO,
    private val siteDAO: CheckinSiteDAO,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        return try {
            interceptInternal(chain, originalRequest)
        } catch (e: Exception) {
            Log.e(TAG, "CheckinCookieInterceptor failed, falling back to original request", e)
            chain.proceed(originalRequest)
        }
    }

    private fun interceptInternal(chain: Interceptor.Chain, originalRequest: okhttp3.Request): Response {
        // 仅处理携带站点 ID 请求头的签到请求
        val siteIdHeader =
            originalRequest.header(HEADER_SITE_ID) ?: return chain.proceed(originalRequest)
        val siteId = siteIdHeader.toLongOrNull() ?: return chain.proceed(originalRequest)

        val site = siteDAO.getById(siteId) ?: return chain.proceed(originalRequest)
        val siteBaseUrl = site.baseUrl.toHttpUrlOrNull() ?: return chain.proceed(originalRequest)

        // 使用站点实际 base URL 重写请求 URL
        val originalUrl = originalRequest.url
        val newUrl = originalUrl.newBuilder()
            .scheme(siteBaseUrl.scheme)
            .host(siteBaseUrl.host)
            .port(siteBaseUrl.port)
            .build()

        // 注入认证 Cookie
        val auth = authDAO.getAuth(siteId)
        val builder = originalRequest.newBuilder()
            .url(newUrl)
            .removeHeader(HEADER_SITE_ID)

        if (auth != null && auth.isLoggedIn && auth.cookie.isNotBlank()) {
            builder.header(HEADER_COOKIE, auth.cookie)
            builder.header(HEADER_NEW_API_USER, auth.userId)
        }

        val request = builder.build()

        // 打印请求信息
        Log.d(TAG, "--> ${request.method} ${request.url}")
        request.body?.let { body ->
            val buffer = Buffer()
            body.writeTo(buffer)
            val bodyString = buffer.readUtf8()
            if (bodyString.isNotBlank()) {
                Log.d(TAG, "Request Body: $bodyString")
            }
        }

        val startTime = System.currentTimeMillis()
        val response = chain.proceed(request)
        val elapsed = System.currentTimeMillis() - startTime

        // 打印响应信息
        val responseBody = response.body
        val bodyString = responseBody.string()
        Log.d(TAG, "<-- ${response.code} ${response.message} (${elapsed}ms)")
        if (bodyString.isNotBlank()) {
            Log.d(TAG, "Response Body: $bodyString")
        }

        val newBody = bodyString.toByteArray().toResponseBody(responseBody.contentType())
        return response.newBuilder()
            .body(newBody)
            .build()
    }

    companion object {
        private const val TAG = "CheckinCookieInterceptor"
        const val HEADER_SITE_ID = "X-Checkin-Site-Id"
        private const val HEADER_COOKIE = "Cookie"
        private const val HEADER_NEW_API_USER = "new-api-user"
    }
}
