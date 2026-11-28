package com.scramble.launcher.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        AppEntity::class,
        PlacementEntity::class,
        GateLogEntity::class,
        LastReasonEntity::class,
        NotificationMetadataEntity::class,
        CooldownEntity::class,
        SessionSeedEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class ScrambleDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao
    abstract fun placementDao(): PlacementDao
    abstract fun gateLogDao(): GateLogDao
    abstract fun lastReasonDao(): LastReasonDao
    abstract fun notificationMetadataDao(): NotificationMetadataDao
    abstract fun cooldownDao(): CooldownDao
    abstract fun sessionSeedDao(): SessionSeedDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """CREATE TABLE IF NOT EXISTS apps_new (
                        packageName TEXT NOT NULL,
                        isWorkProfile INTEGER NOT NULL,
                        label TEXT NOT NULL,
                        iconResource TEXT,
                        componentName TEXT,
                        frictionDial INTEGER NOT NULL,
                        lastUpdated INTEGER NOT NULL,
                        PRIMARY KEY(packageName, isWorkProfile)
                    )""".trimIndent()
                )
                database.execSQL(
                    """INSERT OR IGNORE INTO apps_new
                        (packageName, isWorkProfile, label, iconResource, componentName, frictionDial, lastUpdated)
                        SELECT packageName, isWorkProfile, label, iconResource, componentName, frictionDial, lastUpdated
                        FROM apps""".trimIndent()
                )
                database.execSQL("DROP TABLE apps")
                database.execSQL("ALTER TABLE apps_new RENAME TO apps")
            }
        }

        @Volatile private var INSTANCE: ScrambleDatabase? = null

        fun getInstance(context: Context): ScrambleDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ScrambleDatabase::class.java,
                    "scramble_database"
                ).addMigrations(MIGRATION_1_2).build()
                INSTANCE = instance
                instance
            }
        }
    }
}

class Converters {
    @androidx.room.TypeConverter
    fun fromIntList(list: List<Int>?): String? = list?.joinToString(",")

    @androidx.room.TypeConverter
    fun toIntList(data: String?): List<Int>? = data?.split(",")?.map { it.toInt() }

    @androidx.room.TypeConverter
    fun fromStringList(list: List<String>?): String? = list?.joinToString(",")

    @androidx.room.TypeConverter
    fun toStringList(data: String?): List<String>? = data?.split(",")
}
