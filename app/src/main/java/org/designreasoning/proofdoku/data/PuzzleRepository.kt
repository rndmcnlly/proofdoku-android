package org.designreasoning.proofdoku.data

import org.designreasoning.proofdoku.engine.ProvedStepRecord
import org.designreasoning.proofdoku.engine.PuzzleCatalog
import org.designreasoning.proofdoku.engine.PuzzleDefinition
import org.designreasoning.proofdoku.engine.PuzzleDifficulty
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
            toCustomDefinition(entity)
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
        return toCustomDefinition(saved)
    }

    private fun toCustomDefinition(entity: PuzzleProgressEntity): PuzzleDefinition {
        val givens = parseCsv(entity.givensCsv)
        val blanks = givens.count { it == 0 }
        val origin = if (entity.puzzleId.startsWith("remix_")) {
            val sourceId = entity.puzzleId.removePrefix("remix_").substringBefore("__")
            PuzzleCatalog.byId(sourceId)
        } else null
        return PuzzleDefinition(
            id = entity.puzzleId,
            title = entity.title,
            subtitle = if (origin != null) {
                "Symmetry Remix of ${origin.title} · Same uniqueness, Par & Witness geometry."
            } else {
                "Composed puzzle · $blanks blanks"
            },
            difficulty = runCatching { PuzzleDifficulty.valueOf(entity.difficultyName) }
                .getOrDefault(PuzzleDifficulty.CUSTOM),
            givens = givens,
            openingPar = origin?.openingPar,
            peakPar = origin?.peakPar,
            featuredPattern = origin?.featuredPattern,
            isRemixed = origin != null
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
