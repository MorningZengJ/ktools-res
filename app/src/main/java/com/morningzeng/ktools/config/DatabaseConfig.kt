package com.morningzeng.ktools.config

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.morningzeng.ktools.dao.HolidayDAO
import com.morningzeng.ktools.model.entity.Holiday
import net.sqlcipher.database.SQLiteDatabase
import net.sqlcipher.database.SupportFactory

/**
 * @author Morning Zeng
 * @since 2025-03-10
 */
@Database(entities = [Holiday::class], version = 2, exportSchema = true)
abstract class DatabaseConfig : RoomDatabase() {
    abstract fun holidayDAO(): HolidayDAO

    companion object {
        @Volatile
        private var INSTANCE: DatabaseConfig? = null

        /**
         * 迁移 v1 → v2：新增 sync_id 和 updated_at 字段
         *
         * sync_id 默认为空字符串，应用启动时由 SyncDataInitializer 填充 UUID。
         * updated_at 默认为 0，应用启动时填充为当前时间戳。
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE holiday ADD COLUMN sync_id TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE holiday ADD COLUMN updated_at INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getDatabase(context: Context, passphrase: String): DatabaseConfig {
            return INSTANCE ?: synchronized(this) {
                val build = Room.databaseBuilder(
                    context.applicationContext,
                    DatabaseConfig::class.java,
                    "k_tools"
                )
                    .openHelperFactory(SupportFactory(SQLiteDatabase.getBytes(passphrase.toCharArray())))
                    .addMigrations(MIGRATION_1_2)
                    .build()
                INSTANCE = build
                build
            }
        }
    }
}