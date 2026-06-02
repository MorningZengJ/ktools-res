package com.morningzeng.ktools.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.morningzeng.ktools.model.entity.Holiday
import kotlinx.coroutines.flow.Flow

/**
 * 节假日数据访问对象
 *
 * @author Morning Zeng
 * @since 2025-03-10
 */
@Dao
interface HolidayDAO {
    @Query("SELECT * FROM holiday")
    fun getAll(): Flow<List<Holiday>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(holiday: Holiday)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(holidays: List<Holiday>)

    @Update
    suspend fun update(holiday: Holiday)

    @Delete
    suspend fun delete(holiday: Holiday)

    @Query("DELETE FROM holiday")
    suspend fun deleteAll()

    @Query("SELECT * FROM holiday WHERE id = :id")
    suspend fun get(id: Long): Holiday?

    @Query("SELECT * FROM holiday WHERE title LIKE '%' || :keyword || '%'")
    fun searchByTitle(keyword: String): Flow<List<Holiday>>

    @Query("SELECT COUNT(*) FROM holiday")
    suspend fun count(): Int

    /**
     * 批量导入数据（事务）
     * 先清空现有数据，再插入新数据
     */
    @Transaction
    suspend fun importAll(holidays: List<Holiday>) {
        deleteAll()
        insertAll(holidays)
    }
}
