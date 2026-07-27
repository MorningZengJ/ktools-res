package com.morningzeng.ktools.ui.compose

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.dto.ExportOptions
import com.morningzeng.ktools.model.dto.ImportOptions
import com.morningzeng.ktools.model.seal.MergeMode
import com.morningzeng.ktools.ui.compose.sync.GroupHeader
import com.morningzeng.ktools.ui.compose.sync.SheetHeader
import com.morningzeng.ktools.ui.compose.sync.SyncDataItem
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 导出/导入分类选择器
 *
 * 复用 sync 模块的 GroupHeader/SyncDataItem 模式，提供分类级别的导入导出选择。
 * 同时支持导出模式（仅开关）和导入模式（开关 + 合并策略）。
 *
 * @author Morning Zeng
 * @since 2026-07-27
 */

/** 分类条目模型 */
data class CategoryItem(
    val key: String,
    val icon: ImageVector,
    val title: String,
    val count: Int = 0,
    val subtitle: String = "",
)

/** 导出分类条目 */
private val EXPORT_CATEGORIES = listOf(
    CategoryItem("holidays", Icons.Outlined.Celebration, ""),        // title from resources
    CategoryItem("tags", Icons.Outlined.Label, ""),
    CategoryItem("watchlist", Icons.Outlined.Star, ""),
    CategoryItem("socks", Icons.Outlined.Speed, ""),
    CategoryItem("profile", Icons.Outlined.Person, ""),
    CategoryItem("settings", Icons.Outlined.Settings, ""),
    CategoryItem("checkin", Icons.Outlined.HowToReg, ""),
    CategoryItem("ai", Icons.Outlined.Psychology, ""),
)

private fun categoryTitle(key: String): Int = when (key) {
    "holidays" -> R.string.category_holidays
    "tags" -> R.string.category_tags
    "watchlist" -> R.string.category_watchlist
    "socks" -> R.string.category_jms_config
    "profile" -> R.string.category_profile
    "settings" -> R.string.category_settings
    "checkin" -> R.string.category_checkin
    "ai" -> R.string.category_ai_configs
    else -> R.string.category_unknown
}

/** 构建导出选择状态 */
@Composable
fun rememberExportCategoryState(
    holidaysCount: Int = 0,
    tagsCount: Int = 0,
    watchlistCount: Int = 0,
): SnapshotStateMap<String, Boolean> {
    return remember(holidaysCount, tagsCount, watchlistCount) {
        mutableStateMapOf(
            "holidays" to true,
            "tags" to true,
            "watchlist" to true,
            "socks" to true,
            "profile" to true,
            "settings" to true,
            "checkin" to true,
            "ai" to true,
        )
    }
}

fun categoryStateToExportOptions(state: Map<String, Boolean>): ExportOptions = ExportOptions(
    includeHolidays = state["holidays"] ?: true,
    includeTags = state["tags"] ?: true,
    includeWatchlist = state["watchlist"] ?: true,
    includeSocksConfig = state["socks"] ?: true,
    includeProfile = state["profile"] ?: true,
    includeSettings = state["settings"] ?: true,
    includeCheckin = state["checkin"] ?: true,
    includeAIConfigs = state["ai"] ?: true,
)

fun categoryStateToImportOptions(
    state: Map<String, Boolean>,
    mergeMode: MergeMode = MergeMode.INCREMENTAL,
    overwriteConflicts: Boolean = false,
): ImportOptions = ImportOptions(
    includeHolidays = state["holidays"] ?: true,
    includeTags = state["tags"] ?: true,
    includeWatchlist = state["watchlist"] ?: true,
    includeSocksConfig = state["socks"] ?: true,
    includeProfile = state["profile"] ?: true,
    includeSettings = state["settings"] ?: true,
    includeCheckin = state["checkin"] ?: true,
    includeAIConfigs = state["ai"] ?: true,
    holidayMergeMode = mergeMode,
    overwriteConflicts = overwriteConflicts,
)

fun countSelected(state: Map<String, Boolean>): Int = state.values.count { it }
fun totalCategories(): Int = EXPORT_CATEGORIES.size

/**
 * 导出/导入分类选择内容
 *
 * @param mode 导出或导入模式
 * @param categoryCounts 各分类的计数（key → count）
 * @param categorySubtitles 各分类的副标题
 * @param toggleState 分类开关状态
 * @param onToggle 切换分类开关
 * @param onToggleAll 全选/取消全选
 * @param showMergeOptions 是否显示合并策略选项（导入模式）
 * @param mergeMode 当前合并模式
 * @param onMergeModeChange 合并模式变更回调
 */
