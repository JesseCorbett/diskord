package com.jessecorbett.diskord.integration.rest

import com.jessecorbett.diskord.api.channel.ChannelClient
import com.jessecorbett.diskord.api.channel.CreateMessage
import com.jessecorbett.diskord.api.channel.CreateThread
import com.jessecorbett.diskord.api.channel.Embed
import com.jessecorbett.diskord.api.channel.EmbedField
import com.jessecorbett.diskord.api.channel.MessageEdit
import com.jessecorbett.diskord.api.common.ActionRow
import com.jessecorbett.diskord.api.common.Button
import com.jessecorbett.diskord.api.common.ButtonStyle
import com.jessecorbett.diskord.api.common.NamedChannel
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

        // 1. Create message with Embed and ActionRow Button
        val message = channel.createMessage(
            CreateMessage(
                content = initialContent,
                embeds = listOf(
                    Embed(
                        title = "Integration Test",
                        description = "Running automated REST client verification",
                        color = Colors.GREEN,
                        fields = mutableListOf(
                            EmbedField("Run ID", runId.toString(), inline = true),
                            EmbedField("Status", "In Progress", inline = true)
                        )
                    )
                ),
                messageComponents = listOf(
                    ActionRow(
                        listOf(
                            Button(
                                customId = "btn_$runId",
                                label = "Test Button",
                                style = ButtonStyle.Primary
                            )
                        )
                    )
                )
            )
        )

        try {
            assertEquals(initialContent, message.content)
            assertEquals(1, message.embeds.size)
            assertEquals("Integration Test", message.embeds[0].title)

            // 2. Fetch created message
            val fetchedMessage = channel.getMessage(message.id)
            assertEquals(message.id, fetchedMessage.id)
            assertEquals(initialContent, fetchedMessage.content)

            // 3. Edit message
            val edited = channel.editMessage(
                message.id,
                MessageEdit(content = editedContent)
            )
            assertEquals(editedContent, edited.content)

            // 4. Reactions: Add, Fetch, Delete
            val emoji = "👍"
            channel.addMessageReaction(message.id, emoji)

            val reactions = channel.getMessageReactions(message.id, emoji)
            val currentUserId = IntegrationTestConfig.userClient.getCurrentUser().id
            assertTrue(reactions.any { it.id == currentUserId }, "Bot should be in the list of reactors")

            channel.removeMessageReaction(message.id, emoji)

            // 5. Pins: Pin, Check, Unpin
            channel.pinMessage(message.id)
            val pinnedMessages = channel.getPinnedMessages()
            assertTrue(pinnedMessages.any { it.id == message.id }, "Message should be pinned")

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

            // Send a message inside the thread
            val threadClient = ChannelClient(thread.id, IntegrationTestConfig.restClient)
            val threadMsg = threadClient.createMessage(CreateMessage("Hello inside thread #$runId"))
            assertEquals("Hello inside thread #$runId", threadMsg.content)
        } finally {
            // Clean up thread
            if (threadId != null) {
                try {
                    ChannelClient(threadId, IntegrationTestConfig.restClient).deleteChannel()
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
