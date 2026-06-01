package com.morningzeng.ktools.config

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.morningzeng.ktools.dao.HolidayDAO
import com.morningzeng.ktools.model.entity.Holiday
import net.sqlcipher.database.SQLiteDatabase
import net.sqlcipher.database.SupportFactory

/**
 * @author Morning Zeng
 * @since 2025-03-10
 */
@Database(entities = [Holiday::class], version = 1, exportSchema = false)
abstract class DatabaseConfig : RoomDatabase() {
    abstract fun holidayDAO(): HolidayDAO

    companion object {
        @Volatile
        private var INSTANCE: DatabaseConfig? = null

        fun getDatabase(context: Context, passphrase: String): DatabaseConfig {
            return INSTANCE ?: synchronized(this) {
                val build = Room.databaseBuilder(
                    context.applicationContext,
                    DatabaseConfig::class.java,
                    "k_tools"
                )
                    .openHelperFactory(SupportFactory(SQLiteDatabase.getBytes(passphrase.toCharArray())))
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = build
                build
            }
        }
    }
}