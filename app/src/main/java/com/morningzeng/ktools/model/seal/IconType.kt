package com.morningzeng.ktools.model.seal

import androidx.compose.ui.graphics.vector.ImageVector

/**
 * @author Morning Zeng
 * @since 2025-03-12
 */
sealed class IconType {
    data class VI(val iv: ImageVector) : IconType()
    data class PI(val id: Int) : IconType()
}