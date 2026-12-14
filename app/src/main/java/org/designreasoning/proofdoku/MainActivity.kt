package org.designreasoning.proofdoku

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
import org.designreasoning.proofdoku.di.AppContainer
import org.designreasoning.proofdoku.engine.ProofPatternClass
import org.designreasoning.proofdoku.ui.screens.EngineMonographScreen
import org.designreasoning.proofdoku.ui.screens.GameScreen
import org.designreasoning.proofdoku.ui.screens.GuideScreen
import org.designreasoning.proofdoku.ui.screens.LibraryScreen
import org.designreasoning.proofdoku.ui.screens.MonographScreen
import org.designreasoning.proofdoku.ui.screens.PuzzleComposerScreen
import org.designreasoning.proofdoku.ui.screens.TacticsLabScreen
import org.designreasoning.proofdoku.ui.screens.TutorialScreen
import org.designreasoning.proofdoku.ui.theme.ProofdokuTheme
import org.designreasoning.proofdoku.ui.viewmodel.EngineMonographViewModel
import org.designreasoning.proofdoku.ui.viewmodel.GameViewModel
import org.designreasoning.proofdoku.ui.viewmodel.LibraryViewModel
import org.designreasoning.proofdoku.ui.viewmodel.MonographViewModel
import org.designreasoning.proofdoku.ui.viewmodel.PuzzleComposerViewModel
import org.designreasoning.proofdoku.ui.viewmodel.TacticsLabViewModel
import org.designreasoning.proofdoku.ui.viewmodel.TutorialViewModel

