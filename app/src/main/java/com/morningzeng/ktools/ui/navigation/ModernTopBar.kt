package com.morningzeng.ktools.ui.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.R
import com.morningzeng.ktools.service.TopBarTitleData
import com.morningzeng.ktools.ui.theme.AnimationDurations

/**
 * 顶部应用栏组件
 *
 * @author Morning Zeng
 * @since 2025-07-22
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModernTopBar(
    title: String,
    titleData: TopBarTitleData,
    currentRoute: String?,
    onMenuClick: () -> Unit
) {
    TopAppBar(
        title = {
            // 优先使用双行标题数据
            if (titleData.primaryLine.isNotBlank()) {
                AnimatedContent(
                    targetState = titleData,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(AnimationDurations.normal)) togetherWith
                        fadeOut(animationSpec = tween(AnimationDurations.normal))
                    },
                    label = "title_animation"
                ) { data ->
                    Column {
                        // 主日期行
                        Text(
                            text = data.primaryLine,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Medium
                        )

                        // 节日提示行（可选）
                        data.secondaryLine?.let { line ->
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                }
            } else {
                // 降级：使用传统单行标题
                AnimatedContent(
                    targetState = title,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(AnimationDurations.normal)) togetherWith
                        fadeOut(animationSpec = tween(AnimationDurations.normal))
                    },
                    label = "title_animation"
                ) { targetTitle ->
                    Text(
                        text = targetTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Light
                    )
                }
            }
        },
        navigationIcon = {
            IconButton(
                onClick = onMenuClick,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                Icon(
                    Icons.Filled.Menu,
                    contentDescription = stringResource(R.string.cd_menu),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            titleContentColor = MaterialTheme.colorScheme.onBackground
        ),
        modifier = Modifier.padding(horizontal = 8.dp)
    )
}
