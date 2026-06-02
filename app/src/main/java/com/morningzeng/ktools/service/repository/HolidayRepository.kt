package com.morningzeng.ktools.service.repository

import com.morningzeng.ktools.dao.HolidayDAO
import com.morningzeng.ktools.model.entity.Holiday
import javax.inject.Inject

/**
 * 节假日数据仓库
 *
 * @author Morning Zeng
 * @since 2025-03-10
 */
class HolidayRepository @Inject constructor(private val holidayDAO: HolidayDAO) {
    fun getAllHolidays() = holidayDAO.getAll()

    suspend fun insertHoliday(holiday: Holiday) = holidayDAO.insert(holiday)

    suspend fun updateHoliday(holiday: Holiday) = holidayDAO.update(holiday)

    suspend fun deleteHoliday(holiday: Holiday) = holidayDAO.delete(holiday)

    suspend fun getHoliday(id: Long) = holidayDAO.get(id)
}
