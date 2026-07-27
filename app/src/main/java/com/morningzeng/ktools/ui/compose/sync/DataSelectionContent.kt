package com.morningzeng.ktools.ui.compose.sync

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.dto.SyncData
import com.morningzeng.ktools.model.dto.SyncSelectionConfig
import com.morningzeng.ktools.model.dto.SyncSelectionResult
import com.morningzeng.ktools.model.seal.MergeMode
import com.morningzeng.ktools.ui.compose.MergeModeSelector
import com.morningzeng.ktools.ui.compose.OverwriteConfirmDialog
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 数据选择内容
 *
 * 主组件，组合各个子组件完成数据选择功能。
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
@Composable
fun DataSelectionContent(
    title: String,
    isReceiver: Boolean,
    data: SyncData,
    confirmLabel: String,
    onConfirm: (SyncSelectionResult) -> Unit
) {
    val holidays = data.holidays
    val holidayTags = data.holidayTags
    val hasConfig = data.justMySocksConfig != null
    val hasWatchlist = data.watchlistItems.isNotEmpty()
    val hasProfile = data.profile != null
    val hasSettings = data.settings != null
    val hasCheckin = !data.checkinSites.isNullOrEmpty()
    val hasAIConfigs = !data.aiConfigs.isNullOrEmpty()

    // 各项选中状态
    val selectedHolidays = remember(holidays) {
        mutableStateMapOf<String, Boolean>().apply {
            holidays.forEach { put(it.syncId, true) }
        }
    }
    val configSelected = remember { mutableStateOf(true) }
    val watchlistSelected = remember { mutableStateOf(true) }
    val profileSelected = remember { mutableStateOf(true) }
    val settingsSelected = remember { mutableStateOf(true) }
    val checkinSelected = remember { mutableStateOf(true) }
    val aiConfigsSelected = remember { mutableStateOf(true) }

    // 合并模式（仅接收方）
    val mergeMode = remember { mutableStateOf(MergeMode.INCREMENTAL) }
    var showOverwriteConfirm by remember { mutableStateOf(false) }

    // 计数
    val selectedCount = selectedHolidays.values.count { it } +
            (if (hasConfig && configSelected.value) 1 else 0) +
            (if (hasWatchlist && watchlistSelected.value) 1 else 0) +
            (if (hasProfile && profileSelected.value) 1 else 0) +
            (if (hasSettings && settingsSelected.value) 1 else 0) +
            (if (hasCheckin && checkinSelected.value) 1 else 0) +
            (if (hasAIConfigs && aiConfigsSelected.value) 1 else 0)
    val totalCount = holidays.size +
            (if (hasConfig) 1 else 0) +
            (if (hasWatchlist) 1 else 0) +
            (if (hasProfile) 1 else 0) +
            (if (hasSettings) 1 else 0) +
            (if (hasCheckin) 1 else 0) +
            (if (hasAIConfigs) 1 else 0)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.spacingMd)
            .padding(bottom = Dimens.spacingXl)
    ) {
        // 标题
        SheetHeader(title = title)

        Spacer(modifier = Modifier.height(Dimens.spacingMd))

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .animateContentSize()
        ) {
            // 合并模式选择（仅接收方）
            if (isReceiver) {
                MergeModeSelector(
                    selectedMode = mergeMode.value,
                    onModeChange = { newMode ->
                        if (newMode == MergeMode.OVERWRITE) {
                            showOverwriteConfirm = true
                        } else {
                            mergeMode.value = newMode
                        }
                    }
                )
                Spacer(modifier = Modifier.height(Dimens.spacingMd))
            }

            // 全选行
            SelectAllRow(
                selectedCount = selectedCount,
                totalCount = totalCount,
                onToggle = { selectAll ->
                    selectedHolidays.keys.forEach { selectedHolidays[it] = selectAll }
                    configSelected.value = selectAll
                    watchlistSelected.value = selectAll
                    profileSelected.value = selectAll
                    settingsSelected.value = selectAll
                    checkinSelected.value = selectAll
                    aiConfigsSelected.value = selectAll
                }
            )

            Spacer(modifier = Modifier.height(Dimens.spacingSm))

            // 节假日分组
            if (holidays.isNotEmpty()) {
                HolidayGroupSection(
                    holidays = holidays,
                    holidayTags = holidayTags,
                    selectedMap = selectedHolidays,
                    onToggleGroup = { selectAll ->
                        holidays.forEach { selectedHolidays[it.syncId] = selectAll }
                    },
                    onToggleItem = { syncId, selected ->
                        selectedHolidays[syncId] = selected
                    }
                )
                Spacer(modifier = Modifier.height(Dimens.spacingSm))
            }

            // JustMySocks 配置
            if (hasConfig) {
                ConfigSection(
                    config = data.justMySocksConfig,
                    selected = configSelected.value,
                    onToggle = { configSelected.value = it }
                )
                Spacer(modifier = Modifier.height(Dimens.spacingSm))
            }

            // 影视清单
            if (hasWatchlist) {
                SyncCategorySection(
                    icon = Icons.Outlined.Star,
                    title = stringResource(R.string.category_watchlist),
                    subtitle = "${data.watchlistItems.size}",
                    selected = watchlistSelected.value,
                    onToggle = { watchlistSelected.value = it }
                )
                Spacer(modifier = Modifier.height(Dimens.spacingSm))
            }

            // 个人信息
            if (hasProfile) {
                SyncCategorySection(
                    icon = Icons.Outlined.Person,
                    title = stringResource(R.string.category_profile),
                    selected = profileSelected.value,
                    onToggle = { profileSelected.value = it }
                )
                Spacer(modifier = Modifier.height(Dimens.spacingSm))
            }

            // 应用设置
            if (hasSettings) {
                SyncCategorySection(
                    icon = Icons.Outlined.Settings,
                    title = stringResource(R.string.category_settings),
                    selected = settingsSelected.value,
                    onToggle = { settingsSelected.value = it }
                )
                Spacer(modifier = Modifier.height(Dimens.spacingSm))
            }

            // 签到数据
            if (hasCheckin) {
                SyncCategorySection(
                    icon = Icons.Outlined.HowToReg,
                    title = stringResource(R.string.category_checkin),
                    subtitle = "${data.checkinSites.size}",
                    selected = checkinSelected.value,
                    onToggle = { checkinSelected.value = it }
                )
                Spacer(modifier = Modifier.height(Dimens.spacingSm))
            }

            // AI 配置
            if (hasAIConfigs) {
                SyncCategorySection(
                    icon = Icons.Outlined.Psychology,
                    title = stringResource(R.string.category_ai_configs),
                    subtitle = "${data.aiConfigs.size}",
                    selected = aiConfigsSelected.value,
                    onToggle = { aiConfigsSelected.value = it }
                )
            }
        }

        Spacer(modifier = Modifier.height(Dimens.spacingMd))

        // 确认按钮
        SyncConfirmButton(
            label = confirmLabel,
            selectedCount = selectedCount,
            totalCount = totalCount,
            enabled = selectedCount > 0,
            onClick = {
                onConfirm(
                    SyncSelectionResult(
                        selectedHolidayIds = selectedHolidays.filter { it.value }.keys.toSet(),
                        config = SyncSelectionConfig(
                            includeSocksConfig = hasConfig && configSelected.value,
                            includeProfile = hasProfile && profileSelected.value,
                            includeSettings = hasSettings && settingsSelected.value,
                            includeCheckin = hasCheckin && checkinSelected.value,
                            includeAIConfigs = hasAIConfigs && aiConfigsSelected.value,
                            includeWatchlist = hasWatchlist && watchlistSelected.value
                        ),
                        mergeMode = mergeMode.value
                    )
                )
            }
        )
    }

    // 覆盖确认弹窗
    if (showOverwriteConfirm) {
        OverwriteConfirmDialog(
            localHolidayCount = holidays.size,
            onConfirm = {
                mergeMode.value = MergeMode.OVERWRITE
                showOverwriteConfirm = false
            },
            onDismiss = { showOverwriteConfirm = false }
        )
    }
}