const val ROUTE_LIBRARY = "library"
const val ROUTE_TUTORIAL = "tutorial"
const val ROUTE_TACTICS_LAB = "tactics_lab"
const val ROUTE_MONOGRAPH = "monograph"
const val ROUTE_ENGINE_MONOGRAPH = "engine_monograph"
const val ROUTE_GUIDE = "guide"
const val ROUTE_COMPOSER = "composer"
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
                        val tutorialCompleted by appContainer.tutorialPrefs.completed.collectAsStateWithLifecycle()
                        val labMastered by appContainer.tacticsLabPrefs.mastered.collectAsStateWithLifecycle()
                        val puzzleDiscovered = remember(uiState.progressById) {
                            buildSet {
                                for (saved in uiState.progressById.values) {
                                    for (step in saved.steps) {
                                        ProofPatternClass.entries
                                            .firstOrNull { step.patternName.startsWith(it.displayName) }
                                            ?.let { add(it) }
                                    }
                                }
                            }
                        }
                        val labDiscoveredCount = (puzzleDiscovered + labMastered.keys).size

                        LibraryScreen(
                            uiState = uiState,
                            soundEnabled = soundEnabled,
                            tutorialCompleted = tutorialCompleted,
                            labDiscoveredCount = labDiscoveredCount,
                            onToggleSound = libraryVm::onToggleSound,
                            onSelectFilter = libraryVm::selectFilter,
                            onOpenPuzzle = { id ->
                                navController.navigate("game/$id")
                            },
                            onOpenTutorial = {
                                navController.navigate(ROUTE_TUTORIAL)
                            },
                            onOpenTacticsLab = {
                                navController.navigate(ROUTE_TACTICS_LAB)
                            },
                            onOpenMonograph = {
                                navController.navigate(ROUTE_MONOGRAPH)
                            },
                            onOpenEngineMonograph = {
                                navController.navigate(ROUTE_ENGINE_MONOGRAPH)
                            },
                            onOpenComposer = {
                                navController.navigate(ROUTE_COMPOSER)
                            },
                            onOpenGuide = {
                                navController.navigate(ROUTE_GUIDE)
                            },
                            onImportPuzzle = libraryVm::importCustomPuzzle,
                            onClearImportError = libraryVm::clearImportError,
                            onDeleteCustomPuzzle = libraryVm::deleteCustomPuzzle,
                            onRemixPuzzle = libraryVm::remixPuzzle,
                            onConsumeImportedNav = libraryVm::consumeImportedNavigation
                        )
                    }

                    composable(ROUTE_TACTICS_LAB) {
                        val labVm: TacticsLabViewModel = viewModel(
                            factory = TacticsLabViewModel.factory(
                                repository = appContainer.repository,
                                clingoService = appContainer.clingoService,
                                soundEngine = appContainer.soundEngine,
                                labPrefs = appContainer.tacticsLabPrefs
                            )
                        )
                        val uiState by labVm.uiState.collectAsStateWithLifecycle()

                        TacticsLabScreen(
                            uiState = uiState,
                            onNavigateBack = { navController.popBackStack() },
                            onSelectTier = labVm::selectTierFilter,
                            onOpenDrill = labVm::openDrill,
                            onCloseDrill = labVm::closeDrill,
                            onOpenNextDrill = labVm::openNextDrill,
                            onToggleLocusOverlay = labVm::toggleLocusOverlay,
                            onRotate90 = labVm::rotateBoard90,
                            onToggleMirror = labVm::toggleMirrorBoard,
                            onShiftDigits = labVm::shiftDigitsPlus1,
                            onResetSymmetry = labVm::resetSymmetry,
                            onCellTap = labVm::onCellTapped,
                            onClearWitnesses = labVm::onClearWitnesses,
                            onAskLocalAi = labVm::onAskLocalAi,
                            onCiteOptimal = labVm::onCiteCanonicalWitnesses,
                            onRecordMastery = labVm::onRecordMastery
                        )
                    }

                    composable(ROUTE_TUTORIAL) {
                        val tutorialVm: TutorialViewModel = viewModel(
                            factory = TutorialViewModel.factory(
                                repository = appContainer.repository,
                                clingoService = appContainer.clingoService,
                                soundEngine = appContainer.soundEngine,
                                tutorialPrefs = appContainer.tutorialPrefs
                            )
                        )
                        val uiState by tutorialVm.uiState.collectAsStateWithLifecycle()

                        TutorialScreen(
                            uiState = uiState,
                            onNavigateBack = { navController.popBackStack() },
                            onSelectStage = tutorialVm::selectStage,
                            onNextStage = tutorialVm::nextStage,
                            onPreviousStage = tutorialVm::previousStage,
                            onCellTap = tutorialVm::onCellTapped,
                            onCommitProof = tutorialVm::onCommitCurrentProof,
                            onTryDirectPeers = tutorialVm::onTryDirectPeersStage2,
                            onAskLocalAi = tutorialVm::onAskLocalAiStage2,
                            onCiteStage2Witnesses = tutorialVm::onCiteStage2Witnesses,
                            onSelectGeneralizationLens = tutorialVm::selectGeneralizationLens,
                            onVerifyDemoComposition = tutorialVm::onVerifyDemoComposition,
                            onResetDemoComposition = tutorialVm::onResetDemoComposition,
                            onPlayComposedDemoPuzzle = tutorialVm::onPlayComposedDemoPuzzle,
                            onOpenPuzzleComposer = {
                                tutorialVm.onFinishTutorial()
                                navController.navigate(ROUTE_COMPOSER) {
                                    popUpTo(ROUTE_TUTORIAL) { inclusive = true }
                                }
                            },
                            onFinishToLibrary = {
                                tutorialVm.onFinishTutorial()
                                navController.popBackStack(ROUTE_LIBRARY, inclusive = false)
                            },
                            onOpenImportedPuzzle = { id ->
                                navController.navigate("game/$id") {
                                    popUpTo(ROUTE_TUTORIAL) { inclusive = true }
                                }
                            },
                            onConsumeImportedNav = tutorialVm::consumeImportedNavigation
                        )
                    }

                    composable(ROUTE_COMPOSER) {
                        val composerVm: PuzzleComposerViewModel = viewModel(
                            factory = PuzzleComposerViewModel.factory(
                                repository = appContainer.repository,
                                clingoService = appContainer.clingoService,
                                soundEngine = appContainer.soundEngine
                            )
                        )
                        val uiState by composerVm.uiState.collectAsStateWithLifecycle()

                        PuzzleComposerScreen(
                            uiState = uiState,
                            onNavigateBack = { navController.popBackStack() },
                            onUpdateTitle = composerVm::onUpdateTitle,
                            onSelectCell = composerVm::onSelectCell,
                            onToggleAutoAdvance = composerVm::onToggleAutoAdvance,
                            onEnterDigit = composerVm::onEnterDigit,
                            onStepCursor = composerVm::onStepCursor,
                            onClearBoard = composerVm::onClearBoard,
                            onLoadSample = composerVm::onLoadSample,
                            onApplyPastedGrid = composerVm::onApplyPastedGrid,
                            onClearPasteError = composerVm::onClearPasteError,
                            onCheckUniqueness = composerVm::onCheckUniqueness,
                            onValidateAndPlay = composerVm::onValidateAndPlay,
                            onOpenPuzzle = { id ->
                                navController.navigate("game/$id") {
                                    popUpTo(ROUTE_COMPOSER) { inclusive = true }
                                }
                            },
                            onConsumeImportedNav = composerVm::onConsumeImportedNav
                        )
                    }

                    composable(ROUTE_MONOGRAPH) {
                        val monographVm: MonographViewModel = viewModel(
                            factory = MonographViewModel.factory(
                                clingoService = appContainer.clingoService
                            )
                        )
                        val uiState by monographVm.uiState.collectAsStateWithLifecycle()

                        MonographScreen(
                            uiState = uiState,
                            onNavigateBack = { navController.popBackStack() },
                            onOpenChapter = monographVm::openChapter,
                            onCloseChapter = monographVm::closeChapterToToc,
                            onNextChapter = monographVm::openNextChapter,
                            onPreviousChapter = monographVm::openPreviousChapter,
                            onSelectPlate = monographVm::selectPlate,
                            onTogglePlateWitness = monographVm::togglePlateWitness,
                            onRestorePlateWitnesses = monographVm::restoreAllPlateWitnesses,
                            onSelectOrbitTheorem = monographVm::selectOrbitTheorem,
                            onSelectHorizonPoint = monographVm::selectHorizonPoint,
                            onSelectBenchmark = monographVm::selectBenchmark,
                            onOpenTacticsLab = {
                                navController.navigate(ROUTE_TACTICS_LAB)
                            },
                            onPlayPuzzle = { id ->
                                navController.navigate("game/$id")
                            }
                        )
                    }

                    composable(ROUTE_ENGINE_MONOGRAPH) {
                        val engineVm: EngineMonographViewModel = viewModel(
                            factory = EngineMonographViewModel.factory(
                                clingoService = appContainer.clingoService
                            )
                        )
                        val uiState by engineVm.uiState.collectAsStateWithLifecycle()
                        val liveEvalOutput = remember(
                            uiState.selectedExtractedFnIndex,
                            uiState.workbenchTheoremCell,
                            uiState.workbenchWitnessCell,
                            uiState.workbenchChirality
                        ) {
                            engineVm.evaluateLiveExtractedKernel(uiState)
                        }

                        EngineMonographScreen(
                            uiState = uiState,
                            liveLeanEvalOutput = liveEvalOutput,
                            onNavigateBack = { navController.popBackStack() },
                            onOpenChapter = engineVm::openChapter,
                            onCloseChapter = engineVm::closeChapterToToc,
                            onNextChapter = engineVm::openNextChapter,
                            onPreviousChapter = engineVm::openPreviousChapter,
                            onSelectPipelineStage = engineVm::selectPipelineStage,
                            onSelectMrvMode = engineVm::selectMrvMode,
                            onSelectMrvCell = engineVm::selectMrvCell,
                            onRetryClingoMrv = engineVm::runLiveBraveMrv,
                            onSelectSaturationStep = engineVm::selectSaturationStep,
                            onSelectSessionIndex = engineVm::selectSessionIndex,
                            onSelectDetectorStage = engineVm::selectDetectorStage,
                            onSelectExtractedFn = engineVm::selectExtractedFn,
                            onSelectExtractionTab = engineVm::selectExtractionTab,
                            onCycleWorkbenchSample = engineVm::cycleWorkbenchSample,
                            onSelectArchitectureLayer = engineVm::selectArchitectureLayer,
                            onOpenProofMonograph = {
                                navController.navigate(ROUTE_MONOGRAPH)
                            },
                            onOpenTacticsLab = {
                                navController.navigate(ROUTE_TACTICS_LAB)
                            }
                        )
                    }

                    composable(ROUTE_GUIDE) {
                        GuideScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onStartTutorial = {
                                navController.navigate(ROUTE_TUTORIAL) {
                                    popUpTo(ROUTE_GUIDE) { inclusive = true }
                                }
                            },
                            onOpenTacticsLab = {
                                navController.navigate(ROUTE_TACTICS_LAB) {
                                    popUpTo(ROUTE_GUIDE) { inclusive = true }
                                }
                            },
                            onOpenMonograph = {
                                navController.navigate(ROUTE_MONOGRAPH) {
                                    popUpTo(ROUTE_GUIDE) { inclusive = true }
                                }
                            },
                            onOpenEngineMonograph = {
                                navController.navigate(ROUTE_ENGINE_MONOGRAPH) {
                                    popUpTo(ROUTE_GUIDE) { inclusive = true }
                                }
                            }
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
