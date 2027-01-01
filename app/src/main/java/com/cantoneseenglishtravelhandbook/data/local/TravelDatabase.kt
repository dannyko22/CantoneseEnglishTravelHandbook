package com.cantoneseenglishtravelhandbook.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [TravelPhraseEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class TravelDatabase : RoomDatabase() {

    abstract fun travelPhraseDao(): TravelPhraseDao

    companion object {
        @Volatile
        private var INSTANCE: TravelDatabase? = null

        fun getInstance(context: Context): TravelDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TravelDatabase::class.java,
                    "travel.db",
                )
                    .createFromAsset("travel.db")
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
