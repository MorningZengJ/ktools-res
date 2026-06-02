package com.morningzeng.ktools.service.repository

import com.morningzeng.ktools.di.annotations.JustMySocksRetrofit
import com.morningzeng.ktools.model.dto.JustMySocksDTO
import com.morningzeng.ktools.model.seal.OperationResult
import com.morningzeng.ktools.service.retrofit.JustMySocksService
import retrofit2.Retrofit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * JustMySocks Repository
 *
 * @author Morning Zeng
 * @since 2025-03-12
 */
@Singleton
class JustMySocksRepository @Inject constructor(
    @JustMySocksRetrofit private val retrofit: Retrofit
) {
    private val service by lazy { retrofit.create(JustMySocksService::class.java) }

    /**
     * 获取带宽信息
     *
     * @param service 服务ID
     * @param id 订阅ID
     * @return OperationResult 包装的带宽数据
     */
    suspend fun getBandwidth(service: String, id: String): OperationResult<JustMySocksDTO> {
        return try {
            val response = this.service.search(service, id)
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    OperationResult.Success(body)
                } else {
                    OperationResult.Error("响应体为空")
                }
            } else {
                OperationResult.Error("请求失败: ${response.code()}", response.code())
            }
        } catch (e: Exception) {
            OperationResult.Error(e.message ?: "网络请求失败", cause = e)
        }
    }
}
