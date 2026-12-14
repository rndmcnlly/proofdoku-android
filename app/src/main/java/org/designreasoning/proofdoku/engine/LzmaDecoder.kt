package org.designreasoning.proofdoku.engine

import java.io.ByteArrayOutputStream
import java.io.InputStream

/**
 * Pure-Kotlin, zero-dependency LZMA1 (7-Zip FORMAT_ALONE / .lzma) decoder.
 * Implements the standard public-domain LZMA1 specification so large WebAssembly
 * assets (clingo.wasm, clingo.js) can ship with ~75% compression inside the APK.
 */
object LzmaDecoder {

    private const val PROB_INIT: Short = 1024
    private const val NUM_STATES = 12
    private const val NUM_POS_STATES_MAX = 16
    private const val NUM_LEN_TO_POS_STATES = 4
    private const val END_OF_STREAM_DIST = 0xFFFFFFFFL

    fun decode(input: InputStream): ByteArray {
        val data = input.readBytes()
        return decode(data)
    }

    fun decode(compressed: ByteArray): ByteArray {
        require(compressed.size >= 13) { "LZMA stream too short (${compressed.size} bytes)" }

        val props = compressed[0].toInt() and 0xFF
        require(props < 9 * 5 * 5) { "Invalid LZMA properties byte: $props" }
        val lc = props % 9
        val rem = props / 9
        val lp = rem % 5
        val pb = rem / 5

        val dictSizeRaw =
            ((compressed[1].toLong() and 0xFF)) or
                ((compressed[2].toLong() and 0xFF) shl 8) or
                ((compressed[3].toLong() and 0xFF) shl 16) or
                ((compressed[4].toLong() and 0xFF) shl 24)
        val dictSize = dictSizeRaw.coerceAtLeast(4096L).toInt()

        var uncompressedSize = 0L
        for (i in 0 until 8) {
            uncompressedSize = uncompressedSize or ((compressed[5 + i].toLong() and 0xFF) shl (8 * i))
        }
        val knownSize = uncompressedSize >= 0L
        require(!knownSize || uncompressedSize <= 64L * 1024L * 1024L) {
            "Unreasonable LZMA uncompressed size: $uncompressedSize"
        }

        val rangeDecoder = RangeDecoder(compressed, offset = 13)
        val posStateMask = (1 shl pb) - 1
        val literalPosMask = (1 shl lp) - 1

        val isMatch = initProbs(NUM_STATES shl 4)
        val isRep = initProbs(NUM_STATES)
        val isRepG0 = initProbs(NUM_STATES)
        val isRepG1 = initProbs(NUM_STATES)
        val isRepG2 = initProbs(NUM_STATES)
        val isRep0Long = initProbs(NUM_STATES shl 4)

        val posSlotDecoders = Array(NUM_LEN_TO_POS_STATES) { BitTreeDecoder(6) }
        val posDecoders = initProbs(114)
        val posAlignDecoder = BitTreeDecoder(4)
        val lenDecoder = LenDecoder()
        val repLenDecoder = LenDecoder()

        val numLiteralStates = 1 shl (lc + lp)
        val literalProbs = Array(numLiteralStates) { initProbs(0x300) }

        val outBuf = if (knownSize) ByteArray(uncompressedSize.toInt()) else null
        val dynamicOut = if (!knownSize) ByteArrayOutputStream(65536) else null
        val ringBuf = if (!knownSize) ByteArray(dictSize) else null

        var outPos = 0
        var ringPos = 0
        var state = 0
        var rep0 = 0
        var rep1 = 0
        var rep2 = 0
        var rep3 = 0

        fun getPrevByte(dist: Int): Int {
            return if (outBuf != null) {
                val idx = outPos - dist - 1
                if (idx >= 0) outBuf[idx].toInt() and 0xFF else 0
            } else {
                var idx = ringPos - dist - 1
                if (idx < 0) idx += dictSize
                ringBuf!![idx].toInt() and 0xFF
            }
        }

        fun emitByte(b: Int) {
            val byteVal = b.toByte()
            if (outBuf != null) {
                outBuf[outPos++] = byteVal
            } else {
                ringBuf!![ringPos++] = byteVal
                if (ringPos == dictSize) ringPos = 0
                dynamicOut!!.write(b and 0xFF)
                outPos++
            }
        }

        while (!knownSize || outPos < uncompressedSize) {
            val posState = outPos and posStateMask
            if (rangeDecoder.decodeBit(isMatch, (state shl 4) + posState) == 0) {
                // Literal byte
                val prevByte = if (outPos == 0) 0 else getPrevByte(0)
                val litIdx = ((outPos and literalPosMask) shl lc) + (prevByte ushr (8 - lc))
                val probs = literalProbs[litIdx]

                var symbol = 1
                if (state >= 7) {
                    var matchByte = getPrevByte(rep0)
                    do {
                        val matchBit = (matchByte ushr 7) and 1
                        matchByte = matchByte shl 1
                        val bit = rangeDecoder.decodeBit(probs, ((1 + matchBit) shl 8) + symbol)
                        symbol = (symbol shl 1) or bit
                        if (matchBit != bit) {
                            while (symbol < 0x100) {
                                symbol = (symbol shl 1) or rangeDecoder.decodeBit(probs, symbol)
                            }
                            break
                        }
                    } while (symbol < 0x100)
                } else {
                    do {
                        symbol = (symbol shl 1) or rangeDecoder.decodeBit(probs, symbol)
                    } while (symbol < 0x100)
                }

                emitByte(symbol and 0xFF)
                state = if (state < 4) 0 else if (state < 10) state - 3 else state - 6
            } else {
                var len: Int
                if (rangeDecoder.decodeBit(isRep, state) == 1) {
                    len = 0
                    if (rangeDecoder.decodeBit(isRepG0, state) == 0) {
                        if (rangeDecoder.decodeBit(isRep0Long, (state shl 4) + posState) == 0) {
                            state = if (state < 7) 9 else 11
                            len = 1
                        }
                    } else {
                        val dist: Int
                        if (rangeDecoder.decodeBit(isRepG1, state) == 0) {
                            dist = rep1
                        } else {
                            if (rangeDecoder.decodeBit(isRepG2, state) == 0) {
                                dist = rep2
                            } else {
                                dist = rep3
                                rep3 = rep2
                            }
                            rep2 = rep1
                        }
                        rep1 = rep0
                        rep0 = dist
                    }
                    if (len == 0) {
                        len = repLenDecoder.decode(rangeDecoder, posState) + 2
                        state = if (state < 7) 8 else 11
                    }
                } else {
                    rep3 = rep2
                    rep2 = rep1
                    rep1 = rep0
                    len = 2 + lenDecoder.decode(rangeDecoder, posState)
                    state = if (state < 7) 7 else 10

                    val lenState = (len - 2).coerceAtMost(NUM_LEN_TO_POS_STATES - 1)
                    val posSlot = posSlotDecoders[lenState].decode(rangeDecoder)
                    if (posSlot >= 4) {
                        val numDirectBits = (posSlot ushr 1) - 1
                        var distLong = ((2 or (posSlot and 1)).toLong()) shl numDirectBits
                        if (posSlot < 14) {
                            distLong += reverseDecode(
                                rangeDecoder,
                                posDecoders,
                                distLong.toInt() - posSlot - 1,
                                numDirectBits
                            ).toLong()
                        } else {
                            distLong += rangeDecoder.decodeDirectBits(numDirectBits - 4).toLong() shl 4
                            distLong += posAlignDecoder.reverseDecode(rangeDecoder).toLong()
                            if (distLong == END_OF_STREAM_DIST) {
                                break
                            }
                        }
                        rep0 = distLong.toInt()
                    } else {
                        rep0 = posSlot
                    }
                }

                // Copy match
                if (outBuf != null) {
                    val end = (outPos + len).coerceAtMost(outBuf.size)
                    val dist = rep0 + 1
                    while (outPos < end) {
                        outBuf[outPos] = outBuf[outPos - dist]
                        outPos++
                    }
                } else {
                    repeat(len) {
                        emitByte(getPrevByte(rep0))
                    }
                }
            }
        }

        return outBuf ?: dynamicOut!!.toByteArray()
    }

