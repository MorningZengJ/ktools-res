package com.morningzeng.ktools.utils.calendar

import androidx.annotation.StringRes
import com.morningzeng.ktools.R
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.sin

/**
 * 24节气计算器
 *
 * 基于太阳黄经的天文算法，计算任意年份（1900-2100）的24节气日期。
 * 采用 Jean Meeus《天文算法》中的简化太阳黄经公式，配合牛顿迭代法求解。
 *
 * @author Morning Zeng
 * @since 2025-06-02
 */
object SolarTermCalculator {

    /**
     * 24节气枚举，按一年中的时间顺序排列
     *
     * @param eclipticLongitude 太阳黄经（度），从春分点（0°）起算
     * @param approxDayOfYear 近似日期在一年中的第几天（1-based）
     * @param nameResId 节气名称的字符串资源 ID
     * @param approxMonth 近似月份（用于显示）
     * @param approxDay 近似日（用于显示）
     */
    enum class SolarTerm(
        val eclipticLongitude: Double,
        val approxDayOfYear: Int,
        @StringRes val nameResId: Int,
        val approxMonth: Int,
        val approxDay: Int
    ) {
        MINOR_COLD(285.0, 6, R.string.solar_term_minor_cold, 1, 6),
        MAJOR_COLD(300.0, 20, R.string.solar_term_major_cold, 1, 20),
        START_OF_SPRING(315.0, 35, R.string.solar_term_start_spring, 2, 4),
        RAIN_WATER(330.0, 50, R.string.solar_term_rain_water, 2, 19),
        AWAKENING_INSECTS(345.0, 65, R.string.solar_term_awakening_insects, 3, 6),
        SPRING_EQUINOX(0.0, 79, R.string.solar_term_spring_equinox, 3, 20),
        CLEAR_BRIGHT(15.0, 95, R.string.solar_term_clear_bright, 4, 5),
        GRAIN_RAIN(30.0, 110, R.string.solar_term_grain_rain, 4, 20),
        START_OF_SUMMER(45.0, 126, R.string.solar_term_start_summer, 5, 6),
        GRAIN_BUDS(60.0, 141, R.string.solar_term_grain_buds, 5, 21),
        GRAIN_IN_EAR(75.0, 157, R.string.solar_term_grain_in_ear, 6, 6),
        SUMMER_SOLSTICE(90.0, 172, R.string.solar_term_summer_solstice, 6, 21),
        MINOR_HEAT(105.0, 188, R.string.solar_term_minor_heat, 7, 7),
        MAJOR_HEAT(120.0, 204, R.string.solar_term_major_heat, 7, 23),
        START_OF_AUTUMN(135.0, 219, R.string.solar_term_start_autumn, 8, 7),
        END_OF_HEAT(150.0, 235, R.string.solar_term_end_heat, 8, 23),
        WHITE_DEW(165.0, 251, R.string.solar_term_white_dew, 9, 8),
        AUTUMN_EQUINOX(180.0, 266, R.string.solar_term_autumn_equinox, 9, 23),
        COLD_DEW(195.0, 281, R.string.solar_term_cold_dew, 10, 8),
        FROST_DESCENT(210.0, 296, R.string.solar_term_frost_descent, 10, 23),
        START_OF_WINTER(225.0, 311, R.string.solar_term_start_winter, 11, 7),
        MINOR_SNOW(240.0, 326, R.string.solar_term_minor_snow, 11, 22),
        MAJOR_SNOW(255.0, 341, R.string.solar_term_major_snow, 12, 7),
        WINTER_SOLSTICE(270.0, 356, R.string.solar_term_winter_solstice, 12, 22)
    }

    /**
     * 节气日期结果
     */
    data class SolarTermDate(
        val term: SolarTerm,
        val date: LocalDate
    )

    /**
     * 获取指定年份的所有24节气日期
     *
     * @param year 年份（1900-2100）
     * @return 24个节气日期，按时间顺序排列
     */
    fun getSolarTermsForYear(year: Int): List<SolarTermDate> {
        return SolarTerm.entries.map { term ->
            val jd = findSolarTermJD(
                year = year,
                targetLon = term.eclipticLongitude,
                initialEstimate = dateToJD(year, 1, 1) + term.approxDayOfYear - 1
            )
            SolarTermDate(term, jdToDate(jd))
        }
    }

    /**
     * 获取指定节气的下一次出现日期
     *
     * @param term 节气
     * @param fromDate 从该日期开始计算
     * @return 下一次出现的节气日期
     */
    fun getNextOccurrence(term: SolarTerm, fromDate: LocalDate): SolarTermDate {
        val thisYearDate = getSolarTermDate(fromDate.year, term)
        return if (thisYearDate.date >= fromDate) {
            thisYearDate
        } else {
            getSolarTermDate(fromDate.year + 1, term)
        }
    }

