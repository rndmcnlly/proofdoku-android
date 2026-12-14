package org.designreasoning.proofdoku.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "puzzle_progress")
data class PuzzleProgressEntity(
    @PrimaryKey val puzzleId: String,
    val title: String,
    val difficultyName: String,
    val givensCsv: String,
    val knownCsv: String,
    val solvedCsv: String,
    val totalEvidence: Int,
    val totalPar: Int,
    val stepsJson: String,
    val elapsedSeconds: Int,
    val hintsUsed: Int,
    val completed: Boolean,
    val isCustom: Boolean,
    val updatedAt: Long = System.currentTimeMillis()
)
