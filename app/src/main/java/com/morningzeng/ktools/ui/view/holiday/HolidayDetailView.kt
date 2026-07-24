package com.morningzeng.ktools.ui.view.holiday

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.morningzeng.ktools.R
import com.morningzeng.ktools.enums.CalendarType
import com.morningzeng.ktools.model.TopBarTitleData
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.utils.Logger
import com.morningzeng.ktools.ui.compose.calendar.CalendarGrid
import com.morningzeng.ktools.ui.compose.calendar.YearPickerPopup
import com.morningzeng.ktools.ui.navigation.LocalNavController
import com.morningzeng.ktools.ui.theme.AnimationDurations
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.ui.view.holiday.TagDisplayChip
import com.morningzeng.ktools.vm.HolidayDetailViewModel
import com.morningzeng.ktools.vm.MainViewModel
import com.morningzeng.ktools.utils.calendar.ChineseCalendar
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

private const val TAG = "HolidayDetailView"

/**
 * 节假日详情页面
 *
 * 全屏展示节假日的完整信息，包含标题、标签、日期详情和日历网格。
 * 日历网格中高亮显示节假日日期，当月时标记今日。
 *
 * @author Morning Zeng
 * @since 2026-07-14
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
fun HolidayDetailView(
    holidayId: Long? = null,
    virtualParams: Map<String, String> = emptyMap(),
    viewModel: HolidayDetailViewModel = hiltViewModel()
) {
    val mainViewModel: MainViewModel = hiltViewModel()
    val navController = LocalNavController.current
    val holiday by viewModel.holiday.collectAsState()
    val tags by viewModel.holidayTags.collectAsState()
    val distance by viewModel.distance.collectAsState()
    val contextLine by viewModel.contextLine.collectAsState()

    // 加载状态
    var isLoading by remember { mutableStateOf(true) }

    // 虚拟节假日：从路由参数加载
    LaunchedEffect(holidayId, virtualParams) {
        if (holidayId != null && holidayId < 0 && virtualParams.isNotEmpty()) {
            isLoading = true
            viewModel.loadVirtualHoliday(virtualParams)
        }
    }

    // 监听 holiday 变化
    val currentHoliday = holiday
    LaunchedEffect(currentHoliday) {
        if (currentHoliday != null) {
            isLoading = false
            // 设置页面标题
            mainViewModel.modifyTopBarTitleData(
                TopBarTitleData(
                    primaryLine = currentHoliday.title,
                    secondaryLine = if (distance == 0) "今天" else "还有 ${distance} 天"
                )
            )
        }
    }

    // 加载指定 holidayId
    LaunchedEffect(holidayId) {
        if (holidayId != null && holidayId > 0) {
            isLoading = true
            viewModel.refresh()
        }
    }

    // 返回按钮处理
    androidx.activity.compose.BackHandler { navController.popBackStack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        val currentHoliday = holiday
        if (isLoading || currentHoliday == null) {
            // 加载中
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LinearProgressIndicator(
                    modifier = Modifier.padding(Dimens.spacingMd),
                    color = MaterialTheme.colorScheme.primary
                )
                if (currentHoliday == null) {
                    Spacer(modifier = Modifier.height(Dimens.spacingMd))
                    Text(
                        text = stringResource(R.string.holiday_not_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = Dimens.spacingMd,
                    end = Dimens.spacingMd,
                    top = Dimens.spacingMd,
                    bottom = Dimens.spacingFabBottom
                ),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
            ) {
                // 标题 + 标签区
                item {
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn(animationSpec = tween(AnimationDurations.normal)) +
                                slideInVertically(
                                    animationSpec = tween(AnimationDurations.normal),
                                    initialOffsetY = { -it / 3 }
                        ),
                        label = "title_section"
                    ) {
                        Column {
                            // 节日标题
                            Text(
                                text = currentHoliday!!.title,
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Light,
                                color = MaterialTheme.colorScheme.onSurface,
                                letterSpacing = (-0.5).sp,
                                modifier = Modifier.padding(bottom = Dimens.spacingSm)
                            )

                            // 标签行
                            if (tags.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingXs),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    tags.forEach { tag: HolidayTag ->
                                        TagDisplayChip(tag = tag)
                                    }
                                }
                                Spacer(modifier = Modifier.height(Dimens.spacingXs))
                            }
                        }
                    }
                }

                // 日期信息卡片
                item {
                    val h = currentHoliday!!
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn(
                            animationSpec = tween(
                                durationMillis = AnimationDurations.normal,
                                delayMillis = 80
                            )
                        ) + slideInVertically(
                            animationSpec = tween(AnimationDurations.normal),
                            initialOffsetY = { it / 4 }
                        ),
                        label = "date_info_card"
                    ) {
                        DateInfoCard(
                            holiday = h,
                            distance = distance,
                            contextLine = contextLine
                        )
                    }
                }

                // 日历区域
                item {
                    val h = currentHoliday!!
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn(
                            animationSpec = tween(
                                durationMillis = AnimationDurations.normal,
                                delayMillis = 160
                            )
                        ) + slideInVertically(
                            animationSpec = tween(AnimationDurations.normal),
                            initialOffsetY = { it / 4 }
                        ),
                        label = "calendar_section"
                    ) {
                        CalendarSection(holiday = h)
                    }
                }
            }
        }
    }
}

/**
 * 日期信息卡片
 *
 * 展示节假日的完整日期信息，包括主日期、对侧日期、日历类型、重复类型、距离和情境文案。
 */
