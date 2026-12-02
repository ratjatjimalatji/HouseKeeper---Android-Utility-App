package de.yanneckreiss.mlkittutorial.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import de.yanneckreiss.mlkittutorial.entry.data.local.EntryDao
import de.yanneckreiss.mlkittutorial.topup.data.TopUp
import de.yanneckreiss.mlkittutorial.topup.data.TopUpDao

@Database(entities = [Entry::class, TopUp::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun entryDao(): EntryDao
    abstract fun topUpDao(): TopUpDao

    companion object {
        const val NAME = "task_database"

        /** v2 adds `top_ups` (progress 2.9). Readings are untouched. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(CREATE_TOP_UPS)
            }
        }

        /** Must match what Room generates for [TopUp], or Room rejects the migrated schema. */
        internal const val CREATE_TOP_UPS =
            "CREATE TABLE IF NOT EXISTS `top_ups` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`timestamp` INTEGER NOT NULL, " +
                "`date` TEXT NOT NULL, " +
                "`units_kwh` REAL NOT NULL, " +
                "`amount_rand` REAL)"

        /**
         * The one way to open the database (app and workers). No destructive fallback: a missing
         * migration must fail loudly rather than silently delete the household's readings.
         */
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, NAME)
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
