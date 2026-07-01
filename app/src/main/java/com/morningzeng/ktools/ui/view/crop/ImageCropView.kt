package com.morningzeng.ktools.ui.view.crop

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.canhub.cropper.CropImageContract
import com.canhub.cropper.CropImageContractOptions
import com.canhub.cropper.CropImageOptions
import com.canhub.cropper.CropImageView
import com.morningzeng.ktools.model.dto.CropConfig
import com.morningzeng.ktools.ui.navigation.LocalNavController
import com.morningzeng.ktools.ui.theme.AnimationDurations
import com.morningzeng.ktools.ui.theme.Dimens
import java.io.File

/**
 * 裁切主页面
 *
 * 沉浸式全屏裁切体验：控件以浮层形式叠加。
 * - 左上角悬浮返回按钮
 * - 底部半透明操作栏（旋转/翻转/重置 + 确认）
 * - 入场渐显动画
 *
 * 基于 CanHub Cropper 4.x CropImageContract API 实现。
 *
 * @param sourceUri 待裁切图片的 URI
 * @param config 裁切配置（默认使用 [CropConfig] 默认值）
 *
 * @author Morning Zeng
 * @since 2026-06-10
 */
@Suppress("DEPRECATION")
@Composable
fun ImageCropView(
    sourceUri: Uri,
    config: CropConfig = CropConfig()
) {
    val navController = LocalNavController.current
    val context = LocalContext.current

    var rotationDegrees by remember { mutableStateOf(0) }
    var flipHorizontally by remember { mutableStateOf(false) }
    var isProcessing by remember { mutableStateOf(false) }

    val cropImageLauncher = rememberLauncherForActivityResult(
        contract = CropImageContract()
    ) { result ->
        isProcessing = false
        if (result.error == null) {
            result.uriContent?.let { uri ->
                navController.previousBackStackEntry
                    ?.savedStateHandle
                    ?.set(CROP_RESULT_KEY, uri.toString())
            }
        }
        navController.popBackStack()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CropColors.background)
    ) {
        // ==================== 裁切区域（全屏） ====================
        // 裁切 UI 由 CropImageActivity 提供，此处仅作为浮层容器

        // ==================== 浮层控件（渐显入场） ====================

        AnimatedVisibility(
            visible = true,
            enter = fadeIn(animationSpec = tween(durationMillis = AnimationDurations.normal)),
            exit = fadeOut(animationSpec = tween(durationMillis = AnimationDurations.fast))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // 左上角：悬浮返回按钮
                FloatingBackButton(
                    onClick = { navController.popBackStack() },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(
                            start = Dimens.spacingSm,
                            top = Dimens.spacingSm
                        )
                )

                // 底部：操作栏
                CropToolbar(
                    isProcessing = isProcessing,
                    onRotateLeft = { rotationDegrees = (rotationDegrees - 90 + 360) % 360 },
                    onRotateRight = { rotationDegrees = (rotationDegrees + 90) % 360 },
                    onFlip = { flipHorizontally = !flipHorizontally },
                    onReset = {
                        rotationDegrees = 0
                        flipHorizontally = false
                    },
                    onConfirm = {
                        isProcessing = true
                        cropImageLauncher.launch(
                            CropImageContractOptions(
                                uri = sourceUri,
                                cropImageOptions = CropImageOptions().apply {
                                    cropShape = when (config.cropShape) {
                                        CropConfig.CropShape.OVAL -> CropImageView.CropShape.OVAL
                                        CropConfig.CropShape.RECTANGLE -> CropImageView.CropShape.RECTANGLE
                                    }
                                    fixAspectRatio = true
                                    aspectRatioX = config.aspectRatioX
                                    aspectRatioY = config.aspectRatioY
                                    autoZoomEnabled = config.autoZoomEnabled
                                    guidelines = if (config.showGrid) {
                                        CropImageView.Guidelines.ON
                                    } else {
                                        CropImageView.Guidelines.OFF
                                    }
                                    scaleType = CropImageView.ScaleType.FIT_CENTER
                                    outputCompressFormat = config.compressFormat
                                    outputCompressQuality = config.compressQuality
                                    if (rotationDegrees != 0) {
                                        rotationDegrees = rotationDegrees
                                    }
                                    if (flipHorizontally) {
                                        this.flipHorizontally = true
                                    }
                                }
                            )
                        )
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}

/**
 * 悬浮返回按钮
 *
 * 半透明圆形背景 + 返回箭头，叠加在裁切图片上方。
 */
@Composable
private fun FloatingBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(CropColors.floatingButtonBackground)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = null,
            tint = CropColors.onBackground,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * 将 Bitmap 写入缓存临时文件，返回 FileProvider content URI
 */
private fun saveBitmapToTempFile(
    context: android.content.Context,
    bitmap: Bitmap
): Uri? {
    return try {
        val tempFile = File(context.cacheDir, CROP_TEMP_FILE_NAME)
        tempFile.outputStream().use { output ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, CropConfig.DEFAULT_COMPRESS_QUALITY, output)
        }
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile
        )
    } catch (_: Exception) {
        null
    }
}

/** 裁切结果在 SavedStateHandle 中的键 */
const val CROP_RESULT_KEY = "croppedUri"

/** 裁切临时文件名 */
private const val CROP_TEMP_FILE_NAME = "crop_temp.jpg"

/**
 * 裁切页面颜色常量
 */
internal object CropColors {
    val background = Color(0xFF0A0A0A)
    val onBackground = Color.White
    val floatingButtonBackground = Color.Black.copy(alpha = 0.45f)
    val toolbarBackground = Color.Black.copy(alpha = 0.7f)
    val toolbarGlow = Color.White.copy(alpha = 0.06f)
    val buttonActive = Color.White.copy(alpha = 0.9f)
    val buttonDisabled = Color.White.copy(alpha = 0.25f)
}