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
    val watchlistAdded: Int = 0,
    val watchlistUpdated: Int = 0,
    val watchlistSkipped: Int = 0,
    val watchlistDeleted: Int = 0,
    val profileUpdated: Boolean = false,
    val settingsUpdated: Boolean = false,
    val checkinSitesImported: Int = 0,
    val checkinAuthsImported: Int = 0,
    val aiConfigsImported: Int = 0,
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
        if (watchlistAdded > 0) {
            parts.add(context.getString(R.string.sync_result_watchlist_added, watchlistAdded))
        }
        if (watchlistUpdated > 0) {
            parts.add(context.getString(R.string.sync_result_watchlist_updated, watchlistUpdated))
        }
        if (profileUpdated) {
            parts.add(context.getString(R.string.sync_result_profile_updated))
        }
        if (settingsUpdated) {
            parts.add(context.getString(R.string.sync_result_settings_updated))
        }
        if (checkinSitesImported > 0) {
            parts.add(context.getString(R.string.sync_result_checkin_imported, checkinSitesImported))
        }
        if (aiConfigsImported > 0) {
            parts.add(context.getString(R.string.sync_result_ai_imported, aiConfigsImported))
        }
        return if (parts.isEmpty()) {
            context.getString(R.string.sync_result_no_changes)
        } else {
            parts.joinToString("，")
        }
    }
}
