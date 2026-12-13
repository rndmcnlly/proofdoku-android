package com.example.data

import com.example.engine.ProvedStepRecord
import com.example.engine.PuzzleCatalog
import com.example.engine.PuzzleDefinition
import com.example.engine.PuzzleDifficulty
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

data class SavedPuzzleState(
    val puzzleId: String,
    val title: String,
    val difficulty: PuzzleDifficulty,
    val givens: List<Int>,
    val known: List<Int>,
    val solved: List<Int>,
    val totalEvidence: Int,
    val totalPar: Int,
    val steps: List<ProvedStepRecord>,
    val elapsedSeconds: Int,
    val hintsUsed: Int,
    val completed: Boolean,
    val isCustom: Boolean,
    val updatedAt: Long
) {
    val blanksRemaining: Int get() = known.count { it == 0 }
    val totalBlanks: Int get() = givens.count { it == 0 }
    val parDelta: Int get() = totalEvidence - totalPar
}

class PuzzleRepository(private val dao: PuzzleDao) {

    val allProgress: Flow<Map<String, SavedPuzzleState>> = dao.observeAllProgress().map { list ->
        list.associate { it.puzzleId to it.toDomain() }
    }

    val customPuzzles: Flow<List<PuzzleDefinition>> = dao.observeAllProgress().map { list ->
        list.filter { it.isCustom }.map { entity ->
            PuzzleDefinition(
                id = entity.puzzleId,
                title = entity.title,
                subtitle = "Imported puzzle · ${entity.givensCsv.split(',').count { it == "0" }} blanks",
                difficulty = PuzzleDifficulty.CUSTOM,
                givens = parseCsv(entity.givensCsv)
            )
        }
    }

    suspend fun getProgressOnce(puzzleId: String): SavedPuzzleState? =
        dao.getProgressOnce(puzzleId)?.toDomain()

    suspend fun saveProgress(state: SavedPuzzleState) {
        dao.upsertProgress(state.toEntity())
    }

    suspend fun deleteProgress(puzzleId: String) {
        dao.deleteProgress(puzzleId)
    }

    suspend fun getPuzzleDefinition(puzzleId: String): PuzzleDefinition? {
        PuzzleCatalog.byId(puzzleId)?.let { return it }
        val saved = dao.getProgressOnce(puzzleId) ?: return null
        return PuzzleDefinition(
            id = saved.puzzleId,
            title = saved.title,
            subtitle = "Imported custom puzzle",
            difficulty = runCatching { PuzzleDifficulty.valueOf(saved.difficultyName) }
                .getOrDefault(PuzzleDifficulty.CUSTOM),
            givens = parseCsv(saved.givensCsv)
        )
    }

    private fun PuzzleProgressEntity.toDomain(): SavedPuzzleState = SavedPuzzleState(
        puzzleId = puzzleId,
        title = title,
        difficulty = runCatching { PuzzleDifficulty.valueOf(difficultyName) }
            .getOrDefault(PuzzleDifficulty.EASY),
        givens = parseCsv(givensCsv),
        known = parseCsv(knownCsv),
        solved = parseCsv(solvedCsv),
        totalEvidence = totalEvidence,
        totalPar = totalPar,
        steps = parseSteps(stepsJson),
        elapsedSeconds = elapsedSeconds,
        hintsUsed = hintsUsed,
        completed = completed,
        isCustom = isCustom,
        updatedAt = updatedAt
    )

    private fun SavedPuzzleState.toEntity(): PuzzleProgressEntity = PuzzleProgressEntity(
        puzzleId = puzzleId,
        title = title,
        difficultyName = difficulty.name,
        givensCsv = givens.joinToString(","),
        knownCsv = known.joinToString(","),
        solvedCsv = solved.joinToString(","),
        totalEvidence = totalEvidence,
        totalPar = totalPar,
        stepsJson = encodeSteps(steps),
        elapsedSeconds = elapsedSeconds,
        hintsUsed = hintsUsed,
        completed = completed,
        isCustom = isCustom,
        updatedAt = System.currentTimeMillis()
    )

    private fun parseCsv(csv: String): List<Int> {
        val parts = csv.split(',').mapNotNull { it.trim().toIntOrNull() }
        return if (parts.size == 81) parts else List(81) { 0 }
    }

    private fun encodeSteps(steps: List<ProvedStepRecord>): String {
        val arr = JSONArray()
        for (step in steps) {
            val obj = JSONObject().apply {
                put("stepNumber", step.stepNumber)
                put("cellIndex", step.cellIndex)
                put("digit", step.digit)
                put("evidenceIndices", JSONArray(step.evidenceIndices))
                put("par", step.par)
                put("solveTimeMs", step.solveTimeMs)
                put("aspProgram", step.aspProgram)
                put("patternName", step.patternName)
                put("locusSummary", step.locusSummary)
                put("seatSummary", step.seatSummary)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun parseSteps(json: String): List<ProvedStepRecord> {
        if (json.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val evArr = obj.optJSONArray("evidenceIndices")
                    val evidence = buildList {
                        if (evArr != null) {
                            for (j in 0 until evArr.length()) add(evArr.getInt(j))
                        }
                    }
                    add(
                        ProvedStepRecord(
                            stepNumber = obj.getInt("stepNumber"),
                            cellIndex = obj.getInt("cellIndex"),
                            digit = obj.getInt("digit"),
                            evidenceIndices = evidence,
                            par = obj.getInt("par"),
                            solveTimeMs = obj.optDouble("solveTimeMs", 0.0),
                            aspProgram = obj.optString("aspProgram", ""),
                            patternName = obj.optString("patternName", ""),
                            locusSummary = obj.optString("locusSummary", ""),
                            seatSummary = obj.optString("seatSummary", "")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
