package com.example.plantpal.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [Plant::class, CareLog::class], version = 3, exportSchema = false)
@TypeConverters(Converters::class)
abstract class PlantDatabase : RoomDatabase() {

    abstract fun plantDao(): PlantDao
    abstract fun careLogDao(): CareLogDao

    companion object {
        private const val DATABASE_NAME = "plantpal.db"

        /** Sprint 2: adds the care_logs table. Existing plants are kept. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `care_logs` (" +
                            "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "`plantId` INTEGER NOT NULL, " +
                            "`type` TEXT NOT NULL, " +
                            "`date` INTEGER NOT NULL, " +
                            "FOREIGN KEY(`plantId`) REFERENCES `plants`(`id`) " +
                            "ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_care_logs_plantId` ON `care_logs` (`plantId`)"
                )
            }
        }

        /** Sprint 3: fertilizing interval (30 days for old plants) and photo path. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `plants` ADD COLUMN `fertilizingIntervalDays` INTEGER NOT NULL DEFAULT 30"
                )
                db.execSQL("ALTER TABLE `plants` ADD COLUMN `photoPath` TEXT")
            }
        }

        @Volatile
        private var instance: PlantDatabase? = null

        fun getInstance(context: Context): PlantDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PlantDatabase::class.java,
                    DATABASE_NAME
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
    }
}