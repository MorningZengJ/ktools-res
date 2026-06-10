package com.morningzeng.ktools.ui.view

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import com.canhub.cropper.CropImageContract
import com.canhub.cropper.CropImageContractOptions
import com.canhub.cropper.CropImageOptions
import com.canhub.cropper.CropImageView
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.seal.AvatarSource
import com.morningzeng.ktools.ui.theme.AnimationDurations
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.ui.view.profile.ProfileBasicInfoCard
import com.morningzeng.ktools.ui.view.profile.ProfileContactCard
import com.morningzeng.ktools.ui.view.profile.ProfileHeaderSection
import com.morningzeng.ktools.ui.view.profile.ProfileSignatureCard
import com.morningzeng.ktools.vm.MainViewModel
import com.morningzeng.ktools.vm.ProfileViewModel
import kotlinx.coroutines.delay
import java.io.File

/**
 * 个人信息页面
 *
 * Hero Banner + 分区信息卡片 + 瀑布入场动画。
 *
 * @author Morning Zeng
 * @since 2026-06-06
 */
@Composable
fun ProfileView(
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val mainViewModel: MainViewModel = hiltViewModel()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    // 状态收集
    val profileData by viewModel.profileData.collectAsState()
    val editingNickname by viewModel.editingNickname.collectAsState()
    val editingEmail by viewModel.editingEmail.collectAsState()
    val editingSignature by viewModel.editingSignature.collectAsState()

    // 编辑状态初始化
    LaunchedEffect(profileData) {
        viewModel.initEditing(profileData)
    }

    // TopBar 标题
    val profileTitle = stringResource(R.string.profile_title)
    LaunchedEffect(Unit) {
        mainViewModel.modifyTopBarTitle(profileTitle)
    }

    // 注册 TopBar 保存回调（进入时注册，离开时清除）
    DisposableEffect(Unit) {
        mainViewModel.setTopBarSaveCallback { viewModel.saveProfile() }
        onDispose { mainViewModel.setTopBarSaveCallback(null) }
    }

    // 操作结果监听
    val saveSuccessMsg = stringResource(R.string.profile_save_success)
    val nicknameEmptyMsg = stringResource(R.string.profile_nickname_empty)
    val avatarDeletedMsg = stringResource(R.string.profile_avatar_deleted)
    LaunchedEffect(Unit) {
        viewModel.saveResult.collect { result ->
            val message = when (result) {
                is ProfileViewModel.SaveResult.Success -> saveSuccessMsg
                is ProfileViewModel.SaveResult.NicknameEmpty -> nicknameEmptyMsg
                is ProfileViewModel.SaveResult.AvatarSaved -> null
                is ProfileViewModel.SaveResult.AvatarDeleted -> avatarDeletedMsg
                is ProfileViewModel.SaveResult.Error -> context.getString(result.messageRes, *result.args.toTypedArray())
            }
            message?.let { snackbarHostState.showSnackbar(it) }
        }
    }

    // ==================== 瀑布入场动画 ====================

    var visibleSectionCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        repeat(4) { index ->
            delay((AnimationDurations.listItemDelay * 2).toLong())
            visibleSectionCount = index + 1
        }
    }

    // ==================== 头像选择与裁切 ====================

    var showSourceDialog by remember { mutableStateOf(false) }

    // 拍照临时文件
    val tempPhotoFile = remember { File(context.cacheDir, ProfileViewModel.TEMP_PHOTO_FILE_NAME) }
    val tempPhotoUri = remember {
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempPhotoFile
        )
    }

    /**
     * 裁切选项（共享配置）
     *
     * isAutoZoomEnabled = false  → 跳过自动缩放计算，加速初始化
     * outputRequestWidth/Height  → 输出 256px，减少内存占用
     */
    val cropOptions = remember {
        CropImageOptions(
            cropShape = CropImageView.CropShape.OVAL,
            fixAspectRatio = true,
            aspectRatioX = 1,
            aspectRatioY = 1,
            outputRequestWidth = 256,
            outputRequestHeight = 256,
            outputCompressFormat = android.graphics.Bitmap.CompressFormat.JPEG,
            outputCompressQuality = 90,
            allowFlipping = true,
            allowRotation = true,
            showCropOverlay = true,
            autoZoomEnabled = false,
            guidelines = CropImageView.Guidelines.ON,
            activityTitle = context.getString(R.string.profile_change_avatar),
            activityMenuIconColor = android.graphics.Color.WHITE
        )
    }

    // 裁切启动器（CropImageContract — 库推荐的 Activity 方案）
    val cropLauncher = rememberLauncherForActivityResult(
        contract = CropImageContract()
    ) { result ->
        if (result.isSuccessful) {
            result.uriContent?.let { croppedUri ->
                viewModel.processAndSaveAvatar(AvatarSource.FromUri(croppedUri), context)
            }
        }
        viewModel.cleanupTempPhoto(context)
    }

    /**
     * 启动裁切流程
     */
    fun launchCrop(sourceUri: Uri) {
        cropLauncher.launch(CropImageContractOptions(sourceUri, cropOptions))
    }

    // 相册选择器（选中后直接跳转裁切 Activity）
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let { launchCrop(it) }
    }

    // 拍照（完成后直接跳转裁切 Activity）
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        if (success) {
            launchCrop(tempPhotoUri)
        } else {
            viewModel.cleanupTempPhoto(context)
        }
    }

    // 相机权限请求
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted: Boolean ->
        if (granted) {
            cameraLauncher.launch(tempPhotoUri)
        }
    }

    /**
     * 启动相机拍照，先检查权限
     */
    fun launchCamera() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            cameraLauncher.launch(tempPhotoUri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // 来源选择对话框（相册 / 拍照 / 删除）
    if (showSourceDialog) {
        val hasAvatar = profileData.avatarUri != null
        AlertDialog(
            onDismissRequest = { showSourceDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Person,
                    contentDescription = null
                )
            },
            title = { Text(stringResource(R.string.profile_change_avatar)) },
            confirmButton = {
                TextButton(onClick = {
                    showSourceDialog = false
                    galleryLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }) {
                    Text(stringResource(R.string.profile_avatar_from_gallery))
                }
            },
            dismissButton = {
                Row {
                    if (hasAvatar) {
                        TextButton(onClick = {
                            showSourceDialog = false
                            viewModel.deleteAvatar(context)
                        }) {
                            Text(
                                text = stringResource(R.string.profile_avatar_delete),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(modifier = Modifier.width(Dimens.spacingXs))
                    }
                    TextButton(onClick = {
                        showSourceDialog = false
                        launchCamera()
                    }) {
                        Text(stringResource(R.string.profile_avatar_take_photo))
                    }
                }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(Dimens.spacingMd),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingLg)
            ) {
                // Hero Banner
                ProfileSection(visible = visibleSectionCount > 0) {
                    ProfileHeaderSection(
                        nickname = editingNickname,
                        signature = editingSignature,
                        avatarUri = profileData.avatarUri,
                        onAvatarClick = { showSourceDialog = true }
                    )
                }

                // 基本信息卡片
                ProfileSection(visible = visibleSectionCount > 1) {
                    ProfileBasicInfoCard(
                        nickname = editingNickname,
                        onNicknameChange = { viewModel.updateNickname(it) }
                    )
                }

                // 联系方式卡片
                ProfileSection(visible = visibleSectionCount > 2) {
                    ProfileContactCard(
                        email = editingEmail,
                        onEmailChange = { viewModel.updateEmail(it) }
                    )
                }

                // 个性签名卡片
                ProfileSection(visible = visibleSectionCount > 3) {
                    ProfileSignatureCard(
                        signature = editingSignature,
                        onSignatureChange = { viewModel.updateSignature(it) }
                    )
                }

                // 底部间距
                Spacer(modifier = Modifier.height(Dimens.spacingBottomBar))
            }
        }
    }
}

/**
 * 个人信息分区入场动画包装
 */
@Composable
private fun ProfileSection(
    visible: Boolean,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            initialOffsetY = { it / 4 },
            animationSpec = tween(durationMillis = AnimationDurations.slow)
        ) + fadeIn(
            animationSpec = tween(durationMillis = AnimationDurations.slow)
        )
    ) {
        content()
    }
}
