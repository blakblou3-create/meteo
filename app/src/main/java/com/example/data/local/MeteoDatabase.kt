package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SavedSpotEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class MeteoDatabase : RoomDatabase() {
    abstract fun savedSpotDao(): SavedSpotDao

    companion object {
        @Volatile
        private var INSTANCE: MeteoDatabase? = null

        fun getInstance(context: Context): MeteoDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MeteoDatabase::class.java,
                    "meteovent.db",
                ).build().also { INSTANCE = it }
            }
    }
}
