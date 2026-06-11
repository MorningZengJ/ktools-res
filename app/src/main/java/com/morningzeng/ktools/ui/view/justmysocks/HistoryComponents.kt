package com.morningzeng.ktools.ui.view.justmysocks

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.entity.JustMySocksHistory
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.utils.sizeHumanReadable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 历史记录标题
 *
 * @author Morning Zeng
 * @since 2025-03-12
 */
@Composable
fun HistoryHeader(count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Dimens.spacingSm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.jms_history_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = stringResource(R.string.jms_history_count, count),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * 历史记录项
 *
 * @author Morning Zeng
 * @since 2025-03-12
 */
@Composable
fun HistoryItem(
    record: JustMySocksHistory,
    modifier: Modifier = Modifier
) {
    val dateFormat = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
    val queryTime = remember(record.queriedAt) { dateFormat.format(Date(record.queriedAt)) }
    val progress = remember(record) {
        if (record.total <= 0L) 0f else record.counter.toFloat() / record.total.toFloat()
    }

    Card(
        modifier = modifier
            .shadow(
                elevation = Dimens.cardElevationLow,
                shape = RoundedCornerShape(Dimens.radiusLg),
                ambientColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.05f),
                spotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.05f)
            ),
        shape = RoundedCornerShape(Dimens.radiusLg),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.spacingMd),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)
            ) {
                Text(
                    text = queryTime,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(
                        R.string.jms_history_detail,
                        record.counter.sizeHumanReadable(),
                        record.total.sizeHumanReadable()
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