    private fun initProbs(size: Int): ShortArray = ShortArray(size) { PROB_INIT }

    private fun reverseDecode(
        rangeDecoder: RangeDecoder,
        probs: ShortArray,
        startIndex: Int,
        numBitLevels: Int
    ): Int {
        var m = 1
        var symbol = 0
        for (bitIndex in 0 until numBitLevels) {
            val bit = rangeDecoder.decodeBit(probs, startIndex + m)
            m = (m shl 1) or bit
            symbol = symbol or (bit shl bitIndex)
        }
        return symbol
    }

    private class RangeDecoder(
        private val data: ByteArray,
        offset: Int
    ) {
        private var pos = offset
        private var range: Long = 0xFFFFFFFFL
        private var code: Long = 0L

        init {
            // Skip initial 0 byte and load 4 big-endian code bytes
            pos++
            repeat(4) {
                code = ((code shl 8) or nextByte()) and 0xFFFFFFFFL
            }
        }

        private fun nextByte(): Long {
            return if (pos < data.size) (data[pos++].toLong() and 0xFFL) else 0L
        }

        private fun normalize() {
            if (range < 0x01000000L) {
                range = (range shl 8) and 0xFFFFFFFFL
                code = ((code shl 8) or nextByte()) and 0xFFFFFFFFL
            }
        }

        fun decodeBit(probs: ShortArray, index: Int): Int {
            val prob = probs[index].toInt()
            val bound = (range ushr 11) * prob
            return if (code < bound) {
                range = bound
                probs[index] = (prob + ((2048 - prob) ushr 5)).toShort()
                normalize()
                0
            } else {
                range -= bound
                code -= bound
                probs[index] = (prob - (prob ushr 5)).toShort()
                normalize()
                1
            }
        }

        fun decodeDirectBits(numTotalBits: Int): Int {
            var result = 0
            repeat(numTotalBits) {
                range = range ushr 1
                if (code >= range) {
                    code -= range
                    result = (result shl 1) or 1
                } else {
                    result = result shl 1
                }
                normalize()
            }
            return result
        }
    }

