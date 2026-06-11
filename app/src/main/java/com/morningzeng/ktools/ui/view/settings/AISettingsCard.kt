package com.morningzeng.ktools.ui.view.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.AIProvider
import com.morningzeng.ktools.model.dto.AIServiceConfigDTO
import com.morningzeng.ktools.model.seal.AITestState
import com.morningzeng.ktools.ui.compose.AppCard
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.ui.view.settings.ai.AddServiceButton
import com.morningzeng.ktools.ui.view.settings.ai.DraggableServiceList
import com.morningzeng.ktools.ui.view.settings.theme.SettingsSwitchRow

/**
 * AI 服务配置卡片
 *
 * 主组件，组合各个子组件完成 AI 服务配置功能。
 *
 * @author Morning Zeng
 * @since 2026-06-08
 */
@Composable
internal fun AISettingsCard(
    isEnabled: Boolean,
    onEnabledChanged: (Boolean) -> Unit,
    configs: List<AIServiceConfigDTO>,
    testStates: Map<AIProvider, AITestState>,
    onReorder: (List<AIServiceConfigDTO>) -> Unit,
    onAddService: (AIProvider) -> Unit,
    onRemoveService: (AIProvider) -> Unit,
    onEditService: (AIServiceConfigDTO) -> Unit,
    onTestService: (AIProvider) -> Unit,
    onTestAll: () -> Unit,
    autoSelect: Boolean,
    onAutoSelectChanged: (Boolean) -> Unit,
) {
    AppCard(
        title = stringResource(R.string.settings_ai_service),
        icon = Icons.Outlined.Star
    ) {
        Column(
            modifier = Modifier.padding(Dimens.spacingMd),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
        ) {
            // 启用开关
            SettingsSwitchRow(
                label = stringResource(R.string.settings_ai_enabled),
                description = stringResource(R.string.settings_ai_enabled_description),
                checked = isEnabled,
                onCheckedChange = onEnabledChanged
            )

            AnimatedVisibility(
                visible = isEnabled,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)) {
                    // 分隔线
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(Dimens.radiusHairline)
                    ) {
                        Spacer(modifier = Modifier.height(Dimens.dividerHeight))
                    }

                    // 服务列表标题 + 操作按钮
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.settings_ai_configured_services),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingXs)) {
                            TextButton(
                                onClick = onTestAll,
                                contentPadding = PaddingValues(horizontal = Dimens.spacingSm)
                            ) {
                                Icon(
                                    Icons.Outlined.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(Dimens.iconXs)
                                )
                                Spacer(modifier = Modifier.width(Dimens.spacingXxs))
                                Text(
                                    text = stringResource(R.string.settings_ai_test_all),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }

                    // 可拖拽排序的服务列表
                    DraggableServiceList(
                        configs = configs,
                        testStates = testStates,
                        onReorder = onReorder,
                        onEditService = onEditService,
                        onRemoveService = onRemoveService,
                        onTestService = onTestService
                    )

                    // 添加服务按钮
                    AddServiceButton(
                        existingProviders = configs.map { it.provider },
                        onAddService = onAddService
                    )

                    // 分隔线
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(Dimens.radiusHairline)
                    ) {
                        Spacer(modifier = Modifier.height(Dimens.dividerHeight))
                    }

                    // 自动选择开关
                    SettingsSwitchRow(
                        label = stringResource(R.string.settings_ai_auto_select),
                        description = stringResource(R.string.settings_ai_auto_select_description),
                        checked = autoSelect,
                        onCheckedChange = onAutoSelectChanged
                    )
                }
            }
        }
    }
}
