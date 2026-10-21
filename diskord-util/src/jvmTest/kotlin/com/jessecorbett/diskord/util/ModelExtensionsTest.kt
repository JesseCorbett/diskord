package com.jessecorbett.diskord.util

import com.jessecorbett.diskord.api.common.*
import kotlin.test.*

class ModelExtensionsTest {

    @Test
    fun testStringMarkdownFormatting() {
        assertEquals("||secret||", "secret".withSpoiler())
        assertEquals("*italic*", "italic".withItalics())
        assertEquals("**bold**", "bold".withBold())
        assertEquals("__underline__", "underline".withUnderline())
        assertEquals("~~strike~~", "strike".withStrikethrough())
        assertEquals("`code`", "code".withSingleLineCode())
        assertEquals("```block```", "block".withMultiLineCode())
        assertEquals("```kotlin fun main()```", "fun main()".withMultiLineCode("kotlin"))
    }

    @Test
    fun testMentions() {
        assertEquals("<@12345>", "12345".toUserMention())
        val user = User(id = "12345", username = "tester", discriminator = "0001", avatarHash = null)
        assertEquals("<@12345>", user.mention)

        assertEquals("<@&98765>", "98765".toRoleMention())
        val role = Role(
            id = "98765",
            name = "Moderator",
            color = 0,
            isUserListPinned = false,
            position = 1,
            permissions = Permissions.NONE,
            isManagedByIntegration = false,
            isMentionable = true
        )
        assertEquals("<@&98765>", role.mention)

        val channel = GuildTextChannel(
            id = "chan_1",
            guildId = "guild_1",
            position = 0,
            name = "announcements",
            lastMessageId = null
        )
        assertEquals("#announcements", channel.mention)
    }

    @Test
    fun testEmojiHelpers() {
        val unicodeEmoji = Emoji(id = null, name = "👍")
        assertTrue(unicodeEmoji.isUnicode)
        assertFalse(unicodeEmoji.isCustom)
        assertEquals("👍", unicodeEmoji.tag)

        val customStaticEmoji = Emoji(id = "112233", name = "diskord_logo", isAnimated = false)
        assertFalse(customStaticEmoji.isUnicode)
        assertTrue(customStaticEmoji.isCustom)
        assertEquals("<:diskord_logo:112233>", customStaticEmoji.tag)

        val customAnimatedEmoji = Emoji(id = "445566", name = "party_parrot", isAnimated = true)
        assertTrue(customAnimatedEmoji.isCustom)
        assertEquals("<a:party_parrot:445566>", customAnimatedEmoji.tag)
    }

    @Test
    fun testMessageHelpers() {
        val humanUser = User(id = "user_1", username = "alice", discriminator = "0001", avatarHash = null, isBot = false)
        val botUser = User(id = "bot_1", username = "botty", discriminator = "0001", avatarHash = null, isBot = true)

        val userMessage = Message(
            id = "msg_1",
            channelId = "c_1",
            author = humanUser,
            content = "Hello there friendly bot",
            sentAt = "2024-01-01T00:00:00Z",
            editedAt = null,
            isTTS = false,
            mentionsEveryone = false,
            isPinned = false,
            type = MessageType.DEFAULT
        )
        assertTrue(userMessage.isFromUser)
        assertFalse(userMessage.isFromBot)
        assertFalse(userMessage.isFromWebhook)
        assertEquals("user_1", userMessage.authorId)
        assertEquals(listOf("Hello", "there", "friendly", "bot"), userMessage.words)

        val botMessage = Message(
            id = "msg_2",
            channelId = "c_1",
            author = botUser,
            content = "Beep boop",
            sentAt = "2024-01-01T00:00:00Z",
            editedAt = null,
            isTTS = false,
            mentionsEveryone = false,
            isPinned = false,
            type = MessageType.DEFAULT
        )
        assertFalse(botMessage.isFromUser)
        assertTrue(botMessage.isFromBot)
        assertFalse(botMessage.isFromWebhook)

        val webhookMessage = Message(
            id = "msg_3",
            channelId = "c_1",
            author = botUser,
            webhookId = "webhook_1",
            content = "Git push event",
            sentAt = "2024-01-01T00:00:00Z",
            editedAt = null,
            isTTS = false,
            mentionsEveryone = false,
            isPinned = false,
            type = MessageType.DEFAULT
        )
        assertFalse(webhookMessage.isFromUser)
        assertFalse(webhookMessage.isFromBot)
        assertTrue(webhookMessage.isFromWebhook)
    }
}
