package com.morningzeng.ktools.di.annotations

import javax.inject.Qualifier

/**
 * 测试用 OkHttpClient 限定符
 *
 * 用于 AI 服务连接测试，超时时间较短。
 *
 * @author Morning Zeng
 * @since 2026-06-09
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class TestOkHttpClient
