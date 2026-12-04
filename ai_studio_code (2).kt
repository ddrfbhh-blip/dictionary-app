package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [DictionaryWordEntity::class],
    version = 1,
    exportSchema = false
)
abstract class QamoosDatabase : RoomDatabase() {

    abstract fun dictionaryWordDao(): DictionaryWordDao

    companion object {
        @Volatile
        private var INSTANCE: QamoosDatabase? = null

        fun getInstance(context: Context): QamoosDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    QamoosDatabase::class.java,
                    "qamoos_2000_offline.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}