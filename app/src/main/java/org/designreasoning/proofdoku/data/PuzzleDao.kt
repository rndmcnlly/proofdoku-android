package org.designreasoning.proofdoku.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PuzzleDao {
    @Query("SELECT * FROM puzzle_progress ORDER BY updatedAt DESC")
    fun observeAllProgress(): Flow<List<PuzzleProgressEntity>>

    @Query("SELECT * FROM puzzle_progress WHERE puzzleId = :puzzleId LIMIT 1")
    fun observeProgress(puzzleId: String): Flow<PuzzleProgressEntity?>

    @Query("SELECT * FROM puzzle_progress WHERE puzzleId = :puzzleId LIMIT 1")
    suspend fun getProgressOnce(puzzleId: String): PuzzleProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(entity: PuzzleProgressEntity)

    @Query("DELETE FROM puzzle_progress WHERE puzzleId = :puzzleId")
    suspend fun deleteProgress(puzzleId: String)
}
