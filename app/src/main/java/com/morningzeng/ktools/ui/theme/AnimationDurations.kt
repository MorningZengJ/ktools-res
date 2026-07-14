package com.morningzeng.ktools.ui.theme

/**
 * 统一的动画时长常量定义
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
object AnimationDurations {
    /** 极快动画 - 100ms */
    const val instant = 100

    /** 快速动画 - 200ms */
    const val fast = 200

    /** 普通动画 - 300ms */
    const val normal = 300

    /** 慢速动画 - 500ms */
    const val slow = 500

    /** 列表项入场延迟 - 0ms（移除错峰延迟以避免导航卡顿） */
    const val listItemDelay = 0

    /** 列表项动画时长 - 300ms */
    const val listItemDuration = 300

    /** 瀑布入场动画延迟 - 60ms */
    const val waterfallDelay = 60

    /** 倒计时间隔 - 1000ms */
    const val countdownInterval = 1000

    /** 列表项入场动画最大条目数（超出此数量的条目不做动画，减少组合开销） */
    const val maxListAnimationItems = 20
}

/**
 * 统一的透明度常量定义
 *
 * @author Morning Zeng
 * @since 2025-07-21
 */
object AlphaValues {
    /** 极低透明度 - 0.1f */
    const val veryLow = 0.1f

    /** 低透明度 - 0.2f */
    const val low = 0.2f

    /** 中低透明度 - 0.3f */
    const val mediumLow = 0.3f

    /** 中等透明度 - 0.5f */
    const val medium = 0.5f

    /** 中高透明度 - 0.7f */
    const val mediumHigh = 0.7f
}
