package com.jessecorbett.diskord.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class HexDumpTest {

    @Test
    fun testToHexDumpAscii() {
        val input = "Hello, Diskord!".encodeToByteArray()
        val dump = input.toHexDump()

        assertTrue(dump.contains("Hello, Diskord!"))
    }

    @Test
    fun testToHexDumpEmptyThrows() {
        assertFailsWith<IllegalArgumentException> {
            byteArrayOf().toHexDump()
        }
    }

    @Test
    fun testToHexDumpNonPrintable() {
        val input = byteArrayOf(0x00, 0x01, 0x02, 0x1F)
        val dump = input.toHexDump()

        // Non-printable chars should be converted to '.'
        assertTrue(dump.contains("...."))
    }
}
