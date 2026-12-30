package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DraftDao {
    @Query("SELECT * FROM drafts ORDER BY isPinned DESC, updatedAt DESC")
    fun observeAllDrafts(): Flow<List<DraftEntity>>

    @Query("SELECT * FROM drafts WHERE isActive = 1 ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getActiveDraft(): DraftEntity?

    @Query("SELECT * FROM drafts WHERE id = :id LIMIT 1")
    suspend fun getDraftById(id: Long): DraftEntity?

    @Query("UPDATE drafts SET isActive = 0 WHERE isActive = 1")
    suspend fun clearActiveFlags()

    @Query("UPDATE drafts SET isActive = CASE WHEN id = :id THEN 1 ELSE 0 END")
    suspend fun setActiveDraft(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDraft(draft: DraftEntity): Long

    @Update
    suspend fun updateDraft(draft: DraftEntity)

    @Query("UPDATE drafts SET isPinned = :pinned, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean, updatedAt: Long)

    @Query("DELETE FROM drafts WHERE id = :id")
    suspend fun deleteDraftById(id: Long)

    @Query("DELETE FROM drafts WHERE isPinned = 0 AND isActive = 0")
    suspend fun deleteUnpinnedInactiveDrafts()

    @Query("DELETE FROM drafts WHERE isPinned = 0 AND updatedAt < :cutoffMillis")
    suspend fun deleteExpiredUnpinnedDrafts(cutoffMillis: Long)
}
