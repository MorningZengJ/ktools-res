package com.morningzeng.ktools.ui.view.profile

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.morningzeng.ktools.R
import com.morningzeng.ktools.ui.compose.CardComponents.AppCard
import com.morningzeng.ktools.ui.compose.InputComponents.AppTextField
import com.morningzeng.ktools.ui.compose.LayoutComponents.InfoRow
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 基本信息卡片（昵称）
 *
 * 只读/编辑双模式。只读时以 InfoRow 展示，编辑时显示 AppTextField。
 *
 * @param nickname 当前昵称
 * @param onNicknameChange 昵称变更回调
 *
 * @author Morning Zeng
 * @since 2026-06-10
 */
@Composable
fun ProfileBasicInfoCard(
    nickname: String,
    onNicknameChange: (String) -> Unit
) {
    var isEditing by remember { mutableStateOf(false) }
    var editingValue by remember(nickname) { mutableStateOf(nickname) }

    AppCard(
        title = stringResource(R.string.profile_basic_info),
        icon = Icons.Outlined.Person
    ) {
        Column(
            modifier = Modifier.padding(Dimens.spacingMd),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
        ) {
            AnimatedContent(
                targetState = isEditing,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "basicInfoMode"
            ) { editing ->
                if (editing) {
                    AppTextField(
                        value = editingValue,
                        onValueChange = { editingValue = it },
                        label = { Text(stringResource(R.string.profile_nickname)) },
                        singleLine = true
                    )
                } else {
                    InfoRow(
                        label = stringResource(R.string.profile_nickname),
                        value = nickname.ifBlank { "—" },
                        icon = Icons.Outlined.Person
                    )
                }
            }

            // 操作按钮行
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                if (isEditing) {
                    TextButton(
                        onClick = {
                            editingValue = nickname
                            isEditing = false
                        }
                    ) {
                        Text(stringResource(R.string.profile_cancel))
                    }
                    Spacer(modifier = Modifier.width(Dimens.spacingSm))
                    FilledTonalButton(
                        onClick = {
                            onNicknameChange(editingValue)
                            isEditing = false
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            modifier = Modifier.size(Dimens.iconXs)
                        )
                        Spacer(modifier = Modifier.width(Dimens.spacingXs))
                        Text(stringResource(R.string.action_save))
                    }
                } else {
                    TextButton(onClick = { isEditing = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(Dimens.iconXs)
                        )
                        Spacer(modifier = Modifier.width(Dimens.spacingXs))
                        Text(stringResource(R.string.profile_edit))
                    }
                }
            }
        }
    }
}
