package com.morningzeng.ktools.ui.view.settings.ai

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.seal.AITestState
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 测试状态指示器
 *
 * @author Morning Zeng
 * @since 2026-06-08
 */
@Composable
fun TestStatusIndicator(
    testState: AITestState,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(Dimens.cardIconContainerSize),
        enabled = testState !is AITestState.Testing
    ) {
        when (testState) {
            is AITestState.Idle -> {
                Icon(
                    Icons.Outlined.PlayArrow,
                    contentDescription = stringResource(R.string.settings_ai_test_connection),
                    modifier = Modifier.size(Dimens.iconSm),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            }

            is AITestState.Testing -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(Dimens.iconSm),
                    strokeWidth = Dimens.spacingXxs,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            is AITestState.Success -> {
                Icon(
                    Icons.Default.Check,
                    contentDescription = stringResource(
                        R.string.settings_ai_test_success, testState.latencyMs
                    ),
                    modifier = Modifier.size(Dimens.iconSm),
                    tint = MaterialTheme.colorScheme.tertiary
                )
            }

            is AITestState.Error -> {
                Icon(
                    Icons.Default.Close,
                    contentDescription = stringResource(testState.messageRes, *testState.args.toTypedArray()),
                    modifier = Modifier.size(Dimens.iconSm),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
