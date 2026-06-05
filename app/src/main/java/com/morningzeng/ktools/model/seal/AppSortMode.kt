package com.morningzeng.ktools.model.seal

/**
 * 应用排序模式
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
enum class AppSortMode(val displayName: String) {
    /** 按名称升序 */
    NAME_ASC("名称↑"),

    /** 按名称降序 */
    NAME_DESC("名称↓"),

    /** 按大小降序 */
    SIZE_DESC("大小↓"),

    /** 按安装时间降序 */
    INSTALL_TIME_DESC("安装时间↓");
}
