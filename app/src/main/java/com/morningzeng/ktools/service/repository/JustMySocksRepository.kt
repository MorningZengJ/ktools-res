package com.morningzeng.ktools.service.repository

import com.morningzeng.ktools.R
import com.morningzeng.ktools.di.annotations.JustMySocksRetrofit
import com.morningzeng.ktools.model.dto.JustMySocksDTO
import com.morningzeng.ktools.model.seal.OperationResult
import com.morningzeng.ktools.service.retrofit.JustMySocksService
import com.squareup.moshi.JsonDataException
import com.squareup.moshi.JsonEncodingException
import com.squareup.moshi.Moshi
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
    @JustMySocksRetrofit private val retrofit: Retrofit,
    private val moshi: Moshi
) {
    private val service by lazy { retrofit.create(JustMySocksService::class.java) }
    private val adapter by lazy { moshi.adapter(JustMySocksDTO::class.java) }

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
                val bodyString = response.body()?.string()
                if (bodyString.isNullOrBlank()) {
                    return OperationResult.Error("Empty response body", errorRes = R.string.error_jms_empty_response)
                }
                try {
                    val dto = adapter.fromJson(bodyString)
                    if (dto != null) {
                        OperationResult.Success(dto)
                    } else {
                        OperationResult.Error("Empty parse result", errorRes = R.string.error_jms_parse_empty)
                    }
                } catch (_: JsonDataException) {
                    OperationResult.Error(bodyString)
                } catch (_: JsonEncodingException) {
                    OperationResult.Error(bodyString)
                }
            } else {
                OperationResult.Error("Request failed: ${response.code()}", errorRes = R.string.error_jms_request_failed, code = response.code())
            }
        } catch (e: Exception) {
            OperationResult.Error(e.message ?: "Network error", errorRes = R.string.error_jms_network_failed, cause = e)
        }
    }
}
