package com.morningzeng.ktools.di

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.morningzeng.ktools.model.Constants
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 动态 Base URL 拦截器
 * 每次请求时从 DataStore 读取最新的 host 配置，支持运行时切换
 *
 * @author Morning Zeng
 * @since 2025-07-22
 */
@Singleton
class DynamicBaseUrlInterceptor @Inject constructor(
    private val dataStore: DataStore<Preferences>
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        // 从 DataStore 读取最新的 host（OkHttp Interceptor 是同步的，使用 runBlocking）
        val host = runBlocking {
            dataStore.data.first()[Constants.JustMySocks.hostKey]
                ?.ifBlank { Constants.DEFAULT_JUST_MY_SOCKS_HOST }
                ?: Constants.DEFAULT_JUST_MY_SOCKS_HOST
        }

        // 构建新的 URL：只替换 host 部分，保留路径和查询参数
        val originalUrl = originalRequest.url
        val newUrl = originalUrl.newBuilder()
            .scheme(originalUrl.scheme)
            .host(host)
            .build()

        Log.d("DynamicBaseUrl", "host=$host, original=$originalUrl, new=$newUrl")

        val newRequest = originalRequest.newBuilder()
            .url(newUrl)
            .build()

        return chain.proceed(newRequest)
    }
}
