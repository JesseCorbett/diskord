package com.jessecorbett.diskord.integration.gateway

import com.jessecorbett.diskord.api.channel.CreateMessage
import com.jessecorbett.diskord.api.channel.MessageEdit
import com.jessecorbett.diskord.api.common.Message
import com.jessecorbett.diskord.api.common.MessageDelete
import com.jessecorbett.diskord.api.gateway.events.MessageReactionAdd
import com.jessecorbett.diskord.api.gateway.events.MessageUpdate
import com.jessecorbett.diskord.api.gateway.events.Ready
import com.jessecorbett.diskord.api.gateway.events.TypingStart
import com.jessecorbett.diskord.api.gateway.model.GatewayIntent
import com.jessecorbett.diskord.integration.IntegrationTestConfig
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.BeforeEach
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class GatewayEventDispatchIntegrationTest {

    @BeforeEach
    fun setUp() {
        IntegrationTestConfig.ensureConfigured()
    }

    @Test
    fun testBotSharedFlowEventDispatchForMessageLifecycle() = runBlocking {
        val botUser = IntegrationTestConfig.userClient.getCurrentUser()

        val runId = Random.nextInt(100000, 999999)
        val initialContent = "Gateway Event Test #$runId"
        val updatedContent = "Gateway Event Test #$runId (Updated)"
        val testEmoji = "👀"

        val readyDeferred = CompletableDeferred<Ready>()
        val messageCreatedDeferred = CompletableDeferred<Message>()
        val messageUpdatedDeferred = CompletableDeferred<MessageUpdate>()
        val reactionAddedDeferred = CompletableDeferred<MessageReactionAdd>()
        val typingStartedDeferred = CompletableDeferred<TypingStart>()
        val messageDeletedDeferred = CompletableDeferred<MessageDelete>()

        var targetMessageId: String? = null

        val bot = IntegrationTestConfig.buildTestBot {
            +GatewayIntent.MESSAGE_CONTENT

            events {
                on(ready) { readyDeferred.complete(it) }

                // Exercise raw SharedFlow collection with standard Kotlin Flow operators
                messageCreate
                    .filter { it.channelId == IntegrationTestConfig.channelId && it.content == initialContent }
                    .onEach { messageCreatedDeferred.complete(it) }
                    .launchIn(botScope)

                // Exercise isolated on(...) helpers
                on(messageUpdate) { update ->
                    if (update.id == targetMessageId) {
                        messageUpdatedDeferred.complete(update)
                    }
                }
                on(messageReactionAdd) { reaction ->
                    if (reaction.messageId == targetMessageId && reaction.emoji.name == testEmoji) {
                        reactionAddedDeferred.complete(reaction)
                    }
                }
                on(typingStart) { typing ->
                    if (typing.channelId == IntegrationTestConfig.channelId && typing.userId == botUser.id) {
                        typingStartedDeferred.complete(typing)
                    }
                }
                on(messageDelete) { delete ->
                    if (delete.id == targetMessageId) {
                        messageDeletedDeferred.complete(delete)
                    }
                }
            }
        }

        // Verify auto-inferred intents from accessed BotEvents properties + explicit MESSAGE_CONTENT
        assertTrue(GatewayIntent.GUILD_MESSAGES in bot.intents)
        assertTrue(GatewayIntent.GUILD_MESSAGE_REACTIONS in bot.intents)
        assertTrue(GatewayIntent.GUILD_MESSAGE_TYPING in bot.intents)
        assertTrue(GatewayIntent.MESSAGE_CONTENT in bot.intents)

        val channel = bot.channel(IntegrationTestConfig.channelId)

        try {
            bot.start()

            // 1. Wait for Gateway Ready
            withTimeout(20.seconds) {
                readyDeferred.await()
            }

            // 2. Trigger typing and await TypingStart event
            channel.triggerTypingIndicator()
            val typingEvent = withTimeout(15.seconds) {
                typingStartedDeferred.await()
            }
            assertEquals(IntegrationTestConfig.channelId, typingEvent.channelId)
            assertEquals(botUser.id, typingEvent.userId)

            // 3. Post a message via REST and await MessageCreate event
            val postedMessage = channel.createMessage(CreateMessage(content = initialContent))
            targetMessageId = postedMessage.id

            val createdEvent = withTimeout(15.seconds) {
                messageCreatedDeferred.await()
            }
            assertEquals(postedMessage.id, createdEvent.id)
            assertEquals(initialContent, createdEvent.content)
            assertEquals(botUser.id, createdEvent.author.id)

            // 4. Edit the message via REST and await MessageUpdate event
            channel.editMessage(postedMessage.id, MessageEdit(content = updatedContent))
            val updatedEvent = withTimeout(15.seconds) {
                messageUpdatedDeferred.await()
            }
            assertEquals(postedMessage.id, updatedEvent.id)
            assertEquals(updatedContent, updatedEvent.content)

            // 5. Add a reaction via REST and await MessageReactionAdd event
            channel.addMessageReaction(postedMessage.id, testEmoji)
            val reactionEvent = withTimeout(15.seconds) {
                reactionAddedDeferred.await()
            }
            assertEquals(postedMessage.id, reactionEvent.messageId)
            assertEquals(testEmoji, reactionEvent.emoji.name)
            assertEquals(botUser.id, reactionEvent.userId)

            // 6. Delete message via REST and await MessageDelete event
            channel.deleteMessage(postedMessage.id)
            val deletedEvent = withTimeout(15.seconds) {
                messageDeletedDeferred.await()
            }
            assertEquals(postedMessage.id, deletedEvent.id)
            assertEquals(IntegrationTestConfig.channelId, deletedEvent.channelId)

            targetMessageId = null // Cleaned up successfully
        } finally {
            targetMessageId?.let { id ->
                try {
                    channel.deleteMessage(id)
                } catch (_: Exception) {
                    // Ignore cleanup error
                }
            }
            bot.stop()
        }
    }
}
