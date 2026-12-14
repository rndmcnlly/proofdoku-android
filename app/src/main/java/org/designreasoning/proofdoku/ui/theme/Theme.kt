package org.designreasoning.proofdoku.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class ProofBoardPalette(
    val boardSurface: Color,
    val givenCellBg: Color,
    val emptyCellBg: Color,
    val cageBorder: Color,
    val cellBorder: Color,
    val givenDigit: Color,
    val provedDigit: Color,
    val evidenceBg: Color,
    val evidenceDigit: Color,
    val conclusionBorder: Color,
    val provenBg: Color,
    val provenBorder: Color,
    val optimalBg: Color,
    val optimalBorder: Color,
    val hintBg: Color,
    val hintBorder: Color,
    val emerald: Color,
    val emeraldContainer: Color,
    val amber: Color,
    val amberContainer: Color,
    val ambiguityTints: List<Color>
)

private val LightBoardPalette = ProofBoardPalette(
    boardSurface = CrispIvory,
    givenCellBg = Color(0xFFF5F2EA),
    emptyCellBg = CrispIvory,
    cageBorder = InkSlate,
    cellBorder = SubtleRuleLine,
    givenDigit = InkSlate,
    provedDigit = CobaltBlue,
    evidenceBg = InkSlate,
    evidenceDigit = CrispIvory,
    conclusionBorder = CobaltBlue,
    provenBg = ProofEmeraldContainer,
    provenBorder = ProofEmerald,
    optimalBg = Color(0xFFD1FAE5),
    optimalBorder = Color(0xFF047857),
    hintBg = DeductionAmberContainer,
    hintBorder = DeductionAmber,
    emerald = ProofEmerald,
    emeraldContainer = ProofEmeraldContainer,
    amber = DeductionAmber,
    amberContainer = DeductionAmberContainer,
    // Index 0..9 -> ambiguity 0..9 (1 = deepest focus, 9 = lightest)
    ambiguityTints = listOf(
        ContradictionContainer,
        Color(0xFF2257D6).copy(alpha = 0.34f),
        Color(0xFF2257D6).copy(alpha = 0.27f),
        Color(0xFF2257D6).copy(alpha = 0.22f),
        Color(0xFF2257D6).copy(alpha = 0.17f),
        Color(0xFF2257D6).copy(alpha = 0.13f),
        Color(0xFF2257D6).copy(alpha = 0.09f),
        Color(0xFF2257D6).copy(alpha = 0.06f),
        Color(0xFF2257D6).copy(alpha = 0.03f),
        CrispIvory
    )
)

private val DarkBoardPalette = ProofBoardPalette(
    boardSurface = ElevatedObsidian,
    givenCellBg = CharcoalCard,
    emptyCellBg = ElevatedObsidian,
    cageBorder = SoftChalk,
    cellBorder = DarkRuleLine,
    givenDigit = SoftChalk,
    provedDigit = LuminousCobalt,
    evidenceBg = LuminousCobalt,
    evidenceDigit = MidnightBoard,
    conclusionBorder = LuminousCobalt,
    provenBg = DarkEmeraldContainer,
    provenBorder = LuminousEmerald,
    optimalBg = Color(0xFF114D36),
    optimalBorder = LuminousEmerald,
    hintBg = DarkAmberContainer,
    hintBorder = LuminousAmber,
    emerald = LuminousEmerald,
    emeraldContainer = DarkEmeraldContainer,
    amber = LuminousAmber,
    amberContainer = DarkAmberContainer,
    ambiguityTints = listOf(
        DarkErrorContainer,
        Color(0xFF6B9BFF).copy(alpha = 0.38f),
        Color(0xFF6B9BFF).copy(alpha = 0.31f),
        Color(0xFF6B9BFF).copy(alpha = 0.25f),
        Color(0xFF6B9BFF).copy(alpha = 0.20f),
        Color(0xFF6B9BFF).copy(alpha = 0.15f),
        Color(0xFF6B9BFF).copy(alpha = 0.11f),
        Color(0xFF6B9BFF).copy(alpha = 0.07f),
        Color(0xFF6B9BFF).copy(alpha = 0.04f),
        ElevatedObsidian
    )
)

val LocalProofPalette = staticCompositionLocalOf { LightBoardPalette }

private val LightColorScheme = lightColorScheme(
    primary = CobaltBlue,
    onPrimary = Color.White,
    primaryContainer = CobaltContainer,
    onPrimaryContainer = OnCobaltContainer,
    secondary = ProofEmerald,
    onSecondary = Color.White,
    secondaryContainer = ProofEmeraldContainer,
    onSecondaryContainer = OnProofEmeraldContainer,
    tertiary = DeductionAmber,
    onTertiary = Color.White,
    tertiaryContainer = DeductionAmberContainer,
    onTertiaryContainer = OnDeductionAmberContainer,
    background = ArchivalPaper,
    onBackground = InkSlate,
    surface = CrispIvory,
    onSurface = InkSlate,
    surfaceVariant = SoftParchment,
    onSurfaceVariant = MutedGraphite,
    outline = SubtleRuleLine,
    error = ContradictionCrimson,
    errorContainer = ContradictionContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = LuminousCobalt,
    onPrimary = MidnightBoard,
    primaryContainer = DarkCobaltContainer,
    onPrimaryContainer = OnDarkCobaltContainer,
    secondary = LuminousEmerald,
    onSecondary = MidnightBoard,
    secondaryContainer = DarkEmeraldContainer,
    onSecondaryContainer = OnDarkEmeraldContainer,
    tertiary = LuminousAmber,
    onTertiary = MidnightBoard,
    tertiaryContainer = DarkAmberContainer,
    onTertiaryContainer = OnDarkAmberContainer,
    background = MidnightBoard,
    onBackground = SoftChalk,
    surface = ElevatedObsidian,
    onSurface = SoftChalk,
    surfaceVariant = CharcoalCard,
    onSurfaceVariant = ChalkSecondary,
    outline = DarkRuleLine,
    error = CoralError,
    errorContainer = DarkErrorContainer
)

val ProofdokuShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun ProofdokuTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val boardPalette = if (darkTheme) DarkBoardPalette else LightBoardPalette

    CompositionLocalProvider(LocalProofPalette provides boardPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ProofdokuTypography,
            shapes = ProofdokuShapes,
            content = content
        )
    }
}
