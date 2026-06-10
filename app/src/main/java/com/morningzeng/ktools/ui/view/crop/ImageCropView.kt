package com.morningzeng.ktools.ui.view.crop

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import com.canhub.cropper.CropImageView
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.dto.CropConfig
import com.morningzeng.ktools.ui.navigation.LocalNavController
import java.io.File

/**
 * 裁切主页面
 *
 * 暗色沉浸式全屏页面，嵌入 [CropImageView] 提供裁切操作。
 * 裁切完成后将结果 URI 写入 SavedStateHandle 并返回上一页。
 *
 * @param sourceUri 待裁切图片的 URI
 * @param config 裁切配置（默认使用 [CropConfig] 默认值）
 *
 * @author Morning Zeng
 * @since 2026-06-10
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageCropView(
    sourceUri: Uri,
    config: CropConfig = CropConfig()
) {
    val navController = LocalNavController.current
    val context = LocalContext.current

    var isProcessing by remember { mutableStateOf(false) }
    var cropImageViewRef by remember { mutableStateOf<CropImageView?>(null) }

    // 裁切完成回调：写入临时文件 → 传回 SavedStateHandle → 返回
    val onCropComplete: (Uri?) -> Unit = remember(navController) {
        { croppedUri ->
            isProcessing = false
            if (croppedUri != null) {
                navController.previousBackStackEntry
                    ?.savedStateHandle
                    ?.set(CROP_RESULT_KEY, croppedUri.toString())
            }
            navController.popBackStack()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            cropImageViewRef?.setOnCropImageCompleteListener(null)
            cropImageViewRef = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CropColors.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // ==================== 顶部栏 ====================

            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.crop_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = CropColors.onBackground
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = null,
                            tint = CropColors.onBackground
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CropColors.topBarBackground,
                    titleContentColor = CropColors.onBackground
                )
            )

            // ==================== 裁切区域 ====================

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    factory = { ctx ->
                        CropImageView(ctx).apply {
                            cropImageViewRef = this

                            // 裁切形状
                            cropShape = when (config.cropShape) {
                                CropConfig.CropShape.OVAL -> CropImageView.CropShape.OVAL
                                CropConfig.CropShape.RECTANGLE -> CropImageView.CropShape.RECTANGLE
                            }

                            // 固定比例
                            setFixedAspectRatio(true)
                            setAspectRatio(config.aspectRatioX, config.aspectRatioY)

                            // 自动缩放
                            isAutoZoomEnabled = config.autoZoomEnabled

                            // 引导线
                            guidelines = if (config.showGrid) {
                                CropImageView.Guidelines.ON
                            } else {
                                CropImageView.Guidelines.OFF
                            }

                            // 缩放模式
                            scaleType = CropImageView.ScaleType.FIT_CENTER

                            // 裁切完成监听
                            setOnCropImageCompleteListener { _, result ->
                                val uri = if (result.isSuccessful) {
                                    // 将裁切结果写入临时文件，返回 content URI
                                    result.bitmap?.let { bitmap ->
                                        saveBitmapToTempFile(ctx, bitmap)
                                    }
                                } else {
                                    null
                                }
                                onCropComplete(uri)
                            }

                            // 加载图片
                            setImageUriAsync(sourceUri)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // ==================== 底部操作栏 ====================

            CropToolbar(
                isProcessing = isProcessing,
                onRotateLeft = {
                    cropImageViewRef?.rotateImage(-90)
                },
                onRotateRight = {
                    cropImageViewRef?.rotateImage(90)
                },
                onFlip = {
                    cropImageViewRef?.flipImageHorizontally()
                },
                onReset = {
                    cropImageViewRef?.resetCropRect()
                },
                onConfirm = {
                    isProcessing = true
                    cropImageViewRef?.croppedImageAsync()
                }
            )
        }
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
private object CropColors {
    val background = Color(0xFF121212)
    val topBarBackground = Color.Black.copy(alpha = 0.6f)
    val onBackground = Color.White
}
