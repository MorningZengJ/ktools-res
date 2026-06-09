package com.morningzeng.ktools.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.AIProvider
import com.morningzeng.ktools.model.dto.AIServiceConfigDTO
import com.morningzeng.ktools.model.seal.AIModelLoadState
import com.morningzeng.ktools.model.seal.AITestState
import com.morningzeng.ktools.service.AIService
import com.morningzeng.ktools.service.repository.AIServiceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * AI 设置页面 ViewModel
 *
 * @author Morning Zeng
 * @since 2026-06-08
 */
@HiltViewModel
class AISettingsViewModel @Inject constructor(
    private val aiServiceRepository: AIServiceRepository,
    private val aiService: AIService
) : ViewModel() {

    // ==================== 状态 ====================

    private val _configs = MutableStateFlow<List<AIServiceConfigDTO>>(emptyList())
    val configs: StateFlow<List<AIServiceConfigDTO>> = _configs.asStateFlow()

    private val _isEnabled = MutableStateFlow(false)
    val isEnabled: StateFlow<Boolean> = _isEnabled.asStateFlow()

    private val _autoSelect = MutableStateFlow(true)
    val autoSelect: StateFlow<Boolean> = _autoSelect.asStateFlow()

    private val _testStates = MutableStateFlow<Map<AIProvider, AITestState>>(emptyMap())
    val testStates: StateFlow<Map<AIProvider, AITestState>> = _testStates.asStateFlow()

    // ==================== 编辑状态 ====================

    private val _showEditDialog = MutableStateFlow(false)
    val showEditDialog: StateFlow<Boolean> = _showEditDialog.asStateFlow()

    private val _isNewService = MutableStateFlow(true)
    val isNewService: StateFlow<Boolean> = _isNewService.asStateFlow()

    private val _editingProvider = MutableStateFlow(AIProvider.OPENAI)
    val editingProvider: StateFlow<AIProvider> = _editingProvider.asStateFlow()

    private val _editingKey = MutableStateFlow("")
    val editingKey: StateFlow<String> = _editingKey.asStateFlow()

    private val _editingBaseUrl = MutableStateFlow("")
    val editingBaseUrl: StateFlow<String> = _editingBaseUrl.asStateFlow()

    private val _editingModel = MutableStateFlow("")
    val editingModel: StateFlow<String> = _editingModel.asStateFlow()

    private val _editingTestState = MutableStateFlow<AITestState>(AITestState.Idle)
    val editingTestState: StateFlow<AITestState> = _editingTestState.asStateFlow()

    private val _modelLoadState = MutableStateFlow<AIModelLoadState>(AIModelLoadState.Idle)
    val modelLoadState: StateFlow<AIModelLoadState> = _modelLoadState.asStateFlow()

    init {
        loadSettings()
    }

    // ==================== 初始化 ====================

    private fun loadSettings() {
        viewModelScope.launch {
            aiServiceRepository.configs.collect { configs ->
                _configs.value = configs
            }
        }
        viewModelScope.launch {
            aiServiceRepository.isEnabled.collect { enabled ->
                _isEnabled.value = enabled
            }
        }
        viewModelScope.launch {
            aiServiceRepository.autoSelect.collect { autoSelect ->
                _autoSelect.value = autoSelect
            }
        }
    }

    // ==================== 全局设置 ====================

    fun setEnabled(enabled: Boolean) {
        viewModelScope.launch {
            aiServiceRepository.setEnabled(enabled)
        }
    }

    fun setAutoSelect(autoSelect: Boolean) {
        viewModelScope.launch {
            aiServiceRepository.setAutoSelect(autoSelect)
        }
    }

    // ==================== 服务管理 ====================

    fun addService(provider: AIProvider) {
        viewModelScope.launch {
            aiServiceRepository.addConfig(
                AIServiceConfigDTO(provider = provider)
            )
        }
    }

    fun removeService(provider: AIProvider) {
        viewModelScope.launch {
            aiServiceRepository.deleteConfig(provider)
            // 清除测试状态
            _testStates.value = _testStates.value.toMutableMap().apply {
                remove(provider)
            }
        }
    }

    fun reorderConfigs(orderedConfigs: List<AIServiceConfigDTO>) {
        viewModelScope.launch {
            aiServiceRepository.reorderConfigs(orderedConfigs.map { it.provider })
        }
    }

    // ==================== 编辑对话框 ====================

    fun startAddService() {
        _isNewService.value = true
        val availableProviders = AIProvider.entries.filter { provider ->
            _configs.value.none { it.provider == provider }
        }
        _editingProvider.value = availableProviders.firstOrNull() ?: AIProvider.CUSTOM
        _editingKey.value = ""
        _editingBaseUrl.value = _editingProvider.value.defaultBaseUrl
        _editingModel.value = _editingProvider.value.defaultModel
        _editingTestState.value = AITestState.Idle
        _showEditDialog.value = true
        loadCachedModels(_editingProvider.value)
    }

    fun startEditService(config: AIServiceConfigDTO) {
        _isNewService.value = false
        _editingProvider.value = config.provider
        _editingKey.value = aiServiceRepository.getKey(config.provider) ?: ""
        _editingBaseUrl.value = config.baseUrl
        _editingModel.value = config.model
        _editingTestState.value = AITestState.Idle
        _showEditDialog.value = true
        loadCachedModels(config.provider)
    }

    fun updateEditingProvider(provider: AIProvider) {
        _editingProvider.value = provider
        // 切换服务商时更新默认值
        if (_isNewService.value) {
            _editingBaseUrl.value = provider.defaultBaseUrl
            _editingModel.value = provider.defaultModel
        }
        _editingTestState.value = AITestState.Idle
        loadCachedModels(provider)
    }

    fun updateEditingKey(key: String) {
        _editingKey.value = key
        _editingTestState.value = AITestState.Idle
        _modelLoadState.value = AIModelLoadState.Idle
    }

    fun updateEditingBaseUrl(url: String) {
        _editingBaseUrl.value = url
        _editingTestState.value = AITestState.Idle
        _modelLoadState.value = AIModelLoadState.Idle
    }

    fun updateEditingModel(model: String) {
        _editingModel.value = model
    }

    fun testEditingConnection() {
        val provider = _editingProvider.value
        val key = _editingKey.value
        val baseUrl = _editingBaseUrl.value

        if (key.isBlank()) return

        viewModelScope.launch {
            _editingTestState.value = AITestState.Testing
            val result = aiService.testConnection(provider, key, baseUrl)
            _editingTestState.value = result
        }
    }

    /**
     * 从服务商 API 获取可用模型列表
     */
    fun fetchModels() {
        val provider = _editingProvider.value
        val key = _editingKey.value
        val baseUrl = _editingBaseUrl.value

        if (key.isBlank()) return

        viewModelScope.launch {
            _modelLoadState.value = AIModelLoadState.Loading
            _modelLoadState.value = try {
                val models = aiService.fetchModels(provider, key, baseUrl)
                if (models.isEmpty()) {
                    AIModelLoadState.Error(R.string.ai_error_no_model)
                } else {
                    // 持久化缓存
                    aiServiceRepository.saveCachedModels(provider, models)
                    AIModelLoadState.Success(models)
                }
            } catch (e: Exception) {
                AIModelLoadState.Error(R.string.ai_error_unknown)
            }
        }
    }

    /**
     * 加载指定服务商的缓存模型列表
     */
    private fun loadCachedModels(provider: AIProvider) {
        viewModelScope.launch {
            val cached = aiServiceRepository.getCachedModels(provider)
            _modelLoadState.value = if (cached.isNotEmpty()) {
                AIModelLoadState.Success(cached)
            } else {
                AIModelLoadState.Idle
            }
        }
    }

    fun saveEditingConfig() {
        val provider = _editingProvider.value
        val key = _editingKey.value
        val baseUrl = _editingBaseUrl.value
        val model = _editingModel.value

        if (key.isBlank()) return

        viewModelScope.launch {
            // 保存 Key
            aiServiceRepository.saveKey(provider, key)

            if (_isNewService.value) {
                // 添加新配置
                aiServiceRepository.addConfig(
                    AIServiceConfigDTO(
                        provider = provider,
                        baseUrl = baseUrl.ifBlank { provider.defaultBaseUrl },
                        model = model.ifBlank { provider.defaultModel }
                    )
                )
            } else {
                // 更新现有配置
                val existing = _configs.value.firstOrNull { it.provider == provider }
                if (existing != null) {
                    aiServiceRepository.updateConfig(
                        existing.copy(
                            baseUrl = baseUrl.ifBlank { provider.defaultBaseUrl },
                            model = model.ifBlank { provider.defaultModel }
                        )
                    )
                }
            }

            _showEditDialog.value = false
        }
    }

    fun dismissEditDialog() {
        _showEditDialog.value = false
    }

    // ==================== 测试连接 ====================

    fun testConnection(provider: AIProvider) {
        val config = _configs.value.firstOrNull { it.provider == provider } ?: return
        val key = aiServiceRepository.getKey(provider) ?: return

        viewModelScope.launch {
            _testStates.value = _testStates.value.toMutableMap().apply {
                put(provider, AITestState.Testing)
            }
            val result = aiService.testAndUpdateConfig(provider, key, config.baseUrl)
            _testStates.value = _testStates.value.toMutableMap().apply {
                put(provider, result)
            }
        }
    }

    fun testAllConnections() {
        viewModelScope.launch {
            // 设置所有为 Testing
            val testingStates = _configs.value.associate { it.provider to AITestState.Testing }
            _testStates.value = testingStates

            // 逐个测试
            val results = aiService.testAllServices()
            _testStates.value = results
        }
    }
}
