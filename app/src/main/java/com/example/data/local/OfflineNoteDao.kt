package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface OfflineNoteDao {
    @Query("SELECT * FROM offline_notes ORDER BY downloadedAtMillis DESC")
    fun observeAll(): Flow<List<OfflineNoteEntity>>

    @Query("SELECT * FROM offline_notes WHERE noteId = :noteId LIMIT 1")
    suspend fun getById(noteId: String): OfflineNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: OfflineNoteEntity)

    @Query("DELETE FROM offline_notes WHERE noteId = :noteId")
    suspend fun deleteById(noteId: String)
}
