package org.designreasoning.proofdoku.di

import android.content.Context
import org.designreasoning.proofdoku.audio.ProofSoundEngine
import org.designreasoning.proofdoku.data.ProofdokuDatabase
import org.designreasoning.proofdoku.data.PuzzleRepository
import org.designreasoning.proofdoku.engine.AspSolver
import org.designreasoning.proofdoku.engine.ClingoProofService
import org.designreasoning.proofdoku.engine.ClingoWebViewAspSolver
import org.designreasoning.proofdoku.engine.PuzzleCatalog
import org.designreasoning.proofdoku.ui.viewmodel.TacticsLabPreferences
import org.designreasoning.proofdoku.ui.viewmodel.TutorialPreferences

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    init {
        PuzzleCatalog.loadBundledCorpus(appContext)
    }

    val database: ProofdokuDatabase by lazy {
        ProofdokuDatabase.getInstance(appContext)
    }

    val repository: PuzzleRepository by lazy {
        PuzzleRepository(database.puzzleDao())
    }

    val aspSolver: AspSolver by lazy {
        ClingoWebViewAspSolver(appContext)
    }

    val clingoService: ClingoProofService by lazy {
        ClingoProofService(aspSolver)
    }

    val soundEngine: ProofSoundEngine by lazy {
        ProofSoundEngine(appContext)
    }

    val tutorialPrefs: TutorialPreferences by lazy {
        TutorialPreferences(appContext)
    }

    val tacticsLabPrefs: TacticsLabPreferences by lazy {
        TacticsLabPreferences(appContext)
    }
}
