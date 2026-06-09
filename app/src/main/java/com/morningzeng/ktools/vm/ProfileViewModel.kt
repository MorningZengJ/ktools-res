package com.morningzeng.ktools.vm

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.ProfileData
import com.morningzeng.ktools.model.seal.AvatarSource
import com.morningzeng.ktools.service.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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

        /** 头像目标尺寸（px），兼顾清晰度与存储 */
        private const val AVATAR_TARGET_SIZE = 512

        /** JPEG 压缩质量 */
        private const val AVATAR_COMPRESS_QUALITY = 85

        /** 临时拍照文件名 */
        const val TEMP_PHOTO_FILE_NAME = "temp_avatar.jpg"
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

    /** 操作结果事件 */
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
     * 统一处理并保存头像。
     *
     * 无论来源是 URI 还是 Bitmap，均执行：解码 → 降采样 → 压缩 → 写入固定路径 → 更新 DataStore。
     *
     * @param source 头像来源
     * @param context Android Context
     */
    fun processAndSaveAvatar(source: AvatarSource, context: Context) {
        viewModelScope.launch {
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    when (source) {
                        is AvatarSource.FromUri -> decodeSampledBitmap(context, source.uri, AVATAR_TARGET_SIZE)
                        is AvatarSource.FromBitmap -> source.bitmap
                    }
                } ?: run {
                    _saveResult.emit(SaveResult.Error(R.string.profile_error_decode_avatar))
                    return@launch
                }

                withContext(Dispatchers.IO) {
                    val targetFile = getAvatarFile(context)
                    targetFile.outputStream().use { output ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, AVATAR_COMPRESS_QUALITY, output)
                    }
                    preferencesRepository.updateAvatarUri(targetFile.absolutePath)
                }

                _saveResult.emit(SaveResult.AvatarSaved)
            } catch (e: Exception) {
                _saveResult.emit(SaveResult.Error(R.string.profile_error_save_avatar))
            }
        }
    }

    /**
     * 删除头像，恢复为默认头像。
     */
    fun deleteAvatar(context: Context) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val file = getAvatarFile(context)
                    if (file.exists()) file.delete()
                    preferencesRepository.updateAvatarUri(null)
                }
                _saveResult.emit(SaveResult.AvatarDeleted)
            } catch (e: Exception) {
                _saveResult.emit(SaveResult.Error(R.string.profile_error_delete_avatar))
            }
        }
    }

    /**
     * 清理临时拍照文件。
     */
    fun cleanupTempPhoto(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            val tempFile = File(context.cacheDir, TEMP_PHOTO_FILE_NAME)
            if (tempFile.exists()) tempFile.delete()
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
     * 获取头像内部存储文件（供 Coil 加载用）
     */
    fun getAvatarFile(context: Context): File {
        val dir = File(context.filesDir, AVATAR_DIR)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, AVATAR_FILE)
    }

    /**
     * 从 Content URI 解码降采样 Bitmap。
     *
     * 先读取原始尺寸计算 inSampleSize，再解码为目标尺寸。
     */
    private fun decodeSampledBitmap(context: Context, uri: android.net.Uri, targetSize: Int): Bitmap? {
        // 第一遍：仅读取尺寸
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }

        // 计算降采样率
        options.inSampleSize = calculateInSampleSize(options, targetSize, targetSize)
        options.inJustDecodeBounds = false

        // 第二遍：实际解码
        return context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    }

    private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val (height, width) = options.outHeight to options.outWidth
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    sealed class SaveResult {
        data object Success : SaveResult()
        data object NicknameEmpty : SaveResult()
        data object AvatarSaved : SaveResult()
        data object AvatarDeleted : SaveResult()
        data class Error(
            @StringRes val messageRes: Int,
            val args: List<Any> = emptyList()
        ) : SaveResult()
    }
}
