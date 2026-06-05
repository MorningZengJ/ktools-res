package com.morningzeng.ktools.service.retrofit

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * @author Morning Zeng
 * @since 2025-03-12
 */
interface JustMySocksService {

    @GET("members/getbwcounter.php")
    suspend fun search(
        @Query("service") service: String,
        @Query("id") id: String
    ): Response<ResponseBody>

}