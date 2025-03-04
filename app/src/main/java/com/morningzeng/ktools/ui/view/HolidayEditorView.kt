package com.morningzeng.ktools.ui.view

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

/**
 * @author Morning Zeng
 * @since 2025-03-03
 */
@Composable
fun HolidayEditorView(holidayId: Long?) {
    Row {
        Text("$holidayId")
    }
}