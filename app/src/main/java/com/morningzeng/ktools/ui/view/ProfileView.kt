package com.morningzeng.ktools.ui.view

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import com.canhub.cropper.CropImageContract
import com.canhub.cropper.CropImageContractOptions
import com.canhub.cropper.CropImageOptions
import com.canhub.cropper.CropImageView
import com.morningzeng.ktools.R
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.ui.view.profile.ProfileHeaderSection
import com.morningzeng.ktools.ui.view.profile.ProfileInfoSection
import com.morningzeng.ktools.vm.MainViewModel
import com.morningzeng.ktools.vm.ProfileViewModel
import java.io.File

/**
 * 个人信息页面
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

    // 头像 Bitmap（响应式加载）
    var avatarBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(profileData.avatarUri) {
        avatarBitmap = profileData.avatarUri?.let { viewModel.loadAvatarBitmap(it) }
    }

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

    // 保存结果监听
    val saveSuccessMsg = stringResource(R.string.profile_save_success)
    val nicknameEmptyMsg = stringResource(R.string.profile_nickname_empty)
    LaunchedEffect(Unit) {
        viewModel.saveResult.collect { result ->
            val message = when (result) {
                is ProfileViewModel.SaveResult.Success -> saveSuccessMsg
                is ProfileViewModel.SaveResult.NicknameEmpty -> nicknameEmptyMsg
                is ProfileViewModel.SaveResult.Error -> result.message
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    // ==================== 头像选择与裁切 ====================

    var showAvatarDialog by remember { mutableStateOf(false) }

    // 拍照临时文件
    val tempPhotoFile = remember {
        File(context.cacheDir, "temp_avatar.jpg")
    }
    val tempPhotoUri = remember {
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempPhotoFile
        )
    }

    // 裁切启动器
    val cropLauncher = rememberLauncherForActivityResult(
        contract = CropImageContract()
    ) { result ->
        if (result.isSuccessful) {
            val bitmap = result.bitmap
            if (bitmap != null) {
                viewModel.saveAvatarBitmap(bitmap, context)
            } else {
                result.uriContent?.let { croppedUri ->
                    viewModel.saveAvatar(croppedUri, context)
                }
            }
        }
    }

    /**
     * 启动裁切流程
     */
    fun launchCrop(sourceUri: Uri) {
        cropLauncher.launch(
            CropImageContractOptions(
                uri = sourceUri,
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
                    guidelines = CropImageView.Guidelines.ON,
                    activityTitle = context.getString(R.string.profile_change_avatar),
                    activityMenuIconColor = android.graphics.Color.WHITE
                )
            )
        )
    }

    // 相册选择器（选中后进入裁切）
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let { launchCrop(it) }
    }

    // 拍照（完成后进入裁切）
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        if (success) {
            launchCrop(tempPhotoUri)
        }
    }

    // 头像来源对话框
    if (showAvatarDialog) {
        AlertDialog(
            onDismissRequest = { showAvatarDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Person,
                    contentDescription = null
                )
            },
            title = { Text(stringResource(R.string.profile_change_avatar)) },
            confirmButton = {
                TextButton(onClick = {
                    showAvatarDialog = false
                    galleryLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }) {
                    Text(stringResource(R.string.profile_avatar_from_gallery))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAvatarDialog = false
                    cameraLauncher.launch(tempPhotoUri)
                }) {
                    Text(stringResource(R.string.profile_avatar_take_photo))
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
                // 头像区域
                ProfileHeaderSection(
                    avatarBitmap = avatarBitmap,
                    onAvatarClick = { showAvatarDialog = true }
                )

                // 信息编辑区域
                ProfileInfoSection(
                    nickname = editingNickname,
                    email = editingEmail,
                    signature = editingSignature,
                    onNicknameChange = { viewModel.updateNickname(it) },
                    onEmailChange = { viewModel.updateEmail(it) },
                    onSignatureChange = { viewModel.updateSignature(it) }
                )
            }
        }
    }
}
