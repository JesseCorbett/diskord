package com.jessecorbett.diskord.util

import com.jessecorbett.diskord.api.common.User
import kotlinx.io.readByteArray
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class UtilTest {
    @Test
    fun testTimestampFormatting() {
        val instant = Instant.fromEpochSeconds(1609459200)
        assertEquals("<t:1609459200:R>", instant.toTimestamp(TimestampFormat.RELATIVE))
        assertEquals("<t:1609459200:D>", instant.toTimestamp(TimestampFormat.LONG_DATE))
        assertEquals("<t:1609459200:d>", instant.toTimestamp(TimestampFormat.SHORT_DATE))
    }

    @Test
    fun testColors() {
        assertEquals(0xFF0000, Colors.RED)
        assertEquals(0x00FF00, Colors.LIME)
        assertEquals(0x0000FF, Colors.BLUE)
    }

    @Test
    fun testAvatarUrl() {
        val userWithAvatar = User(
            id = "123456",
            username = "testuser",
            discriminator = "0001",
            avatarHash = "abcdef"
        )
        assertTrue(userWithAvatar.hasCustomAvatar)
        assertEquals("https://cdn.discordapp.com/avatars/123456/abcdef.png", userWithAvatar.pngAvatar())
        assertEquals("https://cdn.discordapp.com/avatars/123456/abcdef.png?size=256", userWithAvatar.pngAvatar(256))
    }

    @Test
    fun testByteArrayToFileData() {
        val bytes = "Diskord Test Content".encodeToByteArray()
        val fileData = bytes.toFileData("test.txt", "text/plain")
        assertEquals("test.txt", fileData.filename)
        assertEquals("text/plain", fileData.contentType)
        val read = fileData.packet.readByteArray()
        assertEquals("Diskord Test Content", read.decodeToString())
    }
}
