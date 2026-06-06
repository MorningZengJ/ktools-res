package com.morningzeng.ktools.ui.view.profile

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.morningzeng.ktools.R
import com.morningzeng.ktools.ui.compose.AppTextField
import com.morningzeng.ktools.ui.compose.EditorCard
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 个人信息编辑区域
 *
 * @param nickname 当前昵称
 * @param email 当前邮箱
 * @param signature 当前个性签名
 * @param onNicknameChange 昵称变更回调
 * @param onEmailChange 邮箱变更回调
 * @param onSignatureChange 签名变更回调
 *
 * @author Morning Zeng
 * @since 2026-06-06
 */
@Composable
fun ProfileInfoSection(
    nickname: String,
    email: String,
    signature: String,
    onNicknameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onSignatureChange: (String) -> Unit
) {
    EditorCard(
        title = stringResource(R.string.profile_title),
        icon = Icons.Outlined.Person
    ) {
        AppTextField(
            value = nickname,
            onValueChange = onNicknameChange,
            label = { Text(stringResource(R.string.profile_nickname)) },
            singleLine = true
        )

        Spacer(modifier = Modifier.height(Dimens.spacingMd))

        AppTextField(
            value = email,
            onValueChange = onEmailChange,
            label = { Text(stringResource(R.string.profile_email)) },
            singleLine = true
        )

        Spacer(modifier = Modifier.height(Dimens.spacingMd))

        AppTextField(
            value = signature,
            onValueChange = onSignatureChange,
            label = { Text(stringResource(R.string.profile_signature)) },
            placeholder = { Text(stringResource(R.string.profile_signature_hint)) },
            singleLine = false,
            minLines = 3
        )
    }
}
