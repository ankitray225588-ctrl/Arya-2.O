package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [OfflineNoteEntity::class], version = 1, exportSchema = false)
abstract class AryaDatabase : RoomDatabase() {
    abstract fun offlineNoteDao(): OfflineNoteDao

    companion object {
        @Volatile
        private var INSTANCE: AryaDatabase? = null

        fun getInstance(context: Context): AryaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AryaDatabase::class.java,
                    "arya_offline_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
