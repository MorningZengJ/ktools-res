package com.morningzeng.ktools.enums

import androidx.annotation.StringRes
import com.morningzeng.ktools.R

/**
 * 标签语义分类
 *
 * 纯语义维度，驱动业务逻辑（emoji、文案分支、日期格式、通知类型）。
 * 与 [TagType]（情绪维度）正交组合使用。
 *
 * @author Morning Zeng
 * @since 2026-06-06
 */
enum class TagCategory(
    val emoji: String,
    @StringRes val labelRes: Int
) {
    BIRTHDAY("🎂", R.string.tag_category_birthday),              // 生日
    FESTIVAL("🎉", R.string.tag_category_festival),              // 节日
    MEMORIAL("🕯️", R.string.tag_category_memorial),             // 祭祀/缅怀
    DEATH_ANNIVERSARY("🪦", R.string.tag_category_death_anniversary), // 逝世纪念
    SOLAR_TERM("🌿", R.string.tag_category_solar_term),          // 节气
    SUBSCRIPTION("💳", R.string.tag_category_subscription),      // 订阅/续费
    MARKETING("🛍️", R.string.tag_category_marketing);            // 营销/购物

    companion object {
        val DISPLAY_ORDER: List<TagCategory> = entries.toList()
    }
}
