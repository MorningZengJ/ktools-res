package com.morningzeng.ktools.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.morningzeng.ktools.model.entity.Holiday
import kotlinx.coroutines.flow.Flow

/**
 * @author Morning Zeng
 * @since 2025-03-10
 */
@Dao
interface HolidayDAO {
    @Query("SELECT * FROM holiday")
    fun getAll(): Flow<List<Holiday>>

    @Insert
    suspend fun insert(holiday: Holiday)

    @Update
    suspend fun update(holiday: Holiday)

    @Delete
    suspend fun delete(holiday: Holiday)

    @Query("SELECT * FROM holiday WHERE id = :id")
    suspend fun get(id: Long): Holiday?

}