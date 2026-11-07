package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PdfBookEntity::class,
        HabitEntity::class,
        MicroTaskEntity::class,
        ProofLogEntity::class,
        ViolationEntity::class,
        DailyTelemetryEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class CoraminDatabase : RoomDatabase() {
    abstract fun coraminDao(): CoraminDao

    companion object {
        @Volatile
        private var INSTANCE: CoraminDatabase? = null

        fun getInstance(context: Context): CoraminDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CoraminDatabase::class.java,
                    "coramin_hardcore_os.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
