package com.morningzeng.ktools.ui.view.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.ui.compose.CardComponents.AppCard
import com.morningzeng.ktools.ui.compose.LayoutComponents.InfoRow
import com.morningzeng.ktools.ui.theme.Dimens

/**
 * 关于卡片
 *
 * 居中展示 App Logo + 版本号，下方 InfoRow 列表。
 *
 * @author Morning Zeng
 * @since 2026-06-07
 */
@Composable
fun AboutCard() {
    AppCard(
        title = stringResource(R.string.settings_about),
        icon = Icons.Outlined.Info,
        showDivider = false
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.spacingLg),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(Dimens.iconXxxl)
                    .shadow(
                        elevation = Dimens.cardElevationLow,
                        shape = RoundedCornerShape(Dimens.radiusLg),
                        ambientColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                        spotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
                    )
                    .clip(RoundedCornerShape(Dimens.radiusLg))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.mipmap.ic_launcher_foreground),
                    contentDescription = null,
                    modifier = Modifier.size(Dimens.iconXxl)
                )
            }

            Spacer(modifier = Modifier.height(Dimens.spacingMd))

            Text(
                text = stringResource(R.string.settings_version) + " " +
                        stringResource(R.string.settings_version_value),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(Dimens.spacingLg))

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Spacer(modifier = Modifier.height(Dimens.spacingMd))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
            ) {
                InfoRow(
                    label = stringResource(R.string.settings_developer),
                    value = stringResource(R.string.settings_developer_name),
                    icon = Icons.Outlined.Person
                )
                InfoRow(
                    label = stringResource(R.string.settings_tech_stack),
                    value = stringResource(R.string.settings_tech_stack_value),
                    icon = Icons.Outlined.Star
                )
            }

            Spacer(modifier = Modifier.height(Dimens.spacingLg))

            Text(
                text = stringResource(R.string.settings_about_made_with),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
        }
    }
}
