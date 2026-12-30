package com.jessecorbett.diskord.bot

import com.jessecorbett.diskord.api.DiscordUserType
import com.jessecorbett.diskord.api.common.ButtonStyle
import com.jessecorbett.diskord.api.gateway.GatewayDispatchEvent
import com.jessecorbett.diskord.api.gateway.events.DiscordEvent
import com.jessecorbett.diskord.api.gateway.model.GatewayIntent
import com.jessecorbett.diskord.internal.client.DefaultRestClient
import com.jessecorbett.diskord.util.defaultJson
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class BotCorePrototypeTest {

    private fun mockRestClient(
        capturedBodies: Channel<Pair<String, String>>? = null
    ): DefaultRestClient {
        val engine = MockEngine { request ->
            val bodyText = (request.body as? TextContent)?.text ?: ""
            capturedBodies?.trySend(request.url.encodedPath to bodyText)
            respond(
                content = "",
                status = HttpStatusCode.NoContent,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }
        return DefaultRestClient(DiscordUserType.BOT, "test-token", engine = engine)
    }

    private fun messagePayload(id: String, content: String) = defaultJson.parseToJsonElement(
        """
        {
            "id": "$id",
            "channel_id": "chan-1",
            "author": {"id": "u-1", "username": "alice", "discriminator": "0", "avatar": null},
            "content": "$content",
            "timestamp": "2026-01-01T00:00:00Z",
            "edited_timestamp": null,
            "tts": false,
            "mention_everyone": false,
            "pinned": false,
            "type": 0
        }
        """.trimIndent()
    )

    private fun readyPayload(sessionId: String) = defaultJson.parseToJsonElement(
        """
        {
            "v": 10,
            "user": {"id": "bot-1", "username": "diskord", "discriminator": "0", "avatar": null},
            "private_channels": [],
            "guilds": [],
            "session_id": "$sessionId",
            "_trace": []
        }
        """.trimIndent()
    )

    @Test
    fun testCustomGetterAutoIntentDetectionForBothOnAndRawFlow() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val rootEvents = MutableSharedFlow<GatewayDispatchEvent>(extraBufferCapacity = 32)
        val receivedCommands = mutableListOf<String>()
        var channelCount = 0

        val bot = buildBot("token") {
            this.dispatcher = dispatcher
            this.eventSource = rootEvents
            this.restClient = mockRestClient()
            +GatewayIntent.MESSAGE_CONTENT

            events {
                // High-level helper
                on(channelCreate) { channelCount++ }

                // Raw SharedFlow access directly
                messageCreate
                    .filter { it.content.startsWith("!") }
                    .onEach { receivedCommands += it.content }
                    .launchIn(botScope)
            }
        }

        // Custom getters automatically recorded GUILDS + GUILD_MESSAGES + DIRECT_MESSAGES + extra MESSAGE_CONTENT
        assertTrue(GatewayIntent.GUILDS in bot.intents)
        assertTrue(GatewayIntent.GUILD_MESSAGES in bot.intents)
        assertTrue(GatewayIntent.DIRECT_MESSAGES in bot.intents)
        assertTrue(GatewayIntent.MESSAGE_CONTENT in bot.intents)
        assertFalse(GatewayIntent.GUILD_MEMBERS in bot.intents)
        assertFalse(GatewayIntent.GUILD_PRESENCES in bot.intents)

        bot.start()
        assertEquals(1, rootEvents.subscriptionCount.value)

        // Untouched event (GUILD_BAN_ADD) with invalid JSON should be completely ignored (lazy deserialization)
        rootEvents.emit(GatewayDispatchEvent(DiscordEvent.GUILD_BAN_ADD, defaultJson.parseToJsonElement("""{"invalid":true}""")))

        // Message events flow through the raw SharedFlow pipeline
        rootEvents.emit(GatewayDispatchEvent(DiscordEvent.MESSAGE_CREATE, messagePayload("m1", "hello")))
        rootEvents.emit(GatewayDispatchEvent(DiscordEvent.MESSAGE_CREATE, messagePayload("m2", "!ping")))
        advanceUntilIdle()

        assertEquals(listOf("!ping"), receivedCommands)
        assertEquals(0, channelCount)

        bot.stop()
    }

    @Test
    fun testInitFiresOnceAndHandlerErrorsAreIsolated() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val rootEvents = MutableSharedFlow<GatewayDispatchEvent>(extraBufferCapacity = 32)
        var initCount = 0
        var readyCount = 0
        var survivingHandlerRan = false
        val errors = mutableListOf<Throwable>()

        val bot = buildBot("token") {
            this.dispatcher = dispatcher
            this.eventSource = rootEvents
            this.restClient = mockRestClient()
            onError { errors += it }

            events {
                on(init) { initCount++ }
                on(ready) { readyCount++ }
                on(messageCreate) { error("boom") }
                on(messageCreate) { survivingHandlerRan = true }
            }
        }

        bot.start()
        assertEquals(1, rootEvents.subscriptionCount.value)

        rootEvents.emit(GatewayDispatchEvent(DiscordEvent.READY, readyPayload("s1")))
        rootEvents.emit(GatewayDispatchEvent(DiscordEvent.READY, readyPayload("s2")))
        rootEvents.emit(GatewayDispatchEvent(DiscordEvent.MESSAGE_CREATE, messagePayload("m1", "hi")))
        advanceUntilIdle()

        assertEquals(1, initCount)
        assertEquals(2, readyCount)
        assertTrue(survivingHandlerRan)
        assertEquals(1, errors.size)
        assertEquals("boom", errors.single().message)

        bot.stop()
    }

    @Test
    fun testTypedSlashCommandAutocompleteComponentsAndModals() = runBlocking {
        val rootEvents = MutableSharedFlow<GatewayDispatchEvent>(extraBufferCapacity = 32)
        val captured = Channel<Pair<String, String>>(Channel.UNLIMITED)
        val errors = mutableListOf<Throwable>()
        val modalSubmitted = CompletableDeferred<String>()

        val bot = buildBot("token") {
            this.dispatcher = Dispatchers.Default
            this.eventSource = rootEvents
            this.restClient = mockRestClient(captured)
            onError { errors += it }

            interactions {
                autoSync = false

                slashCommand("echo", "Echo text") {
                    val text by string("text", "Text to repeat") {
                        autocomplete {
                            listOf("hello", "help", "world").filter { it.startsWith(focusedValue) }
                        }
                    }
                    val times by optionalInteger("times", "Repeat count") {
                        minValue = 1
                        maxValue = 5
                        autocomplete {
                            focusedValue.toLongOrNull()
                        }
                    }

                    handle {
                        val repeated = List((times() ?: 1L).toInt()) { text() }.joinToString(" ")
                        respond {
                            text("Echo: $repeated")
                            actionRow {
                                button(customId = "open_modal:1", label = "Reply", style = ButtonStyle.Primary)
                            }
                        }
                    }
                }

                buttonPrefix("open_modal:") {
                    lateinit var noteField: com.jessecorbett.diskord.bot.message.ModalFieldKey
                    showModal(
                        customId = "note_modal:$customId",
                        title = "Add a note",
                        onSubmit = {
                            modalSubmitted.complete(this[noteField].orEmpty())
                            respond("Saved!", ephemeral = true)
                        }
                    ) {
                        noteField = shortText("note", "Your note")
                    }
                }

                guild("guild-1") {
                    commandGroup("admin", "Admin tools") {
                        subcommand("status", "Check status") {
                            handle { respond("All good") }
                        }
                    }
                }
            }
        }

        // Verify InteractionDeclaration generated cleanly for InteractionRegistrar
        assertEquals(1, bot.interactions.declaration.globalCommands.size)
        assertEquals("echo", bot.interactions.declaration.globalCommands.single().name)
        assertEquals(1, bot.interactions.declaration.guildCommands["guild-1"]?.size)

        bot.start()
        assertEquals(1, rootEvents.subscriptionCount.value)

        // 1. Autocomplete interaction
        rootEvents.emit(
            GatewayDispatchEvent(
                DiscordEvent.INTERACTION_CREATE,
                defaultJson.parseToJsonElement(
                    """
                    {
                        "id": "int-ac",
                        "application_id": "app-1",
                        "type": 4,
                        "token": "tok-ac",
                        "version": 1,
                        "data": {
                            "id": "cmd-1",
                            "name": "echo",
                            "type": 1,
                            "options": [
                                {"type": 3, "name": "text", "value": "hel", "focused": true}
                            ]
                        }
                    }
                    """.trimIndent()
                )
            )
        )
        val acResponse = defaultJson.parseToJsonElement(withTimeout(5.seconds) { captured.receive() }.second).jsonObject
        assertTrue(errors.isEmpty(), "Unexpected errors: $errors")
        assertEquals(8, acResponse["type"]?.jsonPrimitive?.content?.toInt())
        val choices = acResponse["data"]!!.jsonObject["choices"]!!.jsonArray
        assertEquals(listOf("hello", "help"), choices.map { it.jsonObject["name"]!!.jsonPrimitive.content })

        // 2. Slash command invocation
        rootEvents.emit(
            GatewayDispatchEvent(
                DiscordEvent.INTERACTION_CREATE,
                defaultJson.parseToJsonElement(
                    """
                    {
                        "id": "int-cmd",
                        "application_id": "app-1",
                        "type": 2,
                        "token": "tok-cmd",
                        "version": 1,
                        "data": {
                            "id": "cmd-1",
                            "name": "echo",
                            "type": 1,
                            "options": [
                                {"type": 3, "name": "text", "value": "hi"},
                                {"type": 4, "name": "times", "value": 2}
                            ]
                        }
                    }
                    """.trimIndent()
                )
            )
        )
        val cmdResponse = defaultJson.parseToJsonElement(withTimeout(5.seconds) { captured.receive() }.second).jsonObject
        val cmdData = cmdResponse["data"]!!.jsonObject
        assertEquals(1 shl 15, cmdData["flags"]!!.jsonPrimitive.content.toInt())
        assertEquals(
            "Echo: hi hi",
            cmdData["components"]!!.jsonArray[0].jsonObject["content"]!!.jsonPrimitive.content
        )

        // 3. Button click -> opens modal with one-shot onSubmit handler
        rootEvents.emit(
            GatewayDispatchEvent(
                DiscordEvent.INTERACTION_CREATE,
                defaultJson.parseToJsonElement(
                    """
                    {
                        "id": "int-btn",
                        "application_id": "app-1",
                        "type": 3,
                        "token": "tok-btn",
                        "version": 1,
                        "data": {
                            "custom_id": "open_modal:1",
                            "component_type": 2
                        }
                    }
                    """.trimIndent()
                )
            )
        )
        val modalOpen = defaultJson.parseToJsonElement(withTimeout(5.seconds) { captured.receive() }.second).jsonObject
        assertEquals(9, modalOpen["type"]?.jsonPrimitive?.content?.toInt())
        assertEquals("note_modal:open_modal:1", modalOpen["data"]!!.jsonObject["custom_id"]!!.jsonPrimitive.content)

        // 4. Modal submit -> invokes one-shot handler and reads typed ModalFieldKey
        rootEvents.emit(
            GatewayDispatchEvent(
                DiscordEvent.INTERACTION_CREATE,
                defaultJson.parseToJsonElement(
                    """
                    {
                        "id": "int-modal",
                        "application_id": "app-1",
                        "type": 5,
                        "token": "tok-modal",
                        "version": 1,
                        "data": {
                            "custom_id": "note_modal:open_modal:1",
                            "components": [
                                {
                                    "type": 1,
                                    "components": [
                                        {"type": 4, "custom_id": "note", "value": "Ship it!"}
                                    ]
                                }
                            ]
                        }
                    }
                    """.trimIndent()
                )
            )
        )
        assertEquals("Ship it!", withTimeout(5.seconds) { modalSubmitted.await() })
        val modalReply = defaultJson.parseToJsonElement(withTimeout(5.seconds) { captured.receive() }.second).jsonObject
        val modalReplyData = modalReply["data"]!!.jsonObject
        assertEquals((1 shl 15) or (1 shl 6), modalReplyData["flags"]!!.jsonPrimitive.content.toInt())
        assertEquals(
            "Saved!",
            modalReplyData["components"]!!.jsonArray[0].jsonObject["content"]!!.jsonPrimitive.content
        )

        bot.stop()
    }
}
