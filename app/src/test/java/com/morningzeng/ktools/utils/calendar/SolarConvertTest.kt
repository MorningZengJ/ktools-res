package com.morningzeng.ktools.utils.calendar

import com.morningzeng.ktools.enums.CalendarType
import org.junit.Test

/**
 * Direct test of Solar.convert() to verify the reverse conversion
 */
class SolarConvertTest {

    @Test
    fun `solar convert round-trip for 2026 dates`() {
        val solarDates = listOf(
            Triple(2026, 7, 10),
            Triple(2026, 7, 12),
            Triple(2026, 7, 13),
            Triple(2026, 6, 21),
            Triple(2026, 6, 27),
            Triple(2026, 7, 17),
        )

        solarDates.forEach { (y, m, d) ->
            val solar = Solar(y, m, d)
            val lunar = solar.convert()
            val back = lunar.convert()
            println("SOLAR $y/$m/$d -> LUNAR ${lunar.year}/${lunar.month}/${lunar.day} -> SOLAR ${back.year}/${back.month}/${back.day}")
        }
    }

    @Test
    fun `ChineseCalendar round-trip for LUNAR 2026 dates`() {
        val lunarDates = listOf(
            Triple(2026, 5, 26),
            Triple(2026, 5, 28),
            Triple(2026, 5, 29),
            Triple(2026, 7, 1),
        )

        lunarDates.forEach { (y, m, d) ->
            val cal = ChineseCalendar(y, m, d, CalendarType.LUNAR)
            val back = ChineseCalendar(cal.solar.year, cal.solar.month, cal.solar.day, CalendarType.SOLAR)
            println("LUNAR $y/$m/$d -> SOLAR ${cal.solar} -> LUNAR ${back.lunar.year}/${back.lunar.month}/${back.lunar.day}")
        }
    }

    @Test
    fun `direct LibLunar conversion check`() {
        val libLunar = com.nlf.calendar.Lunar.fromYmd(2026, 5, 26)
        val libSolar = libLunar.solar
        println("LibLunar 2026/5/26 -> LibSolar ${libSolar.year}/${libSolar.month}/${libSolar.day}")

        val libLunar2 = com.nlf.calendar.Lunar.fromYmd(2026, 5, 28)
        val libSolar2 = libLunar2.solar
        println("LibLunar 2026/5/28 -> LibSolar ${libSolar2.year}/${libSolar2.month}/${libSolar2.day}")

        val libLunar3 = com.nlf.calendar.Lunar.fromYmd(2026, 5, 29)
        val libSolar3 = libLunar3.solar
        println("LibLunar 2026/5/29 -> LibSolar ${libSolar3.year}/${libSolar3.month}/${libSolar3.day}")
    }
}
