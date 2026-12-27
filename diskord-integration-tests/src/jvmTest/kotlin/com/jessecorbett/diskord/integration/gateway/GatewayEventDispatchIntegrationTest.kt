package com.jessecorbett.diskord.integration.gateway

import com.jessecorbett.diskord.api.channel.CreateMessage
import com.jessecorbett.diskord.api.channel.MessageEdit
import com.jessecorbett.diskord.api.common.Message
import com.jessecorbett.diskord.api.common.MessageDelete
import com.jessecorbett.diskord.api.gateway.GatewaySession
import com.jessecorbett.diskord.api.gateway.events.DiscordEvent
import com.jessecorbett.diskord.api.gateway.events.MessageReactionAdd
import com.jessecorbett.diskord.api.gateway.events.MessageUpdate
import com.jessecorbett.diskord.api.gateway.events.Ready
import com.jessecorbett.diskord.api.gateway.events.TypingStart
import com.jessecorbett.diskord.api.gateway.model.GatewayIntents
import com.jessecorbett.diskord.integration.IntegrationTestConfig
import com.jessecorbett.diskord.util.defaultJson
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.decodeFromJsonElement
import org.junit.jupiter.api.BeforeEach
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.time.Duration.Companion.seconds

class GatewayEventDispatchIntegrationTest {

    @BeforeEach
    fun setUp() {
        IntegrationTestConfig.ensureConfigured()
    }

    @Test
    fun testGatewayEventDispatchForMessageLifecycle() = runBlocking {
        val botGateway = IntegrationTestConfig.globalClient.getBotGateway()
        val botUser = IntegrationTestConfig.userClient.getCurrentUser()
        val channel = IntegrationTestConfig.channelClient

        val runId = Random.nextInt(100000, 999999)
        val initialContent = "Gateway Event Test #$runId"
        val updatedContent = "Gateway Event Test #$runId (Updated)"
        val testEmoji = "👀"

        val gatewayScope = CoroutineScope(Dispatchers.Default)

        val readyDeferred = CompletableDeferred<Ready>()
        val messageCreatedDeferred = CompletableDeferred<Message>()
        val messageUpdatedDeferred = CompletableDeferred<MessageUpdate>()
        val reactionAddedDeferred = CompletableDeferred<MessageReactionAdd>()
        val typingStartedDeferred = CompletableDeferred<TypingStart>()
        val messageDeletedDeferred = CompletableDeferred<MessageDelete>()

        var targetMessageId: String? = null

        val session = GatewaySession(
            token = IntegrationTestConfig.token!!,
            gatewayBotUrl = botGateway,
            intents = GatewayIntents.ALL
        )

        gatewayScope.launch {
            session.events.collect { dispatch ->
                when (dispatch.event) {
                    DiscordEvent.READY -> {
                        readyDeferred.complete(defaultJson.decodeFromJsonElement(dispatch.payload))
                    }
                    DiscordEvent.MESSAGE_CREATE -> {
                        val message: Message = defaultJson.decodeFromJsonElement(dispatch.payload)
                        if (message.channelId == IntegrationTestConfig.channelId && message.content == initialContent) {
                            messageCreatedDeferred.complete(message)
                        }
                    }
                    DiscordEvent.MESSAGE_UPDATE -> {
                        val update: MessageUpdate = defaultJson.decodeFromJsonElement(dispatch.payload)
                        if (update.id == targetMessageId) {
                            messageUpdatedDeferred.complete(update)
                        }
                    }
                    DiscordEvent.MESSAGE_REACTION_ADD -> {
                        val reaction: MessageReactionAdd = defaultJson.decodeFromJsonElement(dispatch.payload)
                        if (reaction.messageId == targetMessageId && reaction.emoji.name == testEmoji) {
                            reactionAddedDeferred.complete(reaction)
                        }
                    }
                    DiscordEvent.TYPING_START -> {
                        val typing: TypingStart = defaultJson.decodeFromJsonElement(dispatch.payload)
                        if (typing.channelId == IntegrationTestConfig.channelId && typing.userId == botUser.id) {
                            typingStartedDeferred.complete(typing)
                        }
                    }
                    DiscordEvent.MESSAGE_DELETE -> {
                        val delete: MessageDelete = defaultJson.decodeFromJsonElement(dispatch.payload)
                        if (delete.id == targetMessageId) {
                            messageDeletedDeferred.complete(delete)
                        }
                    }
                    else -> {}
                }
            }
        }

        val sessionJob = gatewayScope.launch {
            session.startSession()
        }

        try {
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
            // Ensure message is deleted if error occurred prior to deletion
            targetMessageId?.let { id ->
                try {
                    channel.deleteMessage(id)
                } catch (e: Exception) {
                    // Ignore cleanup error
                }
            }

            session.closeSession()
            sessionJob.cancel()
            gatewayScope.cancel()
        }
    }
}
