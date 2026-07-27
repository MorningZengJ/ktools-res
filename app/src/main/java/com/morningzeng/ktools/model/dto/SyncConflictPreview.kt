package com.morningzeng.ktools.model.dto

import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.model.entity.WatchlistItem

/**
 * 同步合并冲突预览
 *
 * 接收方在确认合并前可以看到即将发生的变更。
 *
 * @author Morning Zeng
 * @since 2026-07-14
 */
data class SyncConflictPreview(
    val holidaysToAdd: List<Holiday> = emptyList(),
    val holidaysToUpdate: List<Holiday> = emptyList(),
    val holidaysToSkip: List<Holiday> = emptyList(),
    /** 仅覆盖模式：将被删除的本地节假日 */
    val holidaysToDelete: List<Holiday> = emptyList(),
    /** 将要创建的新标签 */
    val tagsToCreate: List<HolidayTag> = emptyList(),
    /** 将要更新的配置项描述 */
    val configChanges: List<String> = emptyList(),
    /** 将要更新的设置项描述 */
    val settingsChanges: List<String> = emptyList(),
    /** 将要更新的个人信息描述 */
    val profileChanges: List<String> = emptyList(),
    /** 将要新增的影视清单 */
    val watchlistToAdd: List<WatchlistItem> = emptyList(),
    /** 将要更新的影视清单 */
    val watchlistToUpdate: List<WatchlistItem> = emptyList(),
    /** 影视清单中跳过（已是最新）的项 */
    val watchlistToSkip: List<WatchlistItem> = emptyList(),
) {
    /** 是否有任何变更 */
    val hasChanges: Boolean
        get() = holidaysToAdd.isNotEmpty()
                || holidaysToUpdate.isNotEmpty()
                || holidaysToDelete.isNotEmpty()
                || tagsToCreate.isNotEmpty()
                || configChanges.isNotEmpty()
                || settingsChanges.isNotEmpty()
                || profileChanges.isNotEmpty()
                || watchlistToAdd.isNotEmpty()
                || watchlistToUpdate.isNotEmpty()

    /** 变更总数（用于摘要显示） */
    val totalChanges: Int
        get() = holidaysToAdd.size + holidaysToUpdate.size + holidaysToDelete.size + tagsToCreate.size +
                watchlistToAdd.size + watchlistToUpdate.size
}