    private class BitTreeDecoder(private val numBitLevels: Int) {
        private val probs = initProbs(1 shl numBitLevels)

        fun decode(rangeDecoder: RangeDecoder): Int {
            var m = 1
            repeat(numBitLevels) {
                m = (m shl 1) or rangeDecoder.decodeBit(probs, m)
            }
            return m - (1 shl numBitLevels)
        }

        fun reverseDecode(rangeDecoder: RangeDecoder): Int {
            return reverseDecode(rangeDecoder, probs, 0, numBitLevels)
        }
    }

    private class LenDecoder {
        private val choice = initProbs(2)
        private val lowCoder = Array(NUM_POS_STATES_MAX) { BitTreeDecoder(3) }
        private val midCoder = Array(NUM_POS_STATES_MAX) { BitTreeDecoder(3) }
        private val highCoder = BitTreeDecoder(8)

        fun decode(rangeDecoder: RangeDecoder, posState: Int): Int {
            if (rangeDecoder.decodeBit(choice, 0) == 0) {
                return lowCoder[posState].decode(rangeDecoder)
            }
            if (rangeDecoder.decodeBit(choice, 1) == 0) {
                return 8 + midCoder[posState].decode(rangeDecoder)
            }
            return 16 + highCoder.decode(rangeDecoder)
        }
    }
}
