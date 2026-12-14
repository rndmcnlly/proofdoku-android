package org.designreasoning.proofdoku

import org.designreasoning.proofdoku.engine.LzmaDecoder
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

class LzmaDecoderTest {

    @Test
    fun `decompresses clingo wasm lzma asset bit-for-bit`() {
        val lzmaFile = File("src/main/assets/clingo/clingo.wasm.lzma")
        assertTrue("Expected clingo.wasm.lzma asset to exist", lzmaFile.exists())

        val startNs = System.nanoTime()
        val decoded = LzmaDecoder.decode(lzmaFile.readBytes())
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0

        assertEquals(2_847_711, decoded.size)
        // Verify exact WASM magic bytes (\0asm\1\0\0\0) and SHA-256 prefix
        assertArrayEquals(
            byteArrayOf(0x00, 0x61, 0x73, 0x6D, 0x01, 0x00, 0x00, 0x00),
            decoded.copyOfRange(0, 8)
        )
        val sha256 = sha256Hex(decoded)
        assertTrue(
            "Expected exact SHA-256 prefix 39835a3275de8d80, got $sha256",
            sha256.startsWith("39835a3275de8d80")
        )
        println("LzmaDecoder clingo.wasm.lzma (${lzmaFile.length()} -> ${decoded.size} bytes) in ${"%.1f".format(elapsedMs)} ms")
    }

    @Test
    fun `decompresses clingo js lzma asset bit-for-bit`() {
        val lzmaFile = File("src/main/assets/clingo/clingo.js.lzma")
        assertTrue("Expected clingo.js.lzma asset to exist", lzmaFile.exists())

        val decoded = LzmaDecoder.decode(lzmaFile.readBytes())
        assertEquals(95_806, decoded.size)
        val sha256 = sha256Hex(decoded)
        assertTrue(
            "Expected exact SHA-256 prefix 11b3f04550561cd5, got $sha256",
            sha256.startsWith("11b3f04550561cd5")
        )
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}
