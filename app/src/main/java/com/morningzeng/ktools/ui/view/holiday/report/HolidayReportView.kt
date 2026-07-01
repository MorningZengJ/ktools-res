package com.morningzeng.ktools.ui.view.holiday.report

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.morningzeng.ktools.R
import com.morningzeng.ktools.ui.theme.AnimationDurations
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.ui.view.holiday.TagFilter
import com.morningzeng.ktools.ui.navigation.LocalNavController
import com.morningzeng.ktools.vm.HolidayReportViewModel

/**
 * 节假日报表主页面
 *
 * 组合所有报表卡片，支持标签筛选。
 *
 * @param viewModel 报表 ViewModel
 *
 * @author Morning Zeng
 * @since 2026-06-10
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HolidayReportView(
    viewModel: HolidayReportViewModel = hiltViewModel()
) {
    val navController = LocalNavController.current
    val reportData by viewModel.reportData.collectAsState()
    val allTags by viewModel.allTags.collectAsState()
    val selectedTagIds by viewModel.selectedTagIds.collectAsState()
    val isFiltering by viewModel.isFiltering.collectAsState()
    val loading by viewModel.loading.collectAsState()

    // 按钮动画入场
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    BackHandler {
        navController.popBackStack()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = Dimens.spacingMd,
                end = Dimens.spacingMd,
                top = Dimens.spacingSm,
                bottom = Dimens.spacingFabBottom
            ),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
        ) {
            // 返回按钮 + 标题
            item {
                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(tween(AnimationDurations.normal)) +
                            slideInHorizontally(tween(AnimationDurations.normal)) { -it / 4 }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.action_back),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = stringResource(R.string.report_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            // 标签筛选
            item {
                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(tween(AnimationDurations.normal, delayMillis = AnimationDurations.fast))
                ) {
                    Column {
                        if (allTags.isNotEmpty()) {
                            TagFilter(
                                tags = allTags,
                                selectedTagIds = selectedTagIds,
                                onTagToggle = viewModel::toggleTag,
                                hasUntaggedHolidays = false,
                            )
                        }
                    }
                }
            }

            // 概览卡片
            item {
                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(tween(AnimationDurations.normal, delayMillis = AnimationDurations.fast * 2)) +
                            slideInVertically(tween(AnimationDurations.normal, delayMillis = AnimationDurations.fast * 2)) { it / 4 }
                ) {
                    ReportOverviewCard(data = reportData)
                }
            }

            // 情绪光谱
            item {
                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(tween(AnimationDurations.normal, delayMillis = AnimationDurations.fast * 3)) +
                            slideInVertically(tween(AnimationDurations.normal, delayMillis = AnimationDurations.fast * 3)) { it / 4 }
                ) {
                    EmotionSpectrumCard(emotionSpectrum = reportData.emotionSpectrum)
                }
            }

            // 月份分布
            item {
                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(tween(AnimationDurations.normal, delayMillis = AnimationDurations.fast * 4)) +
                            slideInVertically(tween(AnimationDurations.normal, delayMillis = AnimationDurations.fast * 4)) { it / 4 }
                ) {
                    MonthlyDistributionCard(monthDistribution = reportData.monthDistribution)
                }
            }

            // 日历类型 + 重复模式（并排）
            item {
                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(tween(AnimationDurations.normal, delayMillis = AnimationDurations.fast * 5)) +
                            slideInVertically(tween(AnimationDurations.normal, delayMillis = AnimationDurations.fast * 5)) { it / 4 }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
                    ) {
                        CalendarTypeCard(
                            calendarTypeDistribution = reportData.calendarTypeDistribution,
                            modifier = Modifier.weight(1f)
                        )
                        RepeatTypeCard(
                            repeatTypeDistribution = reportData.repeatTypeDistribution,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 全年时间线
            item {
                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(tween(AnimationDurations.normal, delayMillis = AnimationDurations.fast * 6)) +
                            slideInVertically(tween(AnimationDurations.normal, delayMillis = AnimationDurations.fast * 6)) { it / 4 }
                ) {
                    YearlyTimelineCard(timeline = reportData.yearlyTimeline)
                }
            }
        }

        // 加载指示器
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(Dimens.iconXl)
            )
        }
    }
}
