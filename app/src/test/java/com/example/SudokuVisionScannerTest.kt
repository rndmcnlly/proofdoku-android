package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import com.example.engine.PuzzleCatalog
import com.example.vision.SudokuVisionScanner
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class SudokuVisionScannerTest {

    @Test
    fun `scans rendered sudoku grid with high accuracy`() {
        val puzzle = PuzzleCatalog.byId("easy_1")!!
        val bmp = renderSyntheticSudoku(puzzle.givens, imgSize = 600, boardLeft = 60f, boardSize = 480f)

        val result = SudokuVisionScanner.scanBitmap(bmp)
        bmp.recycle()

        val exactMatches = puzzle.givens.indices.count { i ->
            result.digits[i] == puzzle.givens[i]
        }
        assertTrue(
            "Expected grid border snap to succeed",
            result.gridAutoSnapped
        )
        assertTrue(
            "Expected at least 77/81 exact cell matches, got $exactMatches/81: ${result.digits}",
            exactMatches >= 77
        )
    }

    private fun renderSyntheticSudoku(
        givens: List<Int>,
        imgSize: Int,
        boardLeft: Float,
        boardSize: Float
    ): Bitmap {
        val bmp = Bitmap.createBitmap(imgSize, imgSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(245, 242, 234))

        val boardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawRect(boardLeft, boardLeft, boardLeft + boardSize, boardLeft + boardSize, boardPaint)

        val cell = boardSize / 9f
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
        }

        for (i in 0..9) {
            linePaint.strokeWidth = if (i % 3 == 0) 5f else 2f
            val pos = boardLeft + i * cell
            canvas.drawLine(pos, boardLeft, pos, boardLeft + boardSize, linePaint)
            canvas.drawLine(boardLeft, pos, boardLeft + boardSize, pos, linePaint)
        }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 22, 30)
            textAlign = Paint.Align.CENTER
            textSize = cell * 0.64f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val fm = textPaint.fontMetrics
        val yAdjust = -(fm.ascent + fm.descent) * 0.5f

        for (r in 0..8) {
            for (c in 0..8) {
                val v = givens[r * 9 + c]
                if (v in 1..9) {
                    val cx = boardLeft + (c + 0.5f) * cell
                    val cy = boardLeft + (r + 0.5f) * cell + yAdjust
                    canvas.drawText(v.toString(), cx, cy, textPaint)
                }
            }
        }
        return bmp
    }
}
