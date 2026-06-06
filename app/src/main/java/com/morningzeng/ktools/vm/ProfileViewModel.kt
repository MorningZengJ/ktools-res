package com.morningzeng.ktools.vm

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.morningzeng.ktools.model.ProfileData
import com.morningzeng.ktools.service.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

/**
 * 个人信息 ViewModel
 *
 * @author Morning Zeng
 * @since 2026-06-06
 */
@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    companion object {
        private const val AVATAR_DIR = "profile"
        private const val AVATAR_FILE = "avatar.jpg"
    }

    /** 当前持久化的个人信息 */
    val profileData: StateFlow<ProfileData> = preferencesRepository.profileData
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProfileData())

    // ==================== 编辑中的临时状态 ====================

    private val _editingNickname = MutableStateFlow("")
    val editingNickname: StateFlow<String> = _editingNickname.asStateFlow()

    private val _editingEmail = MutableStateFlow("")
    val editingEmail: StateFlow<String> = _editingEmail.asStateFlow()

    private val _editingSignature = MutableStateFlow("")
    val editingSignature: StateFlow<String> = _editingSignature.asStateFlow()

    /** 保存结果事件 */
    private val _saveResult = MutableSharedFlow<SaveResult>()
    val saveResult: SharedFlow<SaveResult> = _saveResult.asSharedFlow()

    /**
     * 初始化编辑状态（从当前持久化数据填充）
     */
    fun initEditing(data: ProfileData) {
        _editingNickname.value = data.nickname
        _editingEmail.value = data.email
        _editingSignature.value = data.signature
    }

    fun updateNickname(value: String) {
        _editingNickname.value = value
    }

    fun updateEmail(value: String) {
        _editingEmail.value = value
    }

    fun updateSignature(value: String) {
        _editingSignature.value = value
    }

    /**
     * 保存头像：将源 Uri 图片复制到内部存储，更新 DataStore
     */
    fun saveAvatar(uri: Uri, context: Context) {
        viewModelScope.launch {
            try {
                val targetFile = getAvatarFile(context)
                context.contentResolver.openInputStream(uri)?.use { input ->
                    targetFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                preferencesRepository.updateAvatarUri(targetFile.absolutePath)
            } catch (e: Exception) {
                _saveResult.emit(SaveResult.Error(e.message ?: "保存头像失败"))
            }
        }
    }

    /**
     * 保存头像 Bitmap 到内部存储，更新 DataStore
     */
    fun saveAvatarBitmap(bitmap: Bitmap, context: Context) {
        viewModelScope.launch {
            try {
                val targetFile = getAvatarFile(context)
                targetFile.outputStream().use { output ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output)
                }
                preferencesRepository.updateAvatarUri(targetFile.absolutePath)
            } catch (e: Exception) {
                _saveResult.emit(SaveResult.Error(e.message ?: "保存头像失败"))
            }
        }
    }

    /**
     * 保存个人信息到 DataStore
     */
    fun saveProfile() {
        viewModelScope.launch {
            val nickname = _editingNickname.value.trim()
            if (nickname.isEmpty()) {
                _saveResult.emit(SaveResult.NicknameEmpty)
                return@launch
            }
            preferencesRepository.updateNickname(nickname)
            preferencesRepository.updateEmail(_editingEmail.value.trim())
            preferencesRepository.updateSignature(_editingSignature.value.trim())
            _saveResult.emit(SaveResult.Success)
        }
    }

    /**
     * 获取头像内部存储文件
     */
    fun getAvatarFile(context: Context): File {
        val dir = File(context.filesDir, AVATAR_DIR)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, AVATAR_FILE)
    }

    /**
     * 加载头像 Bitmap
     */
    fun loadAvatarBitmap(path: String?): Bitmap? {
        if (path == null) return null
        val file = File(path)
        if (!file.exists()) return null
        return BitmapFactory.decodeFile(file.absolutePath)
    }

    sealed class SaveResult {
        data object Success : SaveResult()
        data object NicknameEmpty : SaveResult()
        data class Error(val message: String) : SaveResult()
    }
}