    /**
     * 获取所有24节气的下一次出现日期
     *
     * @param fromDate 从该日期开始计算
     * @return 24个节气的下一次出现日期
     */
    fun getAllNextOccurrences(fromDate: LocalDate): List<SolarTermDate> {
        return SolarTerm.entries.map { term ->
            getNextOccurrence(term, fromDate)
        }
    }

    /**
     * 获取指定年份的单个节气日期
     */
    private fun getSolarTermDate(year: Int, term: SolarTerm): SolarTermDate {
        val jd = findSolarTermJD(
            year = year,
            targetLon = term.eclipticLongitude,
            initialEstimate = dateToJD(year, 1, 1) + term.approxDayOfYear - 1
        )
        return SolarTermDate(term, jdToDate(jd))
    }

    /**
     * 太阳黄经计算（简化 Meeus 公式）
     *
     * @param jd 儒略日
     * @return 太阳黄经（度），范围 [0, 360)
     */
    private fun sunLongitude(jd: Double): Double {
        val t = (jd - J2000) / JULIAN_CENTURY_DAYS

        // 太阳几何平黄经
        val l0 = (280.46646 + 36000.76983 * t + 0.0003032 * t * t) % DEGREES_FULL

        // 太阳平近点角
        val m = (357.52911 + 35999.05029 * t - 0.0001537 * t * t) % DEGREES_FULL
        val mRad = Math.toRadians(m)

        // 中心差
        val c = (1.914602 - 0.004817 * t - 0.000014 * t * t) * sin(mRad) +
                (0.019993 - 0.000101 * t) * sin(2 * mRad) +
                0.000289 * sin(3 * mRad)

        // 太阳真黄经
        val sunLon = (l0 + c) % DEGREES_FULL

        // 章动修正（视黄经）
        val omega = 125.04 - 1934.136 * t
        val apparentLon = sunLon - 0.00569 - 0.00478 * sin(Math.toRadians(omega))

        return ((apparentLon % DEGREES_FULL) + DEGREES_FULL) % DEGREES_FULL
    }

    /**
     * 牛顿迭代法求解节气对应的儒略日
     *
     * @param year 年份
     * @param targetLon 目标太阳黄经（度）
     * @param initialEstimate 初始估计的儒略日
     * @return 精确的儒略日
     */
    private fun findSolarTermJD(
        year: Int,
        targetLon: Double,
        initialEstimate: Double
    ): Double {
        var jd = initialEstimate
        repeat(MAX_ITERATIONS) {
            val currentLon = sunLongitude(jd)
            var diff = targetLon - currentLon
            // 归一化到 [-180, 180]，确保走最短路径
            if (diff > HALF_CIRCLE) diff -= DEGREES_FULL
            if (diff < -HALF_CIRCLE) diff += DEGREES_FULL
            if (abs(diff) < CONVERGENCE_THRESHOLD) return jd
            // 太阳每天约移动 0.9856°
            jd += diff / DEGREES_FULL * TROPICAL_YEAR_DAYS
        }
        return jd
    }

    /**
     * 儒略日转公历日期
     */
    private fun jdToDate(jd: Double): LocalDate {
        val z = (jd + 0.5).toLong()
        val f = (jd + 0.5) - z

        val a = if (z < GREGORIAN_CUTOVER_JD) {
            z
        } else {
            val alpha = ((z - 1867216.25) / 36524.25).toLong()
            z + 1 + alpha - alpha / 4
        }

        val b = a + 1524
        val c = ((b - 122.1) / 365.25).toLong()
        val d = (365.25 * c).toLong()
        val e = ((b - d) / 30.6001).toLong()

        val day = (b - d - (30.6001 * e).toLong()).toInt()
        val month = if (e < 14) (e - 1).toInt() else (e - 13).toInt()
        val year = if (month > 2) (c - 4716).toInt() else (c - 4715).toInt()

        return LocalDate.of(year, month, day)
    }

    /**
     * 公历日期转儒略日
     */
    private fun dateToJD(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = y / 100
        val b = 2 - a + a / 4
        return (365.25 * (y + 4716)).toLong() + (30.6001 * (m + 1)).toLong() + day + b - 1524.5
    }

    // 常量
    private const val J2000 = 2451545.0                    // J2000.0 历元的儒略日
    private const val JULIAN_CENTURY_DAYS = 36525.0        // 一个儒略世纪的天数
    private const val TROPICAL_YEAR_DAYS = 365.2422        // 回归年的天数
    private const val DEGREES_FULL = 360.0                 // 一周天度数
    private const val HALF_CIRCLE = 180.0                  // 半周天度数
    private const val GREGORIAN_CUTOVER_JD = 2299161L      // 格里历切换的儒略日
    private const val MAX_ITERATIONS = 50                  // 最大迭代次数
    private const val CONVERGENCE_THRESHOLD = 0.00001      // 收敛阈值（度）
}