@Composable
private fun DateInfoCard(
    holiday: Holiday,
    distance: Int,
    contextLine: String,
    modifier: Modifier = Modifier
) {
    val (primaryDate, wasClamped, originalDay) = remember(holiday) {
        val currentYear = LocalDate.now().year
        if (holiday.calendarType == CalendarType.SOLAR) {
            val dateStr = if (holiday.year != null) {
                "${currentYear}年${holiday.month}月${holiday.day}日"
            } else {
                "${holiday.month}月${holiday.day}日"
            }
            Triple(dateStr, false, 0)
        } else {
            val cal = try {
                ChineseCalendar(currentYear, holiday.month ?: 1, holiday.day ?: 1, CalendarType.LUNAR)
            } catch (e: Exception) {
                Logger.w(TAG, "农历日期构造失败: year=$currentYear, month=${holiday.month}, day=${holiday.day}", e)
                null
            }
            if (cal != null) {
                val lunarStr = cal.lunar.toString(holiday.year != null)
                Triple(lunarStr, cal.lunarDayClamped, cal.originalLunarDay)
            } else {
                Triple("农历${holiday.month}月${holiday.day}日", false, 0)
            }
        }
    }

    val clampedHint = if (wasClamped) {
        stringResource(R.string.holiday_lunar_day_clamped_hint, originalDay)
    } else ""

    // 对侧日期
    val secondaryDate = remember(holiday) {
        val currentYear = LocalDate.now().year
        if (holiday.calendarType == CalendarType.SOLAR) {
            try {
                val lunar = ChineseCalendar(currentYear, holiday.month ?: 1, holiday.day ?: 1, CalendarType.SOLAR)
                lunar.lunar.toString(false)
            } catch (e: Exception) {
                Logger.w(TAG, "公历转农历失败: year=$currentYear, month=${holiday.month}, day=${holiday.day}", e)
                ""
            }
        } else {
            try {
                val solar = ChineseCalendar(currentYear, holiday.month ?: 1, holiday.day ?: 1, CalendarType.LUNAR).solar
                "${solar.month}月${solar.day}日"
            } catch (e: Exception) {
                Logger.w(TAG, "农历转公历失败: year=$currentYear, month=${holiday.month}, day=${holiday.day}", e)
                ""
            }
        }
    }

    val calendarTypeLabel = stringResource(holiday.calendarType.descResId)
    val repeatTypeLabel = stringResource(holiday.repeatType.descResId)
    val typeInfo = "$calendarTypeLabel · $repeatTypeLabel"

    // 额外信息
    val extraInfo = buildList {
        holiday.repeatInterval?.let { add("每 ${it} 天") }
        holiday.dayOfWeek?.let { add(stringResource(it.descResId)) }
    }.joinToString(" · ")

    val distanceText = when {
        distance == 0 -> stringResource(R.string.holiday_detail_distance_today)
        distance > 0 -> stringResource(R.string.holiday_detail_distance_days, distance)
        else -> ""
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Dimens.radiusLg))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(Dimens.spacingMd)
    ) {
        // 日期行标题
        Text(
            text = stringResource(R.string.holiday_detail_date_info),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(bottom = Dimens.spacingSm)
        )

        // 主日期
        Text(
            text = primaryDate,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(bottom = Dimens.spacingXxs)
        )

        // 钳位提示（农历日超出当月实际天数时显示）
        if (clampedHint.isNotBlank()) {
            Text(
                text = clampedHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.padding(bottom = Dimens.spacingXxs)
            )
        }

        // 对侧日期
        if (secondaryDate.isNotBlank()) {
            Text(
                text = secondaryDate,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.padding(bottom = Dimens.spacingMd)
            )
        }

        // 分割线
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(Dimens.dividerHeight)
                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        )

        Spacer(modifier = Modifier.height(Dimens.spacingMd))

        // 类型信息 + 距离
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = typeInfo,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // 距离 + 情境文案
            Column(horizontalAlignment = Alignment.End) {
                if (distanceText.isNotBlank()) {
                    Text(
                        text = distanceText,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (distance == 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        fontWeight = if (distance == 0) FontWeight.Bold else FontWeight.Normal
                    )
                }
                if (contextLine.isNotBlank()) {
                    Text(
                        text = contextLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        textAlign = TextAlign.End
                    )
                }
            }
        }

        // 额外信息
        if (extraInfo.isNotBlank()) {
            Spacer(modifier = Modifier.height(Dimens.spacingXs))
            Text(
                text = extraInfo,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
        }
    }
}

