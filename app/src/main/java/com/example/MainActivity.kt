package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.di.AppContainer
import com.example.ui.screens.CameraScanScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.GuideScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.theme.ProofdokuTheme
import com.example.ui.viewmodel.GameViewModel
import com.example.ui.viewmodel.LibraryViewModel
import com.example.ui.viewmodel.ScanViewModel

const val ROUTE_LIBRARY = "library"
const val ROUTE_GUIDE = "guide"
const val ROUTE_SCAN = "scan"
const val ROUTE_GAME = "game/{puzzleId}"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            ProofdokuTheme {
                val appContainer = remember { AppContainer(applicationContext) }
                val navController = rememberNavController()

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_LIBRARY
                ) {
                    composable(ROUTE_LIBRARY) {
                        val libraryVm: LibraryViewModel = viewModel(
                            factory = LibraryViewModel.factory(
                                repository = appContainer.repository,
                                clingoService = appContainer.clingoService,
                                soundEngine = appContainer.soundEngine
                            )
                        )
                        val uiState by libraryVm.uiState.collectAsStateWithLifecycle()
                        val soundEnabled by libraryVm.soundEnabled.collectAsStateWithLifecycle()

                        LibraryScreen(
                            uiState = uiState,
                            soundEnabled = soundEnabled,
                            onToggleSound = libraryVm::onToggleSound,
                            onSelectFilter = libraryVm::selectFilter,
                            onOpenPuzzle = { id ->
                                navController.navigate("game/$id")
                            },
                            onOpenScanner = {
                                navController.navigate(ROUTE_SCAN)
                            },
                            onOpenGuide = {
                                navController.navigate(ROUTE_GUIDE)
                            },
                            onImportPuzzle = libraryVm::importCustomPuzzle,
                            onClearImportError = libraryVm::clearImportError,
                            onDeleteCustomPuzzle = libraryVm::deleteCustomPuzzle,
                            onConsumeImportedNav = libraryVm::consumeImportedNavigation
                        )
                    }

                    composable(ROUTE_SCAN) {
                        val scanVm: ScanViewModel = viewModel(
                            factory = ScanViewModel.factory(
                                repository = appContainer.repository,
                                clingoService = appContainer.clingoService,
                                soundEngine = appContainer.soundEngine
                            )
                        )
                        val uiState by scanVm.uiState.collectAsStateWithLifecycle()

                        CameraScanScreen(
                            uiState = uiState,
                            onNavigateBack = { navController.popBackStack() },
                            onJpegCaptured = scanVm::onJpegCaptured,
                            onImageUriPicked = scanVm::onImageUriPicked,
                            onSelectReviewCell = scanVm::onSelectReviewCell,
                            onSetCellDigit = scanVm::onSetCellDigit,
                            onUpdateTitle = scanVm::onUpdateTitle,
                            onRetake = scanVm::onRetake,
                            onValidateAndImport = scanVm::onValidateAndImport,
                            onClearError = scanVm::onClearError,
                            onOpenPuzzle = { id ->
                                navController.navigate("game/$id") {
                                    popUpTo(ROUTE_SCAN) { inclusive = true }
                                }
                            },
                            onConsumeImportedNav = scanVm::onConsumeImportedNav
                        )
                    }

                    composable(ROUTE_GUIDE) {
                        GuideScreen(
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = ROUTE_GAME,
                        arguments = listOf(navArgument("puzzleId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val puzzleId = backStackEntry.arguments?.getString("puzzleId") ?: "tutorial_1"
                        val gameVm: GameViewModel = viewModel(
                            key = puzzleId,
                            factory = GameViewModel.factory(
                                puzzleId = puzzleId,
                                repository = appContainer.repository,
                                clingoService = appContainer.clingoService,
                                soundEngine = appContainer.soundEngine
                            )
                        )
                        val uiState by gameVm.uiState.collectAsStateWithLifecycle()
                        val soundEnabled by gameVm.soundEnabled.collectAsStateWithLifecycle()

                        GameScreen(
                            uiState = uiState,
                            soundEnabled = soundEnabled,
                            onToggleSound = gameVm::onToggleSound,
                            onNavigateBack = { navController.popBackStack() },
                            onCellTap = gameVm::onCellTapped,
                            onCommitProof = gameVm::onCommitProof,
                            onReturnToStrategy = gameVm::onReturnToStrategy,
                            onClearEvidence = gameVm::onClearEvidence,
                            onRequestHint = gameVm::onRequestHint,
                            onUndo = gameVm::onUndoLastStep,
                            onReset = gameVm::onResetPuzzle,
                            onInspectStep = gameVm::onInspectStep
                        )
                    }
                }
            }
        }
    }
}
