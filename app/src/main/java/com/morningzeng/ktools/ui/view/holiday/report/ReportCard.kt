package com.morningzeng.ktools.ui.view.holiday.report

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 报表卡片通用容器
 *
 * 统一的卡片样式：emoji 标题 + 内容区域。
 *
 * @param title 卡片标题
 * @param emoji 标题前的 emoji
 * @param modifier Modifier
 * @param content 卡片内容
 *
 * @author Morning Zeng
 * @since 2026-06-10
 */
@Composable
fun ReportCard(
    title: String,
    emoji: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Dimens.radiusLg),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = Dimens.cardElevationLow
        )
    ) {
        Column(
            modifier = Modifier.padding(Dimens.spacingMd)
        ) {
            // 标题行
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = emoji,
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.width(Dimens.spacingSm))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(Dimens.spacingMd))

            // 内容区域
            content()
        }
    }
}

/**
 * 图例项（色点 + 文字）
 *
 * @param color 色点颜色
 * @param label 图例文字
 * @param modifier Modifier
 *
 * @author Morning Zeng
 * @since 2026-06-10
 */
@Composable
fun LegendItem(
    color: Color,
    label: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(Dimens.spacingSm)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(Dimens.spacingXs))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