/**
 * 日历区域
 *
 * 包含月份导航、星期标题和日历网格。
 * 节假日日期始终高亮选中，当月时今日显示红点标记。
 */
@Composable
private fun CalendarSection(holiday: Holiday) {
    val holidaySolarDate = remember(holiday) {
        val currentYear = LocalDate.now().year
        when (holiday.calendarType) {
            CalendarType.SOLAR -> {
                LocalDate.of(currentYear, holiday.month ?: 1, holiday.day ?: 1)
            }
            CalendarType.LUNAR -> {
                val m = holiday.month ?: 1
                val d = holiday.day ?: 1
                try {
                    ChineseCalendar(currentYear, m, d, CalendarType.LUNAR).date
                } catch (e: Exception) {
                    Logger.w(TAG, "holidaySolarDate 农历转换失败: year=$currentYear, month=$m, day=$d", e)
                    LocalDate.of(currentYear, m, d)
                }
            }
        }
    }

    var displayYear by remember { mutableIntStateOf(holidaySolarDate.year) }
    var displayMonth by remember { mutableIntStateOf(holidaySolarDate.monthValue) }
    var showYearPicker by remember { mutableStateOf(false) }

    val weekdayLabels = listOf(
        stringResource(R.string.holiday_editor_weekday_sun),
        stringResource(R.string.holiday_editor_weekday_mon),
        stringResource(R.string.holiday_editor_weekday_tue),
        stringResource(R.string.holiday_editor_weekday_wed),
        stringResource(R.string.holiday_editor_weekday_thu),
        stringResource(R.string.holiday_editor_weekday_fri),
        stringResource(R.string.holiday_editor_weekday_sat),
    )

    val inkDark = MaterialTheme.colorScheme.onSurface
    val inkMuted = MaterialTheme.colorScheme.onSurfaceVariant
    val inkFaint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    val accentRed = MaterialTheme.colorScheme.primary
    val surfaceElevated = MaterialTheme.colorScheme.surfaceContainerLow

    Box {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Dimens.radiusLg))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(Dimens.spacingMd)
        ) {
            // 日历标题
            Text(
                text = stringResource(R.string.holiday_detail_calendar),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(bottom = Dimens.spacingSm)
            )

            // 日历网格
            CalendarGrid(
                displayYear = displayYear,
                displayMonth = displayMonth,
                selectedYear = holidaySolarDate.year,
                selectedMonth = holidaySolarDate.monthValue,
                selectedDay = holidaySolarDate.dayOfMonth,
                weekdayLabels = weekdayLabels,
                inkDark = inkDark,
                inkMuted = inkMuted,
                inkFaint = inkFaint,
                accentRed = accentRed,
                surfaceElevated = surfaceElevated,
                onPreviousMonth = {
                    val prev = YearMonth.of(displayYear, displayMonth).minusMonths(1)
                    displayYear = prev.year
                    displayMonth = prev.monthValue
                },
                onNextMonth = {
                    val next = YearMonth.of(displayYear, displayMonth).plusMonths(1)
                    displayYear = next.year
                    displayMonth = next.monthValue
                },
                onDaySelected = {
                    // 仅切换显示月份，不改变选中日期（保持节假日高亮）
                    displayYear = it.year
                    displayMonth = it.monthValue
                },
                onYearClick = { showYearPicker = true }
            )
        }

        // ── 年份选择弹出面板 ──
        YearPickerPopup(
            visible = showYearPicker,
            currentYear = LocalDate.now().year,
            displayYear = displayYear,
            accentColor = accentRed,
            onYearSelected = { year ->
                displayYear = year
                showYearPicker = false
            },
            onDismiss = { showYearPicker = false }
        )
    }
}
