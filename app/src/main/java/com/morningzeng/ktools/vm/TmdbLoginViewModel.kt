package com.morningzeng.ktools.vm

import android.app.Application
import com.morningzeng.ktools.utils.Logger
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.morningzeng.ktools.R
import com.morningzeng.ktools.config.KeyStoreManager
import app.moviebase.tmdb.core.TmdbException
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.service.repository.WatchlistRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * TMDB OAuth 登录页 ViewModel
 *
 * 流程：
 * 1. 调用 createRequestToken 获取 request_token
 * 2. 构造授权 URL 供 WebView 加载
 * 3. WebView 拦截 ktools://tmdb-auth 回调，提取 request_token
 * 4. 调用 createAccessToken 交换 access_token 并持久化
 *
 * @author Morning Zeng
 * @since 2026-07-20
 */
@HiltViewModel
class TmdbLoginViewModel @Inject constructor(
    application: Application,
    private val watchlistRepository: WatchlistRepository,
) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "TmdbLoginVM"
    }

    /**
     * 从异常中提取用户可读的错误信息。
     * TmdbException 使用结构化的 statusMessage；status code 3 特指 v4 权限问题。
     */
    private fun extractUserErrorMessage(error: Throwable?): String {
        val context = getApplication<Application>()
        return when (error) {
            is TmdbException -> {
                if (error.statusCode == 3) {
                    context.getString(R.string.tmdb_login_v4_permission_error)
                } else {
                    error.tmdbResponse.statusMessage.ifBlank { context.getString(R.string.tmdb_login_failed) }
                }
            }
            else -> error?.message ?: context.getString(R.string.tmdb_login_failed)
        }
    }

    // ──────────── StateFlow（Compose collectAsState） ────────────

    private val _isLoading = MutableStateFlow(false)
    val isLoading: kotlinx.coroutines.flow.StateFlow<Boolean> = _isLoading

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: kotlinx.coroutines.flow.StateFlow<String?> = _errorMessage

    // 供 WebView 回调使用的 request_token（必须先于 approvalUrl 声明）
    private val _requestToken = MutableStateFlow<String?>(null)

    // 授权页 URL（基于 request_token 派生）
    val approvalUrl = _requestToken.map { token ->
        token?.let { "${Constants.Tmdb.AUTH_APPROVE_URL}?request_token=$it" }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // 一次性事件：登录成功
    private val _loginSuccess = MutableSharedFlow<Unit>()
    val loginSuccess = _loginSuccess.asSharedFlow()

    // ──────────── Actions ────────────

    /**
     * 创建 request token 并构造授权 URL
     */
    fun createRequestToken() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                val result = watchlistRepository.createTmdbRequestToken()
                if (result.isSuccess) {
                    val token = result.getOrThrow()
                    _requestToken.value = token.requestToken
                } else {
                    val error = result.exceptionOrNull()
                    Logger.e(TAG, "createRequestToken 失败: ${error?.message}", error)
                    _errorMessage.value = extractUserErrorMessage(error)
                }
            } catch (e: Exception) {
                Logger.e(TAG, "createRequestToken 失败", e)
                _errorMessage.value = extractUserErrorMessage(e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * WebView 拦截到 ktools://tmdb-auth 回调后调用此方法
     * 用 request_token 交换 access_token
     */
    fun onRequestTokenReceived(requestToken: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                val result = watchlistRepository.createTmdbAccessToken(requestToken)
                if (result.isSuccess) {
                    val tokenResponse = result.getOrThrow()
                    if (tokenResponse.success == true && !tokenResponse.accessToken.isNullOrBlank()) {
                        KeyStoreManager.saveTmdbToken(getApplication(), tokenResponse.accessToken)
                        _loginSuccess.emit(Unit)
                    } else {
                        _errorMessage.value = tokenResponse.statusMessage.ifBlank {
                            getApplication<Application>().getString(R.string.tmdb_login_failed)
                        }
                    }
                } else {
                    Logger.e(
                        TAG,
                        "createAccessToken 失败: ${result.exceptionOrNull()?.message}",
                        result.exceptionOrNull()
                    )
                    _errorMessage.value = extractUserErrorMessage(result.exceptionOrNull())
                }
            } catch (e: Exception) {
                Logger.e(TAG, "createAccessToken 失败", e)
                _errorMessage.value = extractUserErrorMessage(e)
            } finally {
                _isLoading.value = false
            }
        }
    }
}
