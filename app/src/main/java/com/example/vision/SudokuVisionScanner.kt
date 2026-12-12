package com.example.vision

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.media.ExifInterface
import android.net.Uri
import java.io.ByteArrayInputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class ScanResult(
    val digits: List<Int>,
    val confidences: List<Float>,
    val croppedBoard: Bitmap,
    val detectedCluesCount: Int,
    val gridAutoSnapped: Boolean
)

/**
 * Ultra-lightweight, zero-dependency on-device Sudoku grid detector & digit recognizer.
 * Combines integral-image adaptive thresholding, 4-corner perspective dewarping via Skia Matrix,
 * border-clearing connected components, Euler hole analysis, and multi-font cosine correlation.
 */
object SudokuVisionScanner {

    private const val WORK_DIM = 420
    private const val BOARD_DIM = 324 // 9 * 36 px
    private const val CELL_DIM = 36
    private const val GLYPH_DIM = 20

    private data class DigitTemplate(
        val digit: Int,
        val blurredVec: FloatArray,
        val holes: Int,
        val aspect: Float
    )

    @Volatile
    private var cachedTemplates: List<DigitTemplate>? = null

    fun decodeRotatedJpeg(jpegBytes: ByteArray, maxDim: Int = 1080): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size, opts)
        val sample = computeInSampleSize(opts.outWidth, opts.outHeight, maxDim)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val raw = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size, decodeOpts) ?: return null
        val rotation = runCatching {
            val exif = ExifInterface(ByteArrayInputStream(jpegBytes))
            exifOrientationToDegrees(
                exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            )
        }.getOrDefault(0f)
        return rotateIfNeeded(raw, rotation)
    }

    fun decodeSampledUri(context: Context, uri: Uri, maxDim: Int = 1080): Bitmap? {
        val resolver = context.contentResolver
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        if (opts.outWidth <= 0 || opts.outHeight <= 0) return null

        val sample = computeInSampleSize(opts.outWidth, opts.outHeight, maxDim)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val raw = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return null

        val rotation = runCatching {
            resolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                exifOrientationToDegrees(
                    exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                )
            } ?: 0f
        }.getOrDefault(0f)

        return rotateIfNeeded(raw, rotation)
    }

    fun scanBitmap(source: Bitmap, normalizedRoi: RectF? = null): ScanResult {
        val roiBitmap = cropNormalizedRoi(source, normalizedRoi)
        val (warpedBoard, snapped) = localizeAndWarpBoard(roiBitmap)
        if (roiBitmap !== source && roiBitmap !== warpedBoard) {
            roiBitmap.recycle()
        }

        val gray = toGrayscale(warpedBoard, BOARD_DIM, BOARD_DIM)
        val binary = adaptiveThreshold(gray, BOARD_DIM, BOARD_DIM, radius = 12, bias = 11)
        val templates = getOrCreateTemplates()

        val digits = MutableList(81) { 0 }
        val confidences = MutableList(81) { 1f }

        for (r in 0 until 9) {
            for (c in 0 until 9) {
                val cellIndex = r * 9 + c
                val prediction = classifyCell(binary, BOARD_DIM, r, c, templates)
                digits[cellIndex] = prediction.first
                confidences[cellIndex] = prediction.second
            }
        }

        return ScanResult(
            digits = digits,
            confidences = confidences,
            croppedBoard = warpedBoard,
            detectedCluesCount = digits.count { it in 1..9 },
            gridAutoSnapped = snapped
        )
    }

    private fun cropNormalizedRoi(source: Bitmap, roi: RectF?): Bitmap {
        if (roi == null) return source
        val left = (roi.left.coerceIn(0f, 0.95f) * source.width).toInt()
        val top = (roi.top.coerceIn(0f, 0.95f) * source.height).toInt()
        val right = (roi.right.coerceIn(0.05f, 1f) * source.width).toInt()
        val bottom = (roi.bottom.coerceIn(0.05f, 1f) * source.height).toInt()
        val w = (right - left).coerceAtLeast(32)
        val h = (bottom - top).coerceAtLeast(32)
        return Bitmap.createBitmap(source, left, top, min(w, source.width - left), min(h, source.height - top))
    }

    private fun localizeAndWarpBoard(roiBitmap: Bitmap): Pair<Bitmap, Boolean> {
        val w = WORK_DIM
        val h = ((roiBitmap.height.toFloat() / roiBitmap.width.coerceAtLeast(1)) * w)
            .toInt()
            .coerceIn(180, 640)
        val scaled = Bitmap.createScaledBitmap(roiBitmap, w, h, true)
        val gray = toGrayscale(scaled, w, h)
        if (scaled !== roiBitmap) scaled.recycle()

        val bin = adaptiveThreshold(gray, w, h, radius = 14, bias = 12)
        val quad = findLargestGridQuad(bin, w, h)

        val output = Bitmap.createBitmap(BOARD_DIM, BOARD_DIM, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        if (quad != null) {
            val scaleX = roiBitmap.width.toFloat() / w.toFloat()
            val scaleY = roiBitmap.height.toFloat() / h.toFloat()
            val srcPts = floatArrayOf(
                quad[0] * scaleX, quad[1] * scaleY, // TL
                quad[2] * scaleX, quad[3] * scaleY, // TR
                quad[4] * scaleX, quad[5] * scaleY, // BR
                quad[6] * scaleX, quad[7] * scaleY  // BL
            )
            val dstPts = floatArrayOf(
                0f, 0f,
                BOARD_DIM.toFloat(), 0f,
                BOARD_DIM.toFloat(), BOARD_DIM.toFloat(),
                0f, BOARD_DIM.toFloat()
            )
            val matrix = Matrix()
            if (matrix.setPolyToPoly(srcPts, 0, dstPts, 0, 4)) {
                canvas.drawBitmap(roiBitmap, matrix, paint)
                return output to true
            }
        }

        // Fallback: center-square crop of ROI
        val side = min(roiBitmap.width, roiBitmap.height)
        val sx = (roiBitmap.width - side) / 2
        val sy = (roiBitmap.height - side) / 2
        val srcRect = android.graphics.Rect(sx, sy, sx + side, sy + side)
        val dstRect = android.graphics.Rect(0, 0, BOARD_DIM, BOARD_DIM)
        canvas.drawBitmap(roiBitmap, srcRect, dstRect, paint)
        return output to false
    }

    /**
     * Finds the largest connected dark component resembling a 9x9 grid border and returns its
     * 4 extreme corners [tlX, tlY, trX, trY, brX, brY, blX, blY], or null if no clear grid border.
     */
    private fun findLargestGridQuad(bin: BooleanArray, w: Int, h: Int): FloatArray? {
        val visited = BooleanArray(w * h)
        val queue = IntArray(w * h)
        var bestCount = 0
        var bestQuad: FloatArray? = null
        val minArea = (w * h) * 0.14f

        for (startY in 2 until h - 2) {
            val rowOff = startY * w
            for (startX in 2 until w - 2) {
                val startIdx = rowOff + startX
                if (!bin[startIdx] || visited[startIdx]) continue

                var head = 0
                var tail = 0
                queue[tail++] = startIdx
                visited[startIdx] = true

                var minX = startX
                var maxX = startX
                var minY = startY
                var maxY = startY

                var minSum = startX + startY
                var maxSum = startX + startY
                var minDiff = startX - startY
                var maxDiff = startX - startY

                var tlX = startX.toFloat(); var tlY = startY.toFloat()
                var brX = startX.toFloat(); var brY = startY.toFloat()
                var blX = startX.toFloat(); var blY = startY.toFloat()
                var trX = startX.toFloat(); var trY = startY.toFloat()

                while (head < tail) {
                    val idx = queue[head++]
                    val y = idx / w
                    val x = idx - y * w

                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y

                    val sum = x + y
                    val diff = x - y
                    if (sum < minSum) { minSum = sum; tlX = x.toFloat(); tlY = y.toFloat() }
                    if (sum > maxSum) { maxSum = sum; brX = x.toFloat(); brY = y.toFloat() }
                    if (diff < minDiff) { minDiff = diff; blX = x.toFloat(); blY = y.toFloat() }
                    if (diff > maxDiff) { maxDiff = diff; trX = x.toFloat(); trY = y.toFloat() }

                    // 8-neighbors to bridge thin or anti-aliased grid strokes
                    for (dy in -1..1) {
                        val ny = y + dy
                        if (ny < 0 || ny >= h) continue
                        for (dx in -1..1) {
                            if (dx == 0 && dy == 0) continue
                            val nx = x + dx
                            if (nx < 0 || nx >= w) continue
                            val nIdx = ny * w + nx
                            if (bin[nIdx] && !visited[nIdx]) {
                                visited[nIdx] = true
                                queue[tail++] = nIdx
                            }
                        }
                    }
                }

                val boxW = maxX - minX + 1
                val boxH = maxY - minY + 1
                val boxArea = boxW * boxH
                if (boxArea >= minArea && tail > bestCount && boxW > w * 0.35f && boxH > h * 0.35f) {
                    val aspect = boxW.toFloat() / boxH.coerceAtLeast(1).toFloat()
                    if (aspect in 0.65f..1.55f) {
                        // Validate corner ordering roughly forms a square-ish quad
                        val topW = hypotDist(tlX, tlY, trX, trY)
                        val botW = hypotDist(blX, blY, brX, brY)
                        val leftH = hypotDist(tlX, tlY, blX, blY)
                        val rightH = hypotDist(trX, trY, brX, brY)
                        val minEdge = min(min(topW, botW), min(leftH, rightH))
                        if (minEdge > min(w, h) * 0.28f) {
                            bestCount = tail
                            bestQuad = floatArrayOf(tlX, tlY, trX, trY, brX, brY, blX, blY)
                        }
                    }
                }
            }
        }
        return bestQuad
    }

    private fun hypotDist(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        return sqrt(dx * dx + dy * dy)
    }

    private fun classifyCell(
        boardBin: BooleanArray,
        stride: Int,
        row: Int,
        col: Int,
        templates: List<DigitTemplate>
    ): Pair<Int, Float> {
        val startX = col * CELL_DIM
        val startY = row * CELL_DIM
        val cell = BooleanArray(CELL_DIM * CELL_DIM)

        for (y in 0 until CELL_DIM) {
            val srcOff = (startY + y) * stride + startX
            val dstOff = y * CELL_DIM
            for (x in 0 until CELL_DIM) {
                cell[dstOff + x] = boardBin[srcOff + x]
            }
        }

        // Clear any grid line components anchored within the outer 3px frame
        clearBorderComponents(cell, CELL_DIM, borderMargin = 3)

        // Find central foreground ink components inside [4..CELL_DIM-5]
        val visited = BooleanArray(CELL_DIM * CELL_DIM)
        val queue = IntArray(CELL_DIM * CELL_DIM)
        val keptPixels = BooleanArray(CELL_DIM * CELL_DIM)

        var minX = CELL_DIM
        var maxX = -1
        var minY = CELL_DIM
        var maxY = -1
        var totalInk = 0

        for (y in 4 until CELL_DIM - 4) {
            for (x in 4 until CELL_DIM - 4) {
                val idx = y * CELL_DIM + x
                if (!cell[idx] || visited[idx]) continue

                var head = 0
                var tail = 0
                queue[tail++] = idx
                visited[idx] = true

                var cMinX = x; var cMaxX = x
                var cMinY = y; var cMaxY = y
                while (head < tail) {
                    val cur = queue[head++]
                    val cy = cur / CELL_DIM
                    val cx = cur - cy * CELL_DIM
                    if (cx < cMinX) cMinX = cx
                    if (cx > cMaxX) cMaxX = cx
                    if (cy < cMinY) cMinY = cy
                    if (cy > cMaxY) cMaxY = cy

                    for (dy in -1..1) {
                        val ny = cy + dy
                        if (ny < 2 || ny >= CELL_DIM - 2) continue
                        for (dx in -1..1) {
                            val nx = cx + dx
                            if (nx < 2 || nx >= CELL_DIM - 2) continue
                            val nIdx = ny * CELL_DIM + nx
                            if (cell[nIdx] && !visited[nIdx]) {
                                visited[nIdx] = true
                                queue[tail++] = nIdx
                            }
                        }
                    }
                }

                // Filter speckles and extreme edge noise
                val compH = cMaxY - cMinY + 1
                val compW = cMaxX - cMinX + 1
                if (tail >= 10 && (compH >= 6 || compW >= 6)) {
                    for (i in 0 until tail) {
                        keptPixels[queue[i]] = true
                    }
                    totalInk += tail
                    if (cMinX < minX) minX = cMinX
                    if (cMaxX > maxX) maxX = cMaxX
                    if (cMinY < minY) minY = cMinY
                    if (cMaxY > maxY) maxY = cMaxY
                }
            }
        }

        val bboxH = maxY - minY + 1
        val bboxW = maxX - minX + 1
        if (totalInk < 16 || bboxH < 8 || bboxW < 2 || maxX < minX) {
            return 0 to 1f
        }

        val glyph = normalizeToGlyph(keptPixels, CELL_DIM, minX, minY, bboxW, bboxH)
        val blurred = blurAndNormalize(glyph, GLYPH_DIM)
        val holes = countEnclosedHoles(glyph, GLYPH_DIM)
        val aspect = bboxW.toFloat() / bboxH.toFloat()

        val bestByDigit = FloatArray(10) { -1f }
        for (tpl in templates) {
            var score = dot(blurred, tpl.blurredVec)
            // Soft topological priors so loops and slim '1' glyphs separate cleanly
            if (holes == tpl.holes) {
                score += 0.08f
            } else if (abs(holes - tpl.holes) >= 2) {
                score -= 0.14f
            } else {
                score -= 0.05f
            }
            if (tpl.digit == 1 && aspect < 0.45f) score += 0.07f
            if (tpl.digit != 1 && aspect < 0.36f) score -= 0.12f

            if (score > bestByDigit[tpl.digit]) {
                bestByDigit[tpl.digit] = score
            }
        }

        var bestDigit = 1
        var bestScore = -2f
        var secondScore = -2f
        for (d in 1..9) {
            val s = bestByDigit[d]
            if (s > bestScore) {
                secondScore = bestScore
                bestScore = s
                bestDigit = d
            } else if (s > secondScore) {
                secondScore = s
            }
        }

        val margin = (bestScore - secondScore).coerceIn(0f, 0.3f) / 0.3f
        val conf = ((bestScore.coerceIn(0f, 1f) * 0.7f) + (margin * 0.3f)).coerceIn(0.15f, 0.99f)
        return bestDigit to conf
    }

    private fun clearBorderComponents(cell: BooleanArray, dim: Int, borderMargin: Int) {
        val queue = IntArray(dim * dim)
        var head = 0
        var tail = 0

        for (y in 0 until dim) {
            for (x in 0 until dim) {
                if (x < borderMargin || x >= dim - borderMargin || y < borderMargin || y >= dim - borderMargin) {
                    val idx = y * dim + x
                    if (cell[idx]) {
                        cell[idx] = false
                        queue[tail++] = idx
                    }
                }
            }
        }

        while (head < tail) {
            val cur = queue[head++]
            val cy = cur / dim
            val cx = cur - cy * dim
            if (cx > 0 && cell[cur - 1]) { cell[cur - 1] = false; queue[tail++] = cur - 1 }
            if (cx + 1 < dim && cell[cur + 1]) { cell[cur + 1] = false; queue[tail++] = cur + 1 }
            if (cy > 0 && cell[cur - dim]) { cell[cur - dim] = false; queue[tail++] = cur - dim }
            if (cy + 1 < dim && cell[cur + dim]) { cell[cur + dim] = false; queue[tail++] = cur + dim }
        }
    }

    private fun normalizeToGlyph(
        mask: BooleanArray,
        stride: Int,
        minX: Int,
        minY: Int,
        boxW: Int,
        boxH: Int
    ): FloatArray {
        val out = FloatArray(GLYPH_DIM * GLYPH_DIM)
        val targetSpan = (GLYPH_DIM - 4).toFloat() // 16x16 active zone inside 2px border
        val scale = targetSpan / max(boxW, boxH).toFloat()
        val scaledW = boxW * scale
        val scaledH = boxH * scale
        val offX = (GLYPH_DIM - scaledW) * 0.5f
        val offY = (GLYPH_DIM - scaledH) * 0.5f

        for (gy in 0 until GLYPH_DIM) {
            val srcY = ((gy + 0.5f - offY) / scale).toInt()
            if (srcY < 0 || srcY >= boxH) continue
            for (gx in 0 until GLYPH_DIM) {
                val srcX = ((gx + 0.5f - offX) / scale).toInt()
                if (srcX < 0 || srcX >= boxW) continue
                if (mask[(minY + srcY) * stride + (minX + srcX)]) {
                    out[gy * GLYPH_DIM + gx] = 1f
                }
            }
        }
        return out
    }

    private fun blurAndNormalize(glyph: FloatArray, dim: Int): FloatArray {
        val blurred = FloatArray(dim * dim)
        for (y in 0 until dim) {
            for (x in 0 until dim) {
                var sum = 0f
                var weight = 0f
                for (dy in -1..1) {
                    val ny = y + dy
                    if (ny !in 0 until dim) continue
                    for (dx in -1..1) {
                        val nx = x + dx
                        if (nx !in 0 until dim) continue
                        val k = if (dx == 0 && dy == 0) 4f else if (dx == 0 || dy == 0) 2f else 1f
                        sum += glyph[ny * dim + nx] * k
                        weight += k
                    }
                }
                blurred[y * dim + x] = sum / weight
            }
        }
        var norm = 0f
        for (v in blurred) norm += v * v
        norm = sqrt(norm).coerceAtLeast(1e-5f)
        for (i in blurred.indices) blurred[i] /= norm
        return blurred
    }

    private fun countEnclosedHoles(glyph: FloatArray, dim: Int): Int {
        // Any background pixel (0f) not reachable from the 2px exterior border is an enclosed hole
        val visited = BooleanArray(dim * dim)
        val queue = IntArray(dim * dim)
        var head = 0
        var tail = 0

        fun tryPushOutside(x: Int, y: Int) {
            val idx = y * dim + x
            if (!visited[idx] && glyph[idx] < 0.5f) {
                visited[idx] = true
                queue[tail++] = idx
            }
        }

        for (i in 0 until dim) {
            tryPushOutside(i, 0)
            tryPushOutside(i, dim - 1)
            tryPushOutside(0, i)
            tryPushOutside(dim - 1, i)
        }
        while (head < tail) {
            val cur = queue[head++]
            val cy = cur / dim
            val cx = cur - cy * dim
            if (cx > 0) tryPushOutside(cx - 1, cy)
            if (cx + 1 < dim) tryPushOutside(cx + 1, cy)
            if (cy > 0) tryPushOutside(cx, cy - 1)
            if (cy + 1 < dim) tryPushOutside(cx, cy + 1)
        }

        var holes = 0
        for (y in 1 until dim - 1) {
            for (x in 1 until dim - 1) {
                val start = y * dim + x
                if (visited[start] || glyph[start] >= 0.5f) continue
                head = 0
                tail = 0
                visited[start] = true
                queue[tail++] = start
                while (head < tail) {
                    val cur = queue[head++]
                    val cy = cur / dim
                    val cx = cur - cy * dim
                    if (cx > 0 && !visited[cur - 1] && glyph[cur - 1] < 0.5f) {
                        visited[cur - 1] = true; queue[tail++] = cur - 1
                    }
                    if (cx + 1 < dim && !visited[cur + 1] && glyph[cur + 1] < 0.5f) {
                        visited[cur + 1] = true; queue[tail++] = cur + 1
                    }
                    if (cy > 0 && !visited[cur - dim] && glyph[cur - dim] < 0.5f) {
                        visited[cur - dim] = true; queue[tail++] = cur - dim
                    }
                    if (cy + 1 < dim && !visited[cur + dim] && glyph[cur + dim] < 0.5f) {
                        visited[cur + dim] = true; queue[tail++] = cur + dim
                    }
                }
                if (tail >= 3) holes++
            }
        }
        return holes
    }

    private fun dot(a: FloatArray, b: FloatArray): Float {
        var s = 0f
        for (i in a.indices) s += a[i] * b[i]
        return s
    }

    private fun getOrCreateTemplates(): List<DigitTemplate> {
        cachedTemplates?.let { return it }
        val fonts = listOf(
            Typeface.SANS_SERIF,
            Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD),
            Typeface.SERIF,
            Typeface.create(Typeface.SERIF, Typeface.BOLD),
            Typeface.MONOSPACE,
            Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        )
        val templates = ArrayList<DigitTemplate>(fonts.size * 9)
        val bmp = Bitmap.createBitmap(CELL_DIM, CELL_DIM, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textAlign = Paint.Align.CENTER
            textSize = 26f
        }

        for (tf in fonts) {
            paint.typeface = tf
            val fm = paint.fontMetrics
            val baseline = (CELL_DIM * 0.5f) - (fm.ascent + fm.descent) * 0.5f
            for (d in 1..9) {
                canvas.drawColor(Color.WHITE)
                canvas.drawText(d.toString(), CELL_DIM * 0.5f, baseline, paint)

                val gray = toGrayscale(bmp, CELL_DIM, CELL_DIM)
                val mask = BooleanArray(CELL_DIM * CELL_DIM) { gray[it] < 160 }
                var minX = CELL_DIM; var maxX = -1; var minY = CELL_DIM; var maxY = -1
                for (y in 0 until CELL_DIM) {
                    for (x in 0 until CELL_DIM) {
                        if (mask[y * CELL_DIM + x]) {
                            if (x < minX) minX = x; if (x > maxX) maxX = x
                            if (y < minY) minY = y; if (y > maxY) maxY = y
                        }
                    }
                }
                val bw = (maxX - minX + 1).coerceAtLeast(1)
                val bh = (maxY - minY + 1).coerceAtLeast(1)
                val glyph = normalizeToGlyph(mask, CELL_DIM, minX, minY, bw, bh)
                templates += DigitTemplate(
                    digit = d,
                    blurredVec = blurAndNormalize(glyph, GLYPH_DIM),
                    holes = countEnclosedHoles(glyph, GLYPH_DIM),
                    aspect = bw.toFloat() / bh.toFloat()
                )
            }
        }
        bmp.recycle()
        cachedTemplates = templates
        return templates
    }

    private fun toGrayscale(bmp: Bitmap, w: Int, h: Int): IntArray {
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)
        val gray = IntArray(w * h)
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            gray[i] = (r * 77 + g * 150 + b * 29) shr 8
        }
        return gray
    }

    private fun adaptiveThreshold(gray: IntArray, w: Int, h: Int, radius: Int, bias: Int): BooleanArray {
        val integral = LongArray((w + 1) * (h + 1))
        val iw = w + 1
        for (y in 1..h) {
            var rowSum = 0L
            val srcOff = (y - 1) * w
            val dstOff = y * iw
            val prevOff = (y - 1) * iw
            for (x in 1..w) {
                rowSum += gray[srcOff + x - 1]
                integral[dstOff + x] = integral[prevOff + x] + rowSum
            }
        }
        val out = BooleanArray(w * h)
        for (y in 0 until h) {
            val y1 = max(0, y - radius)
            val y2 = min(h - 1, y + radius)
            for (x in 0 until w) {
                val x1 = max(0, x - radius)
                val x2 = min(w - 1, x + radius)
                val count = (x2 - x1 + 1) * (y2 - y1 + 1)
                val sum = integral[(y2 + 1) * iw + (x2 + 1)] -
                    integral[y1 * iw + (x2 + 1)] -
                    integral[(y2 + 1) * iw + x1] +
                    integral[y1 * iw + x1]
                val localMean = (sum / count).toInt()
                out[y * w + x] = gray[y * w + x] < localMean - bias
            }
        }
        return out
    }

    private fun computeInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        while (max(width / inSampleSize, height / inSampleSize) > maxDim * 2) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    private fun exifOrientationToDegrees(orientation: Int): Float = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }

    private fun rotateIfNeeded(bitmap: Bitmap, degrees: Float): Bitmap {
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated !== bitmap) bitmap.recycle()
        return rotated
    }
}
