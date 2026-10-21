package com.jessecorbett.diskord.util

import com.jessecorbett.diskord.api.common.Emoji
import com.jessecorbett.diskord.api.common.User
import com.jessecorbett.diskord.api.exceptions.DiscordBadRequestException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class CdnExtensionsTest {

    @Test
    fun testDefaultAvatarPomeloUser() {
        val user = User(
            id = "80351110224678912",
            username = "jesse",
            discriminator = "0",
            avatarHash = null
        )

        val expectedIndex = ((80351110224678912uL shr 22) % 6uL).toString()
        assertEquals("https://cdn.discordapp.com/embed/avatars/$expectedIndex.png", user.pngDefaultAvatar())
    }

    @Test
    fun testDefaultAvatarLegacyUser() {
        val user = User(
            id = "12345",
            username = "jesse",
            discriminator = "1337",
            avatarHash = null
        )

        val expectedIndex = (1337 % 5).toString() // "2"
        assertEquals("https://cdn.discordapp.com/embed/avatars/$expectedIndex.png", user.pngDefaultAvatar())
    }

    @Test
    fun testCustomAvatarFormats() {
        val user = User(
            id = "10001",
            username = "test",
            discriminator = "0",
            avatarHash = "abcdef123456"
        )

        assertEquals("https://cdn.discordapp.com/avatars/10001/abcdef123456.png", user.pngAvatar())
        assertEquals("https://cdn.discordapp.com/avatars/10001/abcdef123456.jpg", user.jpgAvatar())
        assertEquals("https://cdn.discordapp.com/avatars/10001/abcdef123456.webp", user.webpAvatar())
        assertEquals("https://cdn.discordapp.com/avatars/10001/a_abcdef123456.gif", user.gifAvatar())
        assertEquals("https://cdn.discordapp.com/avatars/10001/abcdef123456.png?size=512", user.pngAvatar(512))
    }

    @Test
    fun testSizeValidationMustBePowerOfTwo() {
        val user = User(
            id = "10001",
            username = "test",
            discriminator = "0",
            avatarHash = "hash"
        )

        // Valid sizes
        user.pngAvatar(16)
        user.pngAvatar(128)
        user.pngAvatar(1024)

        // Invalid sizes
        assertFailsWith<DiscordBadRequestException> { user.pngAvatar(0) }
        assertFailsWith<DiscordBadRequestException> { user.pngAvatar(-1) }
        assertFailsWith<DiscordBadRequestException> { user.pngAvatar(33) }
        assertFailsWith<DiscordBadRequestException> { user.pngAvatar(500) }
    }

    @Test
    fun testEmojiCdnUrl() {
        val unicodeEmoji = Emoji(id = null, name = "🔥")
        assertNull(unicodeEmoji.png())

        val customEmoji = Emoji(id = "987654", name = "diskord")
        assertEquals("https://cdn.discordapp.com/emojis/987654.png", customEmoji.png())
        assertEquals("https://cdn.discordapp.com/emojis/987654.png?size=64", customEmoji.png(64))
    }
}