@Composable
fun CategorySelectorContent(
    mode: CategorySelectorMode,
    categoryCounts: Map<String, Int> = emptyMap(),
    categorySubtitles: Map<String, String> = emptyMap(),
    toggleState: Map<String, Boolean>,
    onToggle: (String) -> Unit,
    onToggleAll: (Boolean) -> Unit,
    showMergeOptions: Boolean = false,
    mergeMode: MergeMode = MergeMode.INCREMENTAL,
    onMergeModeChange: ((MergeMode) -> Unit)? = null,
    overwriteConflicts: Boolean = false,
    onOverwriteConflictsChange: ((Boolean) -> Unit)? = null,
) {
    val titleRes = when (mode) {
        CategorySelectorMode.EXPORT -> R.string.settings_export_category_title
        CategorySelectorMode.IMPORT -> R.string.settings_import_category_title
    }
    val allSelected = countSelected(toggleState) == totalCategories()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.spacingMd)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
    ) {
        SheetHeader(title = stringResource(titleRes))

        // 全选行
        SelectAllRow(
            selectedCount = countSelected(toggleState),
            totalCount = totalCategories(),
            onToggle = { onToggleAll(it) }
        )

        // 合并模式选择器（仅导入模式）
        if (showMergeOptions && mode == CategorySelectorMode.IMPORT) {
            MergeModeSelector(
                mergeMode = mergeMode,
                onMergeModeChange = onMergeModeChange,
                overwriteConflicts = overwriteConflicts,
                onOverwriteConflictsChange = onOverwriteConflictsChange,
            )
        }

        // 分类列表
        for (cat in EXPORT_CATEGORIES) {
            val count = categoryCounts[cat.key] ?: 0
            val subtitle = categorySubtitles[cat.key] ?: if (count > 0) "$count items" else ""
            val title = stringResource(categoryTitle(cat.key))
            val selected = toggleState[cat.key] ?: true

            GroupHeader(
                icon = cat.icon,
                title = if (count > 0) "$title ($count)" else title,
                selected = selected,
                onToggle = { onToggle(cat.key) }
            )
        }

        Spacer(modifier = Modifier.height(Dimens.spacingLg))
    }
}

/**
 * 合并模式选择器
 */
@Composable
fun MergeModeSelector(
    mergeMode: MergeMode,
    onMergeModeChange: ((MergeMode) -> Unit)?,
    overwriteConflicts: Boolean = false,
    onOverwriteConflictsChange: ((Boolean) -> Unit)? = null,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(modifier = Modifier.padding(Dimens.spacingMd)) {
            Text(
                text = stringResource(R.string.settings_merge_mode),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(Dimens.spacingSm))
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm)) {
                FilterChip(
                    selected = mergeMode == MergeMode.INCREMENTAL,
                    onClick = { onMergeModeChange?.invoke(MergeMode.INCREMENTAL) },
                    label = { Text(stringResource(R.string.settings_merge_incremental)) },
                    leadingIcon = {
                        Icon(Icons.Outlined.AddCircleOutline, null, Modifier.size(18.dp))
                    }
                )
                FilterChip(
                    selected = mergeMode == MergeMode.OVERWRITE,
                    onClick = { onMergeModeChange?.invoke(MergeMode.OVERWRITE) },
                    label = { Text(stringResource(R.string.settings_merge_overwrite)) },
                    leadingIcon = {
                        Icon(Icons.Outlined.Refresh, null, Modifier.size(18.dp))
                    }
                )
            }
            if (onOverwriteConflictsChange != null) {
                Spacer(modifier = Modifier.height(Dimens.spacingXs))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = overwriteConflicts,
                        onCheckedChange = { onOverwriteConflictsChange(it) }
                    )
                    Text(
                        text = stringResource(R.string.settings_overwrite_conflicts),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** 选择器模式 */
enum class CategorySelectorMode { EXPORT, IMPORT }

/**
 * 全选行（简化版，匹配 CategorySelector 风格）
 */
@Composable
private fun SelectAllRow(
    selectedCount: Int,
    totalCount: Int,
    onToggle: (Boolean) -> Unit,
) {
    val allSelected = selectedCount == totalCount && totalCount > 0

    SyncDataItem(
        title = stringResource(R.string.sync_select_all, totalCount),
        subtitle = stringResource(R.string.sync_selected_count, selectedCount, totalCount),
        selected = allSelected,
        onToggle = { onToggle(!allSelected) }
    )
}
