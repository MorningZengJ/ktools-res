package com.morningzeng.ktools.utils

import com.squareup.moshi.Moshi
import java.lang.reflect.Type

/**
 * Moshi JSON 工具类
 * 使用 KSP codegen 生成的 Adapter，无需反射方式的 KotlinJsonAdapterFactory
 *
 * @author Morning Zeng
 * @since 2025-08-01
 */
@Suppress("unused")
object MoshiUtils {
    @PublishedApi
    internal val moshi = Moshi.Builder()
        .build()

    inline fun <reified T> toJson(t: T): String {
        return moshi.adapter(T::class.java).toJson(t)
    }

    inline fun <reified T> fromJson(json: String): T? {
        return moshi.adapter(T::class.java).fromJson(json)
    }

    fun <T> fromJson(json: String, clazz: Class<T>): T? {
        return moshi.adapter(clazz).fromJson(json)
    }

    fun <T> fromJson(json: String, type: Type): T? {
        return moshi.adapter<T>(type).fromJson(json)
    }
}