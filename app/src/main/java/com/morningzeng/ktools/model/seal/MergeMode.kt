package com.morningzeng.ktools.model.seal

/**
 * 同步合并模式
 *
 * @author Morning Zeng
 * @since 2026-06-04
 */
enum class MergeMode {
    /** 增量合并：新增不存在的，更新更旧的（last-write-wins） */
    INCREMENTAL,

    /** 覆盖替换：删除本地所有数据，导入远端数据 */
    OVERWRITE
}
