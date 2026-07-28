package com.morningzeng.ktools.service.retrofit

import com.morningzeng.ktools.model.dto.GitHubRelease
import retrofit2.http.GET
import retrofit2.http.Path

/**
 * GitHub API 服务接口
 *
 * 用于获取 GitHub 仓库的 Release 信息，实现应用更新检查功能。
 *
 * @author Morning Zeng
 * @since 2026-07-28
 */
interface GitHubApiService {

    /**
     * 获取指定仓库的最新 Release
     *
     * @param owner 仓库所有者
     * @param repo 仓库名称
     * @return 最新 Release 信息
     */
    @GET("repos/{owner}/{repo}/releases/latest")
    suspend fun getLatestRelease(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): GitHubRelease
}