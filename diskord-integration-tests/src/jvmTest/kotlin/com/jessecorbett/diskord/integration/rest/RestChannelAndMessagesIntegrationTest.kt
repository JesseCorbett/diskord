package com.jessecorbett.diskord.integration.rest

import com.jessecorbett.diskord.api.channel.CreateMessage
import com.jessecorbett.diskord.api.channel.CreateThread
import com.jessecorbett.diskord.api.channel.MessageEdit
import com.jessecorbett.diskord.api.common.ButtonStyle
import com.jessecorbett.diskord.api.common.NamedChannel
import com.jessecorbett.diskord.bot.message.MessageBuilder
import com.jessecorbett.diskord.integration.IntegrationTestConfig
import com.jessecorbett.diskord.util.Colors
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class RestChannelAndMessagesIntegrationTest {

    @BeforeEach
    fun setUp() {
        IntegrationTestConfig.ensureConfigured()
    }

    @Test
    fun testChannelMetadata() = runTest {
        val channel = IntegrationTestConfig.channelClient.getChannel()
        assertEquals(IntegrationTestConfig.channelId, channel.id)
        assertTrue(channel is NamedChannel, "Channel should implement NamedChannel")
        assertNotNull((channel as NamedChannel).name, "Channel should have a name")
    }

    @Test
    fun testMessageLifecycleAndReactionsAndPins() = runTest {
        val runId = Random.nextInt(100000, 999999)
        val initialContent = "Diskord Integration Test Run #$runId"
        val editedContent = "Diskord Integration Test Run #$runId (Edited)"

        val channel = IntegrationTestConfig.channelClient

        // 1. Create message using diskord-bot's Components V2 MessageBuilder DSL (Container + TextDisplay + ActionRow)
        val messagePayload = MessageBuilder().apply {
            container(accentColor = Colors.GREEN) {
                text("## Integration Test\n$initialContent")
                separator()
                text("Run ID: `$runId` | Status: In Progress")
                actionRow {
                    button(customId = "btn_$runId", label = "Test Button", style = ButtonStyle.Primary)
                }
            }
        }.toCreateMessage()
        val message = channel.createMessage(messagePayload)

        try {
            assertTrue(message.components.isNotEmpty(), "V2 message should contain components")

            // 2. Fetch created message
            val fetchedMessage = channel.getMessage(message.id)
            assertEquals(message.id, fetchedMessage.id)

            // 3. Edit message with updated V2 components
            val editedPayload = MessageBuilder().apply {
                text(editedContent)
            }.toCreateMessage()
            val edited = channel.editMessage(
                message.id,
                MessageEdit(components = editedPayload.messageComponents, flags = editedPayload.flags)
            )
            assertTrue(edited.components.isNotEmpty(), "Edited V2 message should contain components")

            // 4. Reactions: Add, Fetch, Delete
            val emoji = "👍"
            channel.addMessageReaction(message.id, emoji)

            val reactions = channel.getMessageReactions(message.id, emoji)
            val currentUserId = IntegrationTestConfig.userClient.getCurrentUser().id
            assertTrue(reactions.any { it.id == currentUserId }, "Bot should be in the list of reactors")

            channel.removeMessageReaction(message.id, emoji)

            // 5. Pins: Pin, Check, Unpin
            channel.pinMessage(message.id)
            val pinnedMessages = channel.getChannelPins()
            assertTrue(pinnedMessages.items.any { it.message.id == message.id }, "Message should be pinned")

            channel.unpinMessage(message.id)

            // 6. Typing indicator
            channel.triggerTypingIndicator()
        } finally {
            // Clean up: delete message
            try {
                channel.deleteMessage(message.id)
            } catch (e: Exception) {
                // Ignore cleanup error if already deleted
            }
        }
    }

    @Test
    fun testThreadLifecycle() = runTest {
        val runId = Random.nextInt(100000, 999999)
        val channel = IntegrationTestConfig.channelClient

        // Create a root message to attach the thread to
        val rootMessage = channel.createMessage(
            CreateMessage(content = "Root message for thread test #$runId")
        )

        var threadId: String? = null
        try {
            // Create thread from message
            val thread = channel.createThreadFromMessage(
                rootMessage.id,
                CreateThread(name = "it-thread-$runId")
            )
            threadId = thread.id
            assertEquals("it-thread-$runId", thread.name)

            // Send a message inside the thread via DiskordBot's channel() factory
            val threadClient = IntegrationTestConfig.restBot.channel(thread.id)
            val threadMsg = threadClient.createMessage(CreateMessage("Hello inside thread #$runId"))
            assertEquals("Hello inside thread #$runId", threadMsg.content)
        } finally {
            // Clean up thread
            if (threadId != null) {
                try {
                    IntegrationTestConfig.restBot.channel(threadId).deleteChannel()
                } catch (e: Exception) {
                    // Ignore cleanup error
                }
            }
            // Clean up root message
            try {
                channel.deleteMessage(rootMessage.id)
            } catch (e: Exception) {
                // Ignore cleanup error
            }
        }
    }
}
