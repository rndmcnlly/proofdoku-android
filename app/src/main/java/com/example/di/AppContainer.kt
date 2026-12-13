package com.example.di

import android.content.Context
import com.example.audio.ProofSoundEngine
import com.example.data.ProofdokuDatabase
import com.example.data.PuzzleRepository
import com.example.engine.AspSolver
import com.example.engine.ClingoProofService
import com.example.engine.ClingoWebViewAspSolver
import com.example.ui.viewmodel.TacticsLabPreferences
import com.example.ui.viewmodel.TutorialPreferences

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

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
