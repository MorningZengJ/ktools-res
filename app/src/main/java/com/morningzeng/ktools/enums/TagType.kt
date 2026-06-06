package com.morningzeng.ktools.enums

import androidx.annotation.StringRes
import com.morningzeng.ktools.R

/**
 * 标签情绪类型
 *
 * 纯情绪维度，驱动视觉表现（颜色、背景色、氛围）。
 * 与 [TagCategory]（语义维度）正交组合使用。
 *
 * @author Morning Zeng
 * @since 2026-06-06
 */
enum class TagType(
    @StringRes val labelRes: Int,
    val colorSeed: Long
) {
    JOYFUL(R.string.tag_type_joyful, 0xFFFF9800),       // 喜庆
    SOLEMN(R.string.tag_type_solemn, 0xFF546E7A),       // 肃穆
    SORROWFUL(R.string.tag_type_sorrowful, 0xFF78909C), // 悲伤
    WARM(R.string.tag_type_warm, 0xFFE57373),           // 温馨
    GRATEFUL(R.string.tag_type_grateful, 0xFFFFB74D),   // 感恩
    ROMANTIC(R.string.tag_type_romantic, 0xFFEC407A),   // 浪漫
    DIGNIFIED(R.string.tag_type_dignified, 0xFF5C6BC0), // 庄重
    RELAXED(R.string.tag_type_relaxed, 0xFF81C784),     // 轻松
    NOSTALGIC(R.string.tag_type_nostalgic, 0xFFA1887F), // 怀旧
    ANTICIPATING(R.string.tag_type_anticipating, 0xFFFFD54F); // 期待

    companion object {
        val DISPLAY_ORDER: List<TagType> = entries.toList()
    }
}
