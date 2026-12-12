package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.RectF
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.ProofSoundEngine
import com.example.data.PuzzleRepository
import com.example.data.SavedPuzzleState
import com.example.engine.ClingoProofService
import com.example.engine.PuzzleDifficulty
import com.example.engine.PuzzleValidationResult
import com.example.vision.SudokuVisionScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class ScanStage {
    VIEWFINDER,
    REVIEW
}

data class ScanUiState(
    val stage: ScanStage = ScanStage.VIEWFINDER,
    val isProcessingImage: Boolean = false,
    val isValidatingWithClingo: Boolean = false,
    val scannedDigits: List<Int> = List(81) { 0 },
    val confidences: List<Float> = List(81) { 1f },
    val croppedBoard: Bitmap? = null,
    val gridAutoSnapped: Boolean = false,
    val selectedCell: Int? = null,
    val puzzleTitle: String = "Scanned Board",
    val errorMessage: String? = null,
    val importedPuzzleIdToOpen: String? = null
) {
    val detectedCluesCount: Int get() = scannedDigits.count { it in 1..9 }
}

class ScanViewModel(
    private val repository: PuzzleRepository,
    private val clingoService: ClingoProofService,
    private val soundEngine: ProofSoundEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScanUiState())
    val uiState: StateFlow<ScanUiState> = _uiState.asStateFlow()

    fun onJpegCaptured(jpegBytes: ByteArray, normalizedRoi: RectF?) {
        if (_uiState.value.isProcessingImage) return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingImage = true, errorMessage = null) }
            val result = withContext(Dispatchers.Default) {
                val bmp = SudokuVisionScanner.decodeRotatedJpeg(jpegBytes) ?: return@withContext null
                try {
                    SudokuVisionScanner.scanBitmap(bmp, normalizedRoi)
                } finally {
                    if (!bmp.isRecycled) bmp.recycle()
                }
            }
            if (result == null) {
                _uiState.update {
                    it.copy(
                        isProcessingImage = false,
                        errorMessage = "Could not decode captured photo. Please try again."
                    )
                }
            } else {
                soundEngine.playSelectTarget()
                _uiState.update {
                    it.copy(
                        stage = ScanStage.REVIEW,
                        isProcessingImage = false,
                        scannedDigits = result.digits,
                        confidences = result.confidences,
                        croppedBoard = result.croppedBoard,
                        gridAutoSnapped = result.gridAutoSnapped,
                        selectedCell = null,
                        errorMessage = null
                    )
                }
            }
        }
    }

    fun onImageUriPicked(context: Context, uri: Uri) {
        if (_uiState.value.isProcessingImage) return
        val appContext = context.applicationContext
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingImage = true, errorMessage = null) }
            val result = withContext(Dispatchers.Default) {
                val bmp = SudokuVisionScanner.decodeSampledUri(appContext, uri) ?: return@withContext null
                try {
                    SudokuVisionScanner.scanBitmap(bmp, normalizedRoi = null)
                } finally {
                    if (!bmp.isRecycled) bmp.recycle()
                }
            }
            if (result == null) {
                _uiState.update {
                    it.copy(
                        isProcessingImage = false,
                        errorMessage = "Could not read selected image."
                    )
                }
            } else {
                soundEngine.playSelectTarget()
                _uiState.update {
                    it.copy(
                        stage = ScanStage.REVIEW,
                        isProcessingImage = false,
                        scannedDigits = result.digits,
                        confidences = result.confidences,
                        croppedBoard = result.croppedBoard,
                        gridAutoSnapped = result.gridAutoSnapped,
                        selectedCell = null,
                        errorMessage = null
                    )
                }
            }
        }
    }

    fun onSelectReviewCell(index: Int) {
        _uiState.update {
            it.copy(
                selectedCell = if (it.selectedCell == index) null else index,
                errorMessage = null
            )
        }
    }

    fun onSetCellDigit(digit: Int) {
        val state = _uiState.value
        val idx = state.selectedCell ?: return
        val updated = state.scannedDigits.toMutableList().apply { this[idx] = digit.coerceIn(0, 9) }
        val updatedConf = state.confidences.toMutableList().apply { this[idx] = 1f }
        _uiState.update {
            it.copy(
                scannedDigits = updated,
                confidences = updatedConf,
                errorMessage = null
            )
        }
    }

    fun onUpdateTitle(title: String) {
        _uiState.update { it.copy(puzzleTitle = title) }
    }

    fun onRetake() {
        _uiState.update {
            it.copy(
                stage = ScanStage.VIEWFINDER,
                selectedCell = null,
                errorMessage = null
            )
        }
    }

    fun onClearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun onConsumeImportedNav() {
        _uiState.update { it.copy(importedPuzzleIdToOpen = null) }
    }

    fun onValidateAndImport() {
        val state = _uiState.value
        if (state.isValidatingWithClingo) return
        if (state.detectedCluesCount < 17) {
            _uiState.update {
                it.copy(
                    errorMessage = "Only ${state.detectedCluesCount} clues detected (minimum 17 needed for a unique Sudoku). Tap cells to adjust."
                )
            }
            return
        }

        val title = state.puzzleTitle.trim().ifBlank { "Scanned Board" }
        viewModelScope.launch {
            _uiState.update { it.copy(isValidatingWithClingo = true, errorMessage = null) }
            when (val validation = clingoService.solveAndValidatePuzzle(state.scannedDigits)) {
                is PuzzleValidationResult.ValidUnique -> {
                    val customId = "scan_${UUID.randomUUID().toString().take(8)}"
                    repository.saveProgress(
                        SavedPuzzleState(
                            puzzleId = customId,
                            title = title,
                            difficulty = PuzzleDifficulty.CUSTOM,
                            givens = state.scannedDigits,
                            known = state.scannedDigits,
                            solved = validation.solution,
                            totalEvidence = 0,
                            totalPar = 0,
                            steps = emptyList(),
                            elapsedSeconds = 0,
                            hintsUsed = 0,
                            completed = false,
                            isCustom = true,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                    soundEngine.playCommitProof(isOptimalPar = true)
                    _uiState.update {
                        it.copy(
                            isValidatingWithClingo = false,
                            importedPuzzleIdToOpen = customId
                        )
                    }
                }
                is PuzzleValidationResult.MultipleSolutions -> {
                    _uiState.update {
                        it.copy(
                            isValidatingWithClingo = false,
                            errorMessage = "Clingo 6 found multiple solutions — check if any printed clue was missed."
                        )
                    }
                }
                is PuzzleValidationResult.Invalid -> {
                    _uiState.update {
                        it.copy(
                            isValidatingWithClingo = false,
                            errorMessage = validation.message
                        )
                    }
                }
            }
        }
    }

    companion object {
        fun factory(
            repository: PuzzleRepository,
            clingoService: ClingoProofService,
            soundEngine: ProofSoundEngine
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ScanViewModel(repository, clingoService, soundEngine) as T
            }
        }
    }
}
