package com.morningzeng.ktools.ui.view.tag

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 底部批量操作栏
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
@Composable
fun BatchActionBar(
    currentTagName: String,
    onAddTag: () -> Unit,
    onRemoveTag: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shadowElevation = Dimens.spacingSm,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = Dimens.spacingMd, vertical = Dimens.spacingSm),
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
        ) {
            // 添加标签按钮
            OutlinedButton(
                onClick = onAddTag,
                modifier = Modifier.weight(1f),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(Dimens.iconSm)
                )
                Spacer(modifier = Modifier.width(Dimens.spacingXs))
                Text(stringResource(R.string.tag_holiday_batch_add_tag))
            }

            // 移除当前标签按钮
            Button(
                onClick = onRemoveTag,
                modifier = Modifier.weight(1f),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                )
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = null,
                    modifier = Modifier.size(Dimens.iconSm)
                )
                Spacer(modifier = Modifier.width(Dimens.spacingXs))
                Text(stringResource(R.string.tag_holiday_batch_remove_tag, currentTagName))
            }
        }
    }
}
