package com.morningzeng.ktools.service.retrofit

import com.morningzeng.ktools.model.dto.JustMySocksDTO
import retrofit2.Response
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * @author Morning Zeng
 * @since 2025-03-12
 */
interface JustMySocksService {

    @POST("members/getbwcounter.php")
    suspend fun search(
        @Query("service") service: String,
        @Query("id") id: String
    ): Response<JustMySocksDTO>

}