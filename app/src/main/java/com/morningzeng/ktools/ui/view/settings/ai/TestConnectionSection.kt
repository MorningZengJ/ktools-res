package com.morningzeng.ktools.ui.view.settings.ai

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.seal.AITestState
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * AI 服务连接测试区域
 *
 * @author Morning Zeng
 * @since 2026-06-08
 */
@Composable
fun TestConnectionSection(
    testState: AITestState,
    onTest: () -> Unit,
    canTest: Boolean,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Dimens.radiusMd),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        border = androidx.compose.foundation.BorderStroke(
            Dimens.spacingHairline,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.spacingMd),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 测试按钮
            TextButton(
                onClick = onTest,
                enabled = canTest && testState !is AITestState.Testing
            ) {
                AnimatedContent(
                    targetState = testState is AITestState.Testing,
                    transitionSpec = {
                        fadeIn(tween(200)) togetherWith fadeOut(tween(200)) using SizeTransform()
                    },
                    label = "test_button"
                ) { isTesting ->
                    if (isTesting) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingXs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(Dimens.iconTiny),
                                strokeWidth = Dimens.progressIndicatorStrokeWidthSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.settings_ai_testing),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingXs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Outlined.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(Dimens.iconXs)
                            )
                            Text(
                                text = stringResource(R.string.settings_ai_test_connection),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            // 测试结果
            AnimatedContent(
                targetState = testState,
                transitionSpec = {
                    fadeIn(tween(200)) togetherWith fadeOut(tween(200)) using SizeTransform()
                },
                label = "test_result"
            ) { state ->
                when (state) {
                    is AITestState.Idle -> {
                        Text(
                            text = stringResource(R.string.settings_ai_not_tested),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }

                    is AITestState.Testing -> {
                        Text(
                            text = stringResource(R.string.settings_ai_testing),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    is AITestState.Success -> {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingXxs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(Dimens.iconTiny),
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = stringResource(
                                    R.string.settings_ai_test_success,
                                    state.latencyMs
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }

                    is AITestState.Error -> {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingXxs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Outlined.Info,
                                contentDescription = null,
                                modifier = Modifier.size(Dimens.iconTiny),
                                tint = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = stringResource(state.messageRes, *state.args.toTypedArray()),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 对话框操作按钮
 *
 * @author Morning Zeng
 * @since 2026-06-08
 */
@Composable
fun DialogActions(
    isNewService: Boolean,
    canSave: Boolean,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = Dimens.spacingLg,
                vertical = Dimens.spacingMd
            ),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(onClick = onDismiss) {
            Text(text = stringResource(R.string.settings_ai_cancel))
        }
        Spacer(modifier = Modifier.width(Dimens.spacingSm))
        TextButton(
            onClick = onSave,
            enabled = canSave
        ) {
            Text(
                text = if (isNewService)
                    stringResource(R.string.settings_ai_add)
                else
                    stringResource(R.string.settings_ai_save)
            )
        }
    }
}
