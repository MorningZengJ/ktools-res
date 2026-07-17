package com.morningzeng.ktools.vm

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.LoadState
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.dto.CheckinRecord
import com.morningzeng.ktools.model.entity.CheckinSite
import com.morningzeng.ktools.model.seal.OperationResult
import com.morningzeng.ktools.model.seal.UiMessage
import com.morningzeng.ktools.service.repository.CheckinRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject

/**
 * 单站点签到状态。
 */
data class SiteCheckinState(
    val isLoggedIn: Boolean = false,
    val checkinDays: List<CheckinRecord> = emptyList(),
    val loadState: LoadState = LoadState.FINISH,
    val checkedInToday: Boolean = false,
    val checkinCount: Int = 0,
    val totalQuota: Long = 0,
    val balance: Long = 0,
)

/**
 * 签到页面 ViewModel（多站点支持）。
 *
 * 管理站点列表、各站点独立签到状态和操作。
 *
 * @author Morning Zeng
 * @since 2026-06-29
 */
@HiltViewModel
class CheckinViewModel @Inject constructor(
    application: Application,
    private val repository: CheckinRepository
) : AndroidViewModel(application) {

    // ==================== Observables ====================

    private val _sites = MutableStateFlow<List<CheckinSite>>(emptyList())
    val sites: StateFlow<List<CheckinSite>> = _sites.asStateFlow()

    private val _siteStates = MutableStateFlow<Map<Long, SiteCheckinState>>(emptyMap())
    val siteStates: StateFlow<Map<Long, SiteCheckinState>> = _siteStates.asStateFlow()

    private val _expandedSiteIds = MutableStateFlow<Set<Long>>(emptySet())
    val expandedSiteIds: StateFlow<Set<Long>> = _expandedSiteIds.asStateFlow()

    private val _loginLoadState = MutableStateFlow(LoadState.FINISH)
    val loginLoadState: StateFlow<LoadState> = _loginLoadState.asStateFlow()

    /** 当前正在进行登录的站点 ID */
    private val _loggingInSiteId = MutableStateFlow<Long?>(null)
    val loggingInSiteId: StateFlow<Long?> = _loggingInSiteId.asStateFlow()

    private val _error = MutableSharedFlow<UiMessage>()
    val error: SharedFlow<UiMessage> = _error.asSharedFlow()

    /** 正在进行签到操作的站点 ID 集合，防止同一站点重复签到 */
    private val _checkingInProgress = mutableSetOf<Long>()

    // ==================== Edit Mode ====================

    private val _isEditMode = MutableStateFlow(false)
    val isEditMode: StateFlow<Boolean> = _isEditMode.asStateFlow()

    private val _editingSite = MutableStateFlow<CheckinSite?>(null)
    val editingSite: StateFlow<CheckinSite?> = _editingSite.asStateFlow()

    // ==================== Init ====================

    init {
        viewModelScope.launch {
            repository.observeSites().collect { siteList ->
                _sites.value = siteList
                // 为新出现的站点设置初始状态并观察认证
                siteList.forEach { site ->
                    if (!_siteStates.value.containsKey(site.id)) {
                        _siteStates.value = _siteStates.value + (site.id to SiteCheckinState())
                        observeSiteAuth(site.id)
                    }
                }
                // observeSiteAuth 会在 Flow 首次发射时自动触发已登录站点的状态加载
                // 无需同步检查 isLoggedIn（Room 不允许在主线程调用同步 DAO 方法）
            }
        }
    }

    /** 观察指定站点的认证状态变化 */
    private fun observeSiteAuth(siteId: Long) {
        viewModelScope.launch {
            repository.observeAuth(siteId).collect { auth ->
                val loggedIn = auth?.isLoggedIn == true
                val current = _siteStates.value[siteId] ?: SiteCheckinState()
                _siteStates.value = _siteStates.value + (siteId to current.copy(isLoggedIn = loggedIn))
                if (loggedIn) {
                    // 在同一协程中串行加载状态，避免额外协程
                    loadStatusInternal(siteId)
                } else {
                    _siteStates.value = _siteStates.value + (siteId to SiteCheckinState())
                }
            }
        }
    }

    // ==================== Public Methods ====================

    fun login(siteId: Long, username: String, password: String) {
        if (username.isBlank() || password.isBlank()) return

        viewModelScope.launch {
            _loginLoadState.value = LoadState.LOADING
            _loggingInSiteId.value = siteId
            when (val result = repository.login(siteId, username, password)) {
                is OperationResult.Success -> {
                    _loginLoadState.value = LoadState.FINISH
                    _loggingInSiteId.value = null
                    val current = _siteStates.value[siteId] ?: SiteCheckinState()
                    _siteStates.value = _siteStates.value + (siteId to current.copy(isLoggedIn = true))
                }

                is OperationResult.Error -> {
                    _loginLoadState.value = LoadState.FAILED
                    _loggingInSiteId.value = null
                    _error.emit(UiMessage.Resource(R.string.checkin_login_error))
                }

                is OperationResult.Loading -> {}
            }
        }
    }

    /** 加载站点签到状态（公开方法：fire-and-forget） */
    fun loadStatus(siteId: Long) {
        viewModelScope.launch { loadStatusInternal(siteId) }
    }

    /** 加载站点签到状态（内部 suspend：在同一协程中串行调用） */
    private suspend fun loadStatusInternal(siteId: Long) {
        val month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"))

        val current = _siteStates.value[siteId] ?: SiteCheckinState()
        _siteStates.value = _siteStates.value + (siteId to current.copy(
            loadState = LoadState.LOADING
        ))
        when (val result = repository.getStatus(siteId, month)) {
            is OperationResult.Success -> {
                _siteStates.value = _siteStates.value + (siteId to _siteStates.value[siteId]!!.copy(
                    loadState = LoadState.FINISH,
                    checkinDays = result.data.stats.records,
                    checkedInToday = result.data.stats.checkedInToday,
                    checkinCount = result.data.stats.checkinCount,
                    totalQuota = result.data.stats.totalQuota,
                ))
                // 在同一协程中串行加载余额，避免协程泛滥
                loadBalanceInternal(siteId)
            }

            is OperationResult.Error -> {
                _siteStates.value =
                    _siteStates.value + (siteId to _siteStates.value[siteId]!!.copy(loadState = LoadState.FAILED))
                if (result.code == 401) {
                    repository.logout(siteId)
                } else {
                    _error.emit(UiMessage.Raw(result.message))
                }
            }

            is OperationResult.Loading -> {}
        }
    }

    /** 查询当前用户余额（公开方法：fire-and-forget） */
    fun loadBalance(siteId: Long) {
        viewModelScope.launch { loadBalanceInternal(siteId) }
    }

    /** 查询当前用户余额（内部 suspend：在同一协程中串行调用） */
    private suspend fun loadBalanceInternal(siteId: Long) {
        when (val result = repository.getUserSelf(siteId)) {
            is OperationResult.Success -> {
                val current = _siteStates.value[siteId] ?: SiteCheckinState()
                _siteStates.value = _siteStates.value + (siteId to current.copy(balance = result.data.quota))
            }

            is OperationResult.Error -> {
                // 静默处理，不影响其他信息展示
            }

            is OperationResult.Loading -> {}
        }
    }

    fun checkin(siteId: Long) {
        val current = _siteStates.value[siteId] ?: return

        // 防止重复签到：同一站点正在签到中或已在加载中则忽略
        if (siteId in _checkingInProgress) return
        if (current.loadState == LoadState.LOADING) return

        _checkingInProgress += siteId
        viewModelScope.launch {
            try {
                _siteStates.value = _siteStates.value + (siteId to current.copy(loadState = LoadState.LOADING))
                when (val result = repository.checkin(siteId)) {
                    is OperationResult.Success -> {
                        val rmb = Constants.Checkin.quotaToRmb(result.data.quotaAwarded)
                        _error.emit(
                            UiMessage.Resource(
                                R.string.checkin_success_with_reward,
                                listOf(rmb)
                            )
                        )
                        // 在同一协程中串行加载状态和余额，避免协程泛滥
                        loadStatusInternal(siteId)
                    }

                    is OperationResult.Error -> {
                        _siteStates.value = _siteStates.value + (siteId to current.copy(loadState = LoadState.FAILED))
                        if (result.code == 401) {
                            repository.logout(siteId)
                        } else {
                            _error.emit(UiMessage.Raw(result.message))
                        }
                    }

                    is OperationResult.Loading -> {}
                }
            } finally {
                _checkingInProgress -= siteId
            }
        }
    }

    fun logout(siteId: Long) {
        viewModelScope.launch {
            repository.logout(siteId)
            _siteStates.value = _siteStates.value + (siteId to SiteCheckinState())
            _expandedSiteIds.value = _expandedSiteIds.value - siteId
        }
    }

    fun copySite(site: CheckinSite) {
        viewModelScope.launch {
            try {
                val copied = repository.copySite(site)
                _error.emit(UiMessage.Resource(R.string.checkin_site_copied, listOf(copied.name)))
            } catch (e: Exception) {
                _error.emit(UiMessage.Raw(e.message ?: "Copy failed"))
            }
        }
    }

    /** 切换卡片展开/折叠 */
    fun toggleExpanded(siteId: Long) {
        _expandedSiteIds.value = if (siteId in _expandedSiteIds.value) {
            _expandedSiteIds.value - siteId
        } else {
            _expandedSiteIds.value + siteId
        }
    }

    // ==================== Edit Mode ====================

    /** 进入/退出编辑模式 */
    fun setEditMode(enabled: Boolean) {
        _isEditMode.value = enabled
    }

    /** 打开站点编辑对话框 */
    fun startEdit(site: CheckinSite) {
        _editingSite.value = site
    }

    /** 保存站点编辑 */
    fun saveEdit(name: String, baseUrl: String, description: String) {
        val site = _editingSite.value ?: return
        if (name.isBlank() || baseUrl.isBlank()) return
        viewModelScope.launch {
            val updated = site.copy(
                name = name.trim(),
                baseUrl = baseUrl.trim(),
                description = description.trim(),
                updatedAt = System.currentTimeMillis()
            )
            repository.upsertSite(updated)
            _editingSite.value = null
            _error.emit(UiMessage.Resource(R.string.checkin_site_updated))
            _isEditMode.value = false
        }
    }

    /** 取消编辑 */
    fun cancelEdit() {
        _editingSite.value = null
    }

    /** 删除站点（至少保留一个） */
    fun deleteSite(site: CheckinSite) {
        viewModelScope.launch {
            val currentSites = _sites.value
            if (currentSites.size <= 1) {
                _error.emit(UiMessage.Resource(R.string.checkin_delete_last_site_error))
                return@launch
            }
            repository.deleteSite(site)
            _error.emit(UiMessage.Resource(R.string.checkin_site_deleted))
        }
    }

    /** 拖拽排序后持久化新顺序 */
    fun reorderSites(newSites: List<CheckinSite>) {
        val withNewOrder = newSites.mapIndexed { index, site ->
            site.copy(sortOrder = index, updatedAt = System.currentTimeMillis())
        }
        _sites.value = withNewOrder
        viewModelScope.launch {
            repository.reorderSites(withNewOrder)
        }
    }

    // ==================== Helper ====================

    /** 获取站点状态，若不存在则返回默认 */
    fun getSiteState(siteId: Long): SiteCheckinState {
        return _siteStates.value[siteId] ?: SiteCheckinState()
    }
}
