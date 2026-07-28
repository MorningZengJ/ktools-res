package com.morningzeng.ktools.di.annotations

import javax.inject.Qualifier

/**
 * GitHub API Retrofit 限定符
 *
 * 用于区分 GitHub API 的 Retrofit 实例和其他 Retrofit 实例
 *
 * @author Morning Zeng
 * @since 2026-07-28
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class GitHubRetrofit