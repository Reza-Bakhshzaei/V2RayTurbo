

package reza.bz.v2rayturbo.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ServerProfileEntity::class, SubscriptionEntity::class],
    version = 9,
    exportSchema = false
)
abstract class V2RayDatabase : RoomDatabase() {

    abstract fun profileDao(): ProfileDao
    abstract fun subscriptionDao(): SubscriptionDao

    companion object {

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
ALTER TABLE server_profiles
ADD COLUMN isSelected INTEGER NOT NULL DEFAULT 0
""".trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {

                val columns = listOf(
                    "uuid TEXT",
                    "username TEXT",
                    "password TEXT",
                    "encryption TEXT",
                    "method TEXT",
                    "network TEXT",
                    "host TEXT",
                    "path TEXT",
                    "serviceName TEXT",
                    "security TEXT",
                    "sni TEXT",
                    "fingerprint TEXT",
                    "alpn TEXT",
                    "allowInsecure INTEGER NOT NULL DEFAULT 0",
                    "flow TEXT",
                    "publicKey TEXT",
                    "shortId TEXT"
                )

                columns.forEach { column ->
                    database.execSQL(
                        "ALTER TABLE server_profiles ADD COLUMN $column"
                    )
                }
            }
        }
        val MIGRATION_3_4 = object : Migration(3, 4){
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    ALTER TABLE server_profiles
                    ADD COLUMN profileHash TEXT NOT NULL DEFAULT ''
                """.trimIndent())

                database.execSQL("""
                    UPDATE server_profiles
                    SET profileHash = 'legacy:' || id
                """.trimIndent())

                database.execSQL("""
                    CREATE UNIQUE INDEX IF NOT EXISTS
                    index_server_profiles_profileHash
                    ON server_profiles(profileHash)
                """.trimMargin())
            }
        }
        val MIGRATION_4_5 = object : Migration(4, 5){
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    ALTER TABLE server_profiles
                    ADD COLUMN headerType TEXT
                """.trimIndent())

                database.execSQL("""
                    ALTER TABLE server_profiles
                    ADD COLUMN grpcMode TEXT
                """.trimIndent())

                database.execSQL("""
                    ALTER TABLE server_profiles
                    ADD COLUMN spiderX TEXT
                """.trimMargin())
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
            ALTER TABLE server_profiles
            ADD COLUMN pingMs INTEGER
            """.trimIndent()
                )

                database.execSQL(
                    """
            ALTER TABLE server_profiles
            ADD COLUMN lastPingAt INTEGER
            """.trimIndent()
                )
            }
        }
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
            CREATE TABLE IF NOT EXISTS subscriptions (
                id TEXT NOT NULL,
                name TEXT NOT NULL,
                url TEXT NOT NULL,
                lastUpdatedAt INTEGER,
                PRIMARY KEY(id)
            )
        """.trimIndent())

                database.execSQL("""
            CREATE UNIQUE INDEX IF NOT EXISTS
            index_subscriptions_url
            ON subscriptions(url)
        """.trimIndent())
            }
        }
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
            ALTER TABLE server_profiles
            ADD COLUMN subscriptionId TEXT
        """.trimIndent())

                database.execSQL("""
            CREATE INDEX IF NOT EXISTS
            index_server_profiles_subscriptionId
            ON server_profiles(subscriptionId)
        """.trimIndent())
            }
        }
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
            ALTER TABLE subscriptions
            ADD COLUMN profileHashes TEXT NOT NULL DEFAULT ''
            """.trimIndent()
                )
            }
        }
    }
}
