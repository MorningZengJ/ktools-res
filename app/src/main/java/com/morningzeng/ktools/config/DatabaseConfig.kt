package com.morningzeng.ktools.config

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.morningzeng.ktools.dao.CheckinAuthDAO
import com.morningzeng.ktools.dao.CheckinSiteDAO
import com.morningzeng.ktools.dao.HolidayDAO
import com.morningzeng.ktools.dao.HolidayTagRelationDAO
import com.morningzeng.ktools.dao.JustMySocksHistoryDAO
import com.morningzeng.ktools.dao.TagDAO
import com.morningzeng.ktools.dao.SyncHistoryDAO
import com.morningzeng.ktools.dao.WatchlistDAO
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.model.entity.CheckinAuth
import com.morningzeng.ktools.model.entity.CheckinSite
import com.morningzeng.ktools.model.entity.Holiday
import com.morningzeng.ktools.model.entity.HolidayTag
import com.morningzeng.ktools.model.entity.HolidayTagRelation
import com.morningzeng.ktools.model.entity.JustMySocksHistory
import com.morningzeng.ktools.model.entity.SyncHistory
import com.morningzeng.ktools.model.entity.WatchlistItem
import com.morningzeng.ktools.enums.MediaType
import com.morningzeng.ktools.enums.WatchStatus
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

/**
 * Room 数据库配置
 *
 * @author Morning Zeng
 * @since 2025-03-10
 */
@Database(
    entities = [Holiday::class, HolidayTag::class, HolidayTagRelation::class, JustMySocksHistory::class, CheckinAuth::class, CheckinSite::class, SyncHistory::class, WatchlistItem::class],
    version = 20,
    exportSchema = true
)
abstract class DatabaseConfig : RoomDatabase() {
    abstract fun holidayDAO(): HolidayDAO
    abstract fun tagDAO(): TagDAO
    abstract fun holidayTagRelationDAO(): HolidayTagRelationDAO
    abstract fun justMySocksHistoryDAO(): JustMySocksHistoryDAO
    abstract fun checkinSiteDAO(): CheckinSiteDAO
    abstract fun checkinAuthDAO(): CheckinAuthDAO

    abstract fun syncHistoryDAO(): SyncHistoryDAO
    abstract fun watchlistDAO(): WatchlistDAO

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

        /**
         * 迁移 v2 → v3：标签系统改造
         *
         * 1. 创建标签表和关联表
         * 2. 将旧的 holiday_type 数据迁移为标签关联
         * 3. 重建 holiday 表移除 holiday_type 字段
         */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val now = System.currentTimeMillis()

