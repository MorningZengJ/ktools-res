package com.morningzeng.ktools.service

import com.morningzeng.ktools.enums.AIProvider
import com.morningzeng.ktools.model.dto.AIServiceConfigDTO
import com.morningzeng.ktools.model.seal.AITestState
import com.morningzeng.ktools.service.repository.AIServiceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

/**
 * AI 服务连接测试
 *
 * @author Morning Zeng
 * @since 2026-06-08
 */
@Singleton
class AIService @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val aiServiceRepository: AIServiceRepository
) {
    companion object {
        /** 测试超时时间（秒） */
        private const val TEST_TIMEOUT_SECONDS = 10L

        /** 测试超时客户端 */
        private val testClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(TEST_TIMEOUT_SECONDS, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(TEST_TIMEOUT_SECONDS, java.util.concurrent.TimeUnit.SECONDS)
                .build()
        }
    }

    /**
     * 测试指定服务商的连接
     *
     * @param provider 服务商类型
     * @param apiKey API Key
     * @param baseUrl Base URL
     * @return 测试结果状态
     */
    suspend fun testConnection(
        provider: AIProvider,
        apiKey: String,
        baseUrl: String
    ): AITestState = withContext(Dispatchers.IO) {
        try {
            val startTime = System.currentTimeMillis()
            val request = buildTestRequest(provider, apiKey, baseUrl)
            val response = testClient.newCall(request).execute()
            val latencyMs = System.currentTimeMillis() - startTime

            response.use { resp ->
                when (resp.code) {
                    200 -> AITestState.Success(latencyMs)
                    401, 403 -> AITestState.Error("API Key 无效")
                    429 -> AITestState.Error("请求过于频繁")
                    else -> AITestState.Error("服务返回 ${resp.code}")
                }
            }
        } catch (e: java.net.SocketTimeoutException) {
            AITestState.Error("连接超时")
        } catch (e: java.net.UnknownHostException) {
            AITestState.Error("无法解析主机")
        } catch (e: java.net.ConnectException) {
            AITestState.Error("连接被拒绝")
        } catch (e: Exception) {
            AITestState.Error(e.message ?: "未知错误")
        }
    }

    /**
     * 测试并更新配置状态
     */
    suspend fun testAndUpdateConfig(
        provider: AIProvider,
        apiKey: String,
        baseUrl: String
    ): AITestState {
        val result = testConnection(provider, apiKey, baseUrl)
        aiServiceRepository.updateTestResult(provider, result is AITestState.Success)
        return result
    }

    /**
     * 测试所有已配置的服务
     *
     * @return 各服务商测试结果
     */
    suspend fun testAllServices(): Map<AIProvider, AITestState> {
        val configs = aiServiceRepository.getConfigs()
        return configs.map { config ->
            val key = aiServiceRepository.getKey(config.provider)
            if (key.isNullOrBlank()) {
                config.provider to AITestState.Error("未配置 API Key")
            } else {
                config.provider to testAndUpdateConfig(config.provider, key, config.baseUrl)
            }
        }.toMap()
    }

    /**
     * 获取当前最优可用服务
     * 按优先级排序，返回第一个测试通过的
     */
    suspend fun getBestAvailableService(): AIServiceConfigDTO? {
        return aiServiceRepository.getBestAvailable()
    }

    /**
     * 从服务商 API 获取可用模型列表
     *
     * @param provider 服务商类型
     * @param apiKey API Key
     * @param baseUrl Base URL
     * @return 模型 ID 列表（已排序）
     * @throws Exception 网络或解析异常
     */
    suspend fun fetchModels(
        provider: AIProvider,
        apiKey: String,
        baseUrl: String
    ): List<String> = withContext(Dispatchers.IO) {
        if (provider == AIProvider.WENXIN) {
            return@withContext emptyList()
        }

        val request = buildFetchModelsRequest(provider, apiKey, baseUrl)
        val response = testClient.newCall(request).execute()

        response.use { resp ->
            if (resp.code != 200) {
                val errorBody = resp.body?.string() ?: ""
                throw RuntimeException(
                    when (resp.code) {
                        401, 403 -> "API Key 无效"
                        429 -> "请求过于频繁"
                        else -> "服务返回 ${resp.code}: $errorBody"
                    }
                )
            }

            val body = resp.body?.string()
                ?: throw RuntimeException("响应体为空")

            parseModelList(provider, body)
        }
    }

    /**
     * 构建获取模型列表的请求
     */
    private fun buildFetchModelsRequest(
        provider: AIProvider,
        apiKey: String,
        baseUrl: String
    ): Request {
        val base = baseUrl.removeSuffix("/")
        val builder = Request.Builder()

        when (provider) {
            AIProvider.GEMINI -> {
                builder.url("${base}/models?key=$apiKey")
            }

            AIProvider.ANTHROPIC -> {
                builder.url("${base}/models")
                    .addHeader("x-api-key", apiKey)
                    .addHeader("anthropic-version", "2023-06-01")
            }

            else -> {
                // OpenAI 兼容格式（OpenAI、DeepSeek、通义千问、Kimi、自定义）
                builder.url("${base}/models")
                    .addHeader("Authorization", "Bearer $apiKey")
            }
        }

        return builder.build()
    }

    /**
     * 解析模型列表响应
     */
    private fun parseModelList(provider: AIProvider, body: String): List<String> {
        val json = JSONObject(body)

        return when (provider) {
            AIProvider.GEMINI -> {
                // Gemini: {"models": [{"name": "models/gemini-2.0-flash", ...}]}
                val models = json.optJSONArray("models") ?: return emptyList()
                (0 until models.length())
                    .mapNotNull { i ->
                        models.optJSONObject(i)
                            ?.optString("name")
                            ?.removePrefix("models/")
                    }
                    .filter { it.isNotBlank() }
            }

            else -> {
                // OpenAI 兼容格式: {"data": [{"id": "model-name", ...}]}
                val data = json.optJSONArray("data") ?: return emptyList()
                (0 until data.length())
                    .mapNotNull { i ->
                        data.optJSONObject(i)?.optString("id")
                    }
                    .filter { it.isNotBlank() }
            }
        }.sorted()
    }

    /**
     * 构建测试请求
     */
    private fun buildTestRequest(
        provider: AIProvider,
        apiKey: String,
        baseUrl: String
    ): Request {
        val url = buildTestUrl(provider, baseUrl)
        val builder = Request.Builder().url(url)

        when (provider) {
            AIProvider.GEMINI -> {
                // Gemini 使用 query parameter 传递 key
                val separator = if (url.contains("?")) "&" else "?"
                builder.url("$url${separator}key=$apiKey")
            }

            AIProvider.WENXIN -> {
                // 文心一言使用 access_token 接口
                builder.url("${baseUrl.removeSuffix("/")}/access_token")
                    .post(
                        okhttp3.FormBody.Builder()
                            .add("grant_type", "client_credentials")
                            .add("client_id", apiKey)
                            .build()
                    )
            }

            else -> {
                // OpenAI 兼容格式（OpenAI、DeepSeek、通义千问、Kimi、自定义）
                builder.addHeader("Authorization", "Bearer $apiKey")
            }
        }

        return builder.build()
    }

    /**
     * 构建测试 URL
     */
    private fun buildTestUrl(provider: AIProvider, baseUrl: String): String {
        val base = baseUrl.removeSuffix("/")
        return when (provider) {
            AIProvider.WENXIN -> "${base}/access_token"
            else -> "${base}/models"
        }
    }
}
