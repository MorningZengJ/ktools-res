package com.morningzeng.ktools.model.dto

import android.content.Context
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.seal.MergeMode

/**
 * 同步合并结果
 *
 * @author Morning Zeng
 * @since 2026-06-02
 */
data class SyncResult(
    val holidaysAdded: Int = 0,
    val holidaysUpdated: Int = 0,
    val holidaysSkipped: Int = 0,
    val holidaysDeleted: Int = 0,
    val tagsCreated: Int = 0,
    val tagsLinked: Int = 0,
    val configUpdated: Boolean = false,
    val mergeMode: MergeMode = MergeMode.INCREMENTAL
) {
    fun getMessage(context: Context): String {
        val parts = mutableListOf<String>()
        if (holidaysDeleted > 0) {
            parts.add(context.getString(R.string.sync_result_deleted, holidaysDeleted))
        }
        if (holidaysAdded > 0) {
            parts.add(context.getString(R.string.sync_result_added, holidaysAdded))
        }
        if (holidaysUpdated > 0) {
            parts.add(context.getString(R.string.sync_result_updated, holidaysUpdated))
        }
        if (holidaysSkipped > 0) {
            parts.add(context.getString(R.string.sync_result_skipped, holidaysSkipped))
        }
        if (tagsCreated > 0) {
            parts.add(context.getString(R.string.sync_result_tags_created, tagsCreated))
        }
        if (tagsLinked > 0) {
            parts.add(context.getString(R.string.sync_result_tags_linked, tagsLinked))
        }
        if (configUpdated) {
            parts.add(context.getString(R.string.sync_result_config_updated))
        }
        return if (parts.isEmpty()) {
            context.getString(R.string.sync_result_no_changes)
        } else {
            parts.joinToString("，")
        }
    }
}