                // 1. 创建标签表
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS holiday_tag (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        created_at INTEGER NOT NULL DEFAULT 0,
                        updated_at INTEGER NOT NULL DEFAULT 0
                    )
                """)

                // 2. 创建关联表
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS holiday_tag_relation (
                        holiday_id INTEGER NOT NULL,
                        tag_id INTEGER NOT NULL,
                        PRIMARY KEY(holiday_id, tag_id),
                        FOREIGN KEY(holiday_id) REFERENCES holiday(id) ON DELETE CASCADE,
                        FOREIGN KEY(tag_id) REFERENCES holiday_tag(id) ON DELETE CASCADE
                    )
                """)
                db.execSQL("CREATE INDEX IF NOT EXISTS index_holiday_tag_relation_holiday_id ON holiday_tag_relation(holiday_id)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_holiday_tag_relation_tag_id ON holiday_tag_relation(tag_id)")

                // 3. 插入默认标签
                // ⚠️ 历史遗留：以下 INSERT 仅用于 v2→v3 迁移，已在 v5→v6 迁移中全部删除。
                // 禁止在新迁移中参考或复制此模式。标签完全由用户创建或同步/导入时按名称静默新建。
                db.execSQL("INSERT INTO holiday_tag (id, name, created_at, updated_at) VALUES (1, '生日', $now, $now)")
                db.execSQL("INSERT INTO holiday_tag (id, name, created_at, updated_at) VALUES (2, '红节', $now, $now)")
                db.execSQL("INSERT INTO holiday_tag (id, name, created_at, updated_at) VALUES (3, '其他节日', $now, $now)")
                db.execSQL("INSERT INTO holiday_tag (id, name, created_at, updated_at) VALUES (4, '营销节日', $now, $now)")
                db.execSQL("INSERT INTO holiday_tag (id, name, created_at, updated_at) VALUES (5, '逝世周年纪念日', $now, $now)")
                db.execSQL("INSERT INTO holiday_tag (id, name, created_at, updated_at) VALUES (6, '续订', $now, $now)")
                db.execSQL("INSERT INTO holiday_tag (id, name, created_at, updated_at) VALUES (7, '中国节假日', $now, $now)")
                db.execSQL("INSERT INTO holiday_tag (id, name, created_at, updated_at) VALUES (8, '节气', $now, $now)")

                // 4. 迁移旧数据：将 holiday_type 转换为标签关联
                // BIRTHDAY → tag_id 1 (生日)
                db.execSQL("INSERT INTO holiday_tag_relation (holiday_id, tag_id) SELECT id, 1 FROM holiday WHERE holiday_type = 'BIRTHDAY'")
                // RED_FESTIVAL → tag_id 2 (红节)
                db.execSQL("INSERT INTO holiday_tag_relation (holiday_id, tag_id) SELECT id, 2 FROM holiday WHERE holiday_type = 'RED_FESTIVAL'")
                // OTHER_FESTIVAL → tag_id 3 (其他节日)
                db.execSQL("INSERT INTO holiday_tag_relation (holiday_id, tag_id) SELECT id, 3 FROM holiday WHERE holiday_type = 'OTHER_FESTIVAL'")
                // MARKETING_FESTIVAL → tag_id 4 (营销节日)
                db.execSQL("INSERT INTO holiday_tag_relation (holiday_id, tag_id) SELECT id, 4 FROM holiday WHERE holiday_type = 'MARKETING_FESTIVAL'")
                // DEAD_ANNIVERSARY → tag_id 5 (逝世周年纪念日)
                db.execSQL("INSERT INTO holiday_tag_relation (holiday_id, tag_id) SELECT id, 5 FROM holiday WHERE holiday_type = 'DEAD_ANNIVERSARY'")
                // SUBSCRIPTION_RENEWAL → tag_id 6 (续订)
                db.execSQL("INSERT INTO holiday_tag_relation (holiday_id, tag_id) SELECT id, 6 FROM holiday WHERE holiday_type = 'SUBSCRIPTION_RENEWAL'")
                // CN → tag_id 7 (中国节假日)
                db.execSQL("INSERT INTO holiday_tag_relation (holiday_id, tag_id) SELECT id, 7 FROM holiday WHERE holiday_type = 'CN'")

                // 5. 重建 holiday 表移除 holiday_type 字段
                db.execSQL("""
                    CREATE TABLE holiday_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        year INTEGER,
                        month INTEGER,
                        day INTEGER,
                        calendar_type TEXT NOT NULL DEFAULT 'SOLAR',
                        sync_id TEXT NOT NULL DEFAULT '',
                        updated_at INTEGER NOT NULL DEFAULT 0
                    )
                """)
                db.execSQL("INSERT INTO holiday_new SELECT id, title, year, month, day, calendar_type, sync_id, updated_at FROM holiday")
                db.execSQL("DROP TABLE holiday")
                db.execSQL("ALTER TABLE holiday_new RENAME TO holiday")
            }
        }

        /**
         * 迁移 v3 → v4：周期类型支持
         *
         * 新增字段：
         * - repeat_type: 重复周期类型（YEARLY, MONTHLY, WEEKLY, DAILY, CUSTOM）
         * - repeat_interval: 自定义周期天数（仅 CUSTOM 类型有效）
         * - day_of_week: 星期几（仅 WEEKLY 类型有效）
         */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. 添加 repeat_type 字段，默认值为 YEARLY
                db.execSQL("ALTER TABLE holiday ADD COLUMN repeat_type TEXT NOT NULL DEFAULT 'YEARLY'")
                // 2. 添加 repeat_interval 字段（自定义天数）
                db.execSQL("ALTER TABLE holiday ADD COLUMN repeat_interval INTEGER")
                // 3. 添加 day_of_week 字段（星期几，WEEKLY 类型用）
                db.execSQL("ALTER TABLE holiday ADD COLUMN day_of_week TEXT")
            }
        }

        /**
         * 迁移 v4 → v5：循环次数支持
         *
         * 新增字段：
         * - repeat_count: 循环次数（null 表示无限循环，正整数表示重复 N 次后停止）
         */
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE holiday ADD COLUMN repeat_count INTEGER")
            }
        }

        /**
         * 迁移 v5 → v6：移除内置标签
         *
         * 删除所有内置标签数据及其关联关系，标签改为完全由用户管理。
         */
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val builtInTags = listOf(
                    "生日", "红节", "其他节日", "营销节日",
                    "逝世周年纪念日", "续订", "中国节假日", "节气", "祭祀节日"
                )
                for (tagName in builtInTags) {
                    db.execSQL("DELETE FROM holiday_tag_relation WHERE tag_id = (SELECT id FROM holiday_tag WHERE name = '$tagName')")
                    db.execSQL("DELETE FROM holiday_tag WHERE name = '$tagName'")
                }
            }
        }

        /**
         * 迁移 v6 → v7：标签双维度类型系统
         *
         * 新增字段：
         * - type: 情绪类型（JOYFUL, SOLEMN, SORROWFUL 等），驱动视觉表现
         * - category: 语义分类（BIRTHDAY, FESTIVAL, MEMORIAL 等），驱动业务逻辑
         *
         * 默认值：type = JOYFUL, category = FESTIVAL
         */
        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE holiday_tag ADD COLUMN type TEXT NOT NULL DEFAULT 'JOYFUL'")
                db.execSQL("ALTER TABLE holiday_tag ADD COLUMN category TEXT NOT NULL DEFAULT 'FESTIVAL'")
            }
        }

        /**
         * 迁移 v7 → v8：移除 TagCategory，仅保留 TagType
         *
         * 删除 category 列，TagType 承担全部职责（颜色 + emoji + 文案风格）。
         * 使用重建表方式兼容 minSdk=26（DROP COLUMN 需要 SQLite 3.35.0+ / API 31+）。
         */
        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE holiday_tag_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        type TEXT NOT NULL DEFAULT 'JOYFUL',
                        created_at INTEGER NOT NULL DEFAULT 0,
                        updated_at INTEGER NOT NULL DEFAULT 0
                    )
                """)
                db.execSQL("INSERT INTO holiday_tag_new (id, name, type, created_at, updated_at) SELECT id, name, type, created_at, updated_at FROM holiday_tag")
                db.execSQL("DROP TABLE holiday_tag")
                db.execSQL("ALTER TABLE holiday_tag_new RENAME TO holiday_tag")
            }
        }

        /**
         * 迁移 v8 → v9：JustMySocks 带宽历史记录
         *
         * 新增 just_my_socks_history 表，用于持久化 API 查询结果，
         * 支持离线缓存和历史记录展示。
         */
        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS just_my_socks_history (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        service_id TEXT NOT NULL,
                        subscription_id TEXT NOT NULL,
                        total INTEGER NOT NULL,
                        counter INTEGER NOT NULL,
                        reset_day INTEGER NOT NULL,
                        queried_at INTEGER NOT NULL
                    )
                """)
                db.execSQL("CREATE INDEX IF NOT EXISTS index_just_my_socks_history_service_subscription ON just_my_socks_history(service_id, subscription_id)")
            }
        }

        /**
         * 迁移 v9 → v10：标签自定义颜色
         *
         * 新增 color 字段（nullable INTEGER），用户可为标签选择自定义颜色。
         * 为 null 时使用 TagType.colorSeed 默认颜色。
         */
        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE holiday_tag ADD COLUMN color INTEGER")
            }
        }

        /**
         * 迁移 v10 → v11：签到登录会话表
         *
         * 创建 checkin_auth 表，用于持久化 Cookie 和用户 ID，
         * 供 CheckinCookieInterceptor 在后续请求中注入请求头。
         */
        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS checkin_auth (
                        id INTEGER NOT NULL PRIMARY KEY,
                        cookie TEXT NOT NULL DEFAULT '',
                        user_id TEXT NOT NULL DEFAULT '',
                        is_logged_in INTEGER NOT NULL DEFAULT 0,
                        username TEXT NOT NULL DEFAULT '',
                        updated_at INTEGER NOT NULL DEFAULT 0
                    )
                """)
            }
        }

        /**
         * 迁移 v11 → v12：修复 checkin_auth 表（开发阶段 schema 调整）
         *
         * 幂等建表，确保 checkin_auth 存在且结构与当前实体一致。
         */
        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS checkin_auth (
                        id INTEGER NOT NULL PRIMARY KEY,
                        cookie TEXT NOT NULL DEFAULT '',
                        user_id TEXT NOT NULL DEFAULT '',
                        is_logged_in INTEGER NOT NULL DEFAULT 0,
                        username TEXT NOT NULL DEFAULT '',
                        updated_at INTEGER NOT NULL DEFAULT 0
                    )
                """)
            }
        }

        /**
         * 迁移 v12 → v13：多站点签到支持
         *
         * 1. 创建 checkin_site 表（站点配置）
         * 2. 重建 checkin_auth 表以支持 site_id 复合主键
         * 3. 插入默认 EB 站点
         */
        private val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val now = System.currentTimeMillis()

                // 1. 创建 checkin_site 表
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS checkin_site (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        base_url TEXT NOT NULL,
                        description TEXT NOT NULL DEFAULT '',
                        sort_order INTEGER NOT NULL DEFAULT 0,
                        enabled INTEGER NOT NULL DEFAULT 1,
                        created_at INTEGER NOT NULL DEFAULT 0,
                        updated_at INTEGER NOT NULL DEFAULT 0
                    )
                """)

                // 2. 插入默认 EB 站点
                db.execSQL("""
                    INSERT INTO checkin_site (id, name, base_url, description, sort_order, enabled, created_at, updated_at)
                    VALUES (1, 'EB', 'https://spzz.100101.cn:13000/', 'EB 签到站点', 0, 1, $now, $now)
                """)

                // 3. 重建 checkin_auth 表以支持 site_id 复合主键
                db.execSQL("""
                    CREATE TABLE checkin_auth_new (
                        id INTEGER NOT NULL,
                        site_id INTEGER NOT NULL,
                        cookie TEXT NOT NULL DEFAULT '',
                        user_id TEXT NOT NULL DEFAULT '',
                        is_logged_in INTEGER NOT NULL DEFAULT 0,
                        username TEXT NOT NULL DEFAULT '',
                        updated_at INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY (id, site_id)
                    )
                """)
                db.execSQL("""
                    INSERT INTO checkin_auth_new (id, site_id, cookie, user_id, is_logged_in, username, updated_at)
                    SELECT id, 1, cookie, user_id, is_logged_in, username, updated_at FROM checkin_auth
                """)
                db.execSQL("DROP TABLE checkin_auth")
                db.execSQL("ALTER TABLE checkin_auth_new RENAME TO checkin_auth")
            }
        }

        /**
         * 迁移 v13 → v14：修正 checkin_auth 的 id 字段
         *
         * MIGRATION_12_13 将旧表的 id 原样复制到新复合主键表，
         * 但所有 DAO 查询都按 `id = 0` 过滤，导致升级用户已登录状态丢失。
         * 本迁移将 site_id = 1 的行的 id 修正为 0。
         */
        private val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE checkin_auth SET id = 0 WHERE site_id = 1")
            }
        }

        /**
         * 迁移 v14 → v15：新增 sync_history 表
         *
         * 用于持久化设备间同步的摘要记录。
         */
        private val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS sync_history (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        timestamp INTEGER NOT NULL DEFAULT 0,
                        remote_device_name TEXT NOT NULL,
                        direction TEXT NOT NULL,
                        merge_mode TEXT NOT NULL,
                        holidays_added INTEGER NOT NULL DEFAULT 0,
                        holidays_updated INTEGER NOT NULL DEFAULT 0,
                        holidays_skipped INTEGER NOT NULL DEFAULT 0,
                        holidays_deleted INTEGER NOT NULL DEFAULT 0,
                        tags_created INTEGER NOT NULL DEFAULT 0,
                        tags_linked INTEGER NOT NULL DEFAULT 0,
                        config_updated INTEGER NOT NULL DEFAULT 0
                    )
                """)
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_history_timestamp ON sync_history(timestamp)")
            }
        }

        /**
         * 迁移 v15 → v16：新增缺失的性能索引
         *
         * 1. holiday 表：sync_id、month、day、calendar_type、repeat_type
         * 2. holiday_tag 表：name
         * 3. checkin_site 表：sort_order、base_url
         * 4. just_my_socks_history 表：扩展索引覆盖 queried_at
         */
        private val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Holiday 表索引
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_holiday_sync_id ON holiday(sync_id)")
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_holiday_month ON holiday(month)")
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_holiday_day ON holiday(day)")
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_holiday_calendar_type ON holiday(calendar_type)")
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_holiday_repeat_type ON holiday(repeat_type)")

                // HolidayTag 表索引
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_holiday_tag_name ON holiday_tag(name)")

                // CheckinSite 表索引
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_checkin_site_sort_order ON checkin_site(sort_order)")
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_checkin_site_base_url ON checkin_site(base_url)")

                // JustMySocksHistory 表：替换旧索引为覆盖 queried_at 的新索引
                db.execSQL("DROP INDEX IF EXISTS index_just_my_socks_history_service_subscription")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_just_my_socks_history_service_sub_q ON just_my_socks_history(service_id, subscription_id, queried_at)")
            }
        }

        /**
         * 迁移 v16 → v17：添加复合索引优化 getAllWithDate 查询
         */
        private val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_holiday_month_day ON holiday(month, day)")
            }
        }

        /**
         * 迁移 v17 → v18：影视清单表
         *
         * 新增 watchlist_item 表，用于持久化用户的影视想看清单，
         * 包含本地缓存字段以便离线浏览列表。
         */
        private val MIGRATION_17_18 = object : Migration(17, 18) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS watchlist_item (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        tmdb_id INTEGER NOT NULL,
                        media_type TEXT NOT NULL,
                        title TEXT NOT NULL,
                        original_title TEXT,
                        poster_path TEXT,
                        release_date TEXT,
                        overview TEXT,
                        vote_average REAL,
                        watched INTEGER NOT NULL DEFAULT 0,
                        user_notes TEXT,
                        user_rating REAL,
                        created_at INTEGER NOT NULL DEFAULT 0,
                        updated_at INTEGER NOT NULL DEFAULT 0
                    )
                """)
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS idx_watchlist_tmdb ON watchlist_item(tmdb_id, media_type)")
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_watchlist_watched ON watchlist_item(watched)")
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_watchlist_created ON watchlist_item(created_at)")
            }
        }

        /**
         * 迁移 v18 → v19：观看状态从布尔值升级为 5 态枚举
         *
         * 1. 新增 watch_status 文本列（Room 原生枚举序列化为 TEXT）
         * 2. 迁移旧数据：watched=1 → 'WATCHED'，watched=0 保持默认 'WANT_TO_WATCH'
         * 3. 通过重建表移除 watched 列并更新索引（兼容 minSdk=26）
         */
        private val MIGRATION_18_19 = object : Migration(18, 19) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. 添加新列
                db.execSQL("ALTER TABLE watchlist_item ADD COLUMN watch_status TEXT NOT NULL DEFAULT 'WANT_TO_WATCH'")

                // 2. 迁移数据：watched=1 → WATCHED
                db.execSQL("UPDATE watchlist_item SET watch_status = 'WATCHED' WHERE watched = 1")

                // 3. 重建表以移除 watched 列
                db.execSQL("""
                    CREATE TABLE watchlist_item_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        tmdb_id INTEGER NOT NULL,
                        media_type TEXT NOT NULL,
                        title TEXT NOT NULL,
                        original_title TEXT,
                        poster_path TEXT,
                        release_date TEXT,
                        overview TEXT,
                        vote_average REAL,
                        watch_status TEXT NOT NULL DEFAULT 'WANT_TO_WATCH',
                        user_notes TEXT,
                        user_rating REAL,
                        created_at INTEGER NOT NULL DEFAULT 0,
                        updated_at INTEGER NOT NULL DEFAULT 0
                    )
                """)
                db.execSQL("""
                    INSERT INTO watchlist_item_new
                    SELECT id, tmdb_id, media_type, title, original_title, poster_path,
                           release_date, overview, vote_average, watch_status,
                           user_notes, user_rating, created_at, updated_at
                    FROM watchlist_item
                """)
                db.execSQL("DROP TABLE watchlist_item")
                db.execSQL("ALTER TABLE watchlist_item_new RENAME TO watchlist_item")

                // 4. 重建索引
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS idx_watchlist_tmdb ON watchlist_item(tmdb_id, media_type)")
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_watchlist_watch_status ON watchlist_item(watch_status)")
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_watchlist_created ON watchlist_item(created_at)")
            }
        }

        /**
         * 迁移 v19 → v20：WatchlistItem 同步字段
         *
         * 新增 sync_id 和 sync_updated_at 字段，使 WatchlistItem 支持跨设备同步和导入导出。
         * sync_id 默认为空字符串，sync_updated_at 默认为 0，应用启动时由 SyncDataInitializer 填充。
         */
        private val MIGRATION_19_20 = object : Migration(19, 20) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE watchlist_item ADD COLUMN sync_id TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE watchlist_item ADD COLUMN sync_updated_at INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_watchlist_sync_id ON watchlist_item(sync_id)")
            }
        }

        /** 每次打开数据库时确保默认 EB 站点存在（含破坏性迁移后的恢复） */
        private val defaultSiteCallback = object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                seedDefaultSite(db)
            }

            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                seedDefaultSite(db)
            }

            private fun seedDefaultSite(db: SupportSQLiteDatabase) {
                val now = System.currentTimeMillis()
                db.execSQL("""
                    INSERT OR IGNORE INTO checkin_site (id, name, base_url, description, sort_order, enabled, created_at, updated_at)
                    VALUES (1, 'EB', 'https://spzz.100101.cn:13000/', 'EB 签到站点', 0, 1, $now, $now)
                """)
            }
        }

        fun getDatabase(context: Context, passphrase: String): DatabaseConfig {
            return INSTANCE ?: synchronized(this) {
                val build = Room.databaseBuilder(
                    context.applicationContext,
                    DatabaseConfig::class.java,
                    Constants.DATABASE_NAME
                )
                    .openHelperFactory(SupportOpenHelperFactory(passphrase.toByteArray()))
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17, MIGRATION_17_18, MIGRATION_18_19, MIGRATION_19_20)
                    .addCallback(defaultSiteCallback)
                    .build()
                INSTANCE = build
                build
            }
        }

        @TypeConverter
        fun mediaTypeFromString(value: String): MediaType = MediaType.valueOf(value)

        @TypeConverter
        fun mediaTypeToString(type: MediaType): String = type.name

    }
}
