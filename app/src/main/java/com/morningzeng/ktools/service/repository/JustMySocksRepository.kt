package com.morningzeng.ktools.service.repository

import com.morningzeng.ktools.di.annotations.JustMySocksRetrofit
import com.morningzeng.ktools.model.dto.JustMySocksDTO
import com.morningzeng.ktools.service.retrofit.JustMySocksService
import retrofit2.Response
import retrofit2.Retrofit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * @author Morning Zeng
 * @since 2025-03-12
 */
@Singleton
class JustMySocksRepository @Inject constructor(
    @JustMySocksRetrofit private val retrofit: Retrofit
) {
    private val service by lazy { retrofit.create(JustMySocksService::class.java) }

    suspend fun getBandwidth(service: String, id: String): Response<JustMySocksDTO> =
        this.service.search(service, id)
}
