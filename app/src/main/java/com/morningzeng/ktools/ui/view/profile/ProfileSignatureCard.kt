package com.morningzeng.ktools.ui.view.profile

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.morningzeng.ktools.R
import com.morningzeng.ktools.ui.compose.CardComponents.AppCard
import com.morningzeng.ktools.ui.compose.InputComponents.AppTextField
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 个性签名卡片
 *
 * 只读/编辑双模式。只读时以 Text 多行展示，编辑时显示 AppTextField。
 *
 * @param signature 当前个性签名
 * @param onSignatureChange 签名变更回调
 *
 * @author Morning Zeng
 * @since 2026-06-10
 */
@Composable
fun ProfileSignatureCard(
    signature: String,
    onSignatureChange: (String) -> Unit
) {
    var isEditing by remember { mutableStateOf(false) }
    var editingValue by remember(signature) { mutableStateOf(signature) }

    AppCard(
        title = stringResource(R.string.profile_my_signature),
        icon = Icons.Outlined.Star
    ) {
        Column(
            modifier = Modifier.padding(Dimens.spacingMd),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
        ) {
            AnimatedContent(
                targetState = isEditing,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "signatureMode"
            ) { editing ->
                if (editing) {
                    AppTextField(
                        value = editingValue,
                        onValueChange = { editingValue = it },
                        label = { Text(stringResource(R.string.profile_signature)) },
                        placeholder = { Text(stringResource(R.string.profile_signature_hint)) },
                        singleLine = false,
                        minLines = 3
                    )
                } else {
                    if (signature.isNotBlank()) {
                        Text(
                            text = signature,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.profile_signature_hint),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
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
                            editingValue = signature
                            isEditing = false
                        }
                    ) {
                        Text(stringResource(R.string.profile_cancel))
                    }
                    Spacer(modifier = Modifier.width(Dimens.spacingSm))
                    FilledTonalButton(
                        onClick = {
                            onSignatureChange(editingValue)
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
