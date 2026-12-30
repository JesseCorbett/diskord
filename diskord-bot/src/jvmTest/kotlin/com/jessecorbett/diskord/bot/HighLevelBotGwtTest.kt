package com.jessecorbett.diskord.bot

import com.jessecorbett.diskord.api.DiscordUserType
import com.jessecorbett.diskord.api.common.UserStatus
import com.jessecorbett.diskord.api.gateway.GatewayDispatchEvent
import com.jessecorbett.diskord.api.gateway.commands.UpdateStatus
import com.jessecorbett.diskord.api.gateway.events.DiscordEvent
import com.jessecorbett.diskord.api.gateway.model.ActivityType
import com.jessecorbett.diskord.api.gateway.model.UserStatusActivity
import com.jessecorbett.diskord.bot.message.MessageBuilder
import com.jessecorbett.diskord.internal.client.DefaultRestClient
import com.jessecorbett.diskord.util.defaultJson
import com.jessecorbett.diskord.util.toFileData
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class HighLevelBotGwtTest {

    private data class RecordedCall(val method: HttpMethod, val path: String, val body: String)

    private fun messageJson(id: String = "m1", content: String = "hello"): String = """
        {
            "id": "$id",
            "channel_id": "c1",
            "guild_id": "g1",
            "author": {"id": "u1", "username": "alice", "discriminator": "0"},
            "content": "$content",
            "timestamp": "2026-01-01T00:00:00Z",
            "tts": false,
            "mention_everyone": false,
            "pinned": false,
            "type": 0
        }
    """.trimIndent()

    @Test
    fun givenBotEventsMessageHelpers_whenEditReactPinAndCreateThreadCalled_thenExpectedRestCallsAreMade(): Unit = runBlocking {
        // Given
        val rootEvents = MutableSharedFlow<GatewayDispatchEvent>(extraBufferCapacity = 8)
        val calls = mutableListOf<RecordedCall>()
        val done = CompletableDeferred<Unit>()

        val engine = MockEngine { request ->
            val body = (request.body as? TextContent)?.text ?: ""
            calls += RecordedCall(request.method, request.url.encodedPath, body)
            val responseBody = when {
                request.url.encodedPath.endsWith("/threads") ->
                    """{"id":"t1","type":11,"guild_id":"g1","name":"Discussion"}"""
                request.method == HttpMethod.Patch -> messageJson("m1", "edited")
                else -> ""
            }
            val status = if (responseBody.isEmpty()) HttpStatusCode.NoContent else HttpStatusCode.OK
            respond(responseBody, status, headersOf(HttpHeaders.ContentType, "application/json"))
        }
        val rest = DefaultRestClient(DiscordUserType.BOT, "tok", engine = engine)

        val bot = buildBot("tok") {
            dispatcher = Dispatchers.Default
            eventSource = rootEvents
            restClient = rest
            initialPresence = UpdateStatus(
                idleSince = null,
                activities = listOf(UserStatusActivity("Diskord", ActivityType.GAME)),
                status = UserStatus.ONLINE,
                isAfk = false
            )

            events {
                on(messageCreate) { msg ->
                    msg.edit("Updated text")
                    msg.react("🔥")
                    msg.unreact("🔥")
                    msg.pin("important")
                    msg.unpin("cleanup")
                    msg.createThread("Discussion")
                    done.complete(Unit)
                }
            }
        }

        // When
        bot.start()
        try {
            rootEvents.emit(GatewayDispatchEvent(DiscordEvent.MESSAGE_CREATE, defaultJson.parseToJsonElement(messageJson())))
            withTimeout(5.seconds) { done.await() }
        } finally {
            bot.stop()
            rest.close()
        }

        // Then
        assertEquals(6, calls.size)
        assertEquals(HttpMethod.Patch, calls[0].method)
        assertTrue(calls[0].path.endsWith("/channels/c1/messages/m1"))
        assertEquals(HttpMethod.Put, calls[1].method)
        assertTrue(calls[1].path.contains("/reactions/"))
        assertEquals(HttpMethod.Delete, calls[2].method)
        assertEquals(HttpMethod.Put, calls[3].method)
        assertTrue(calls[3].path.contains("/pins/m1"))
        assertEquals(HttpMethod.Delete, calls[4].method)
        assertEquals(HttpMethod.Post, calls[5].method)
        assertTrue(calls[5].path.endsWith("/channels/c1/messages/m1/threads"))
    }

    @Test
    fun givenTwoUsersOpeningSameOneShotModal_whenBothSubmit_thenEachReceivesOwnClosureWithoutCollision(): Unit = runBlocking {
        // Given
        val rootEvents = MutableSharedFlow<GatewayDispatchEvent>(extraBufferCapacity = 16)
        val results = Channel<String>(Channel.UNLIMITED)
        val engine = MockEngine { respond("", HttpStatusCode.NoContent) }
        val rest = DefaultRestClient(DiscordUserType.BOT, "tok", engine = engine)

        val bot = buildBot("tok") {
            dispatcher = Dispatchers.Default
            eventSource = rootEvents
            restClient = rest

            interactions {
                autoSync = false
                button("open:shared") {
                    val opener = user?.id ?: "unknown"
                    showModal("shared-modal", "Feedback", onSubmit = {
                        results.send("$opener->${user?.id}:${textValue("note")}")
                        respond("thanks")
                    }) {
                        shortText("note", "Note")
                    }
                }
            }
        }

        // When
        bot.start()
        try {
            // User A and User B both open the same modal customId concurrently
            rootEvents.emit(
                GatewayDispatchEvent(
                    DiscordEvent.INTERACTION_CREATE,
                    defaultJson.parseToJsonElement(
                        """{"id":"i1","application_id":"app","type":3,"token":"t1","version":1,"user":{"id":"uA","username":"a","discriminator":"0"},"data":{"custom_id":"open:shared","component_type":2}}"""
                    )
                )
            )
            rootEvents.emit(
                GatewayDispatchEvent(
                    DiscordEvent.INTERACTION_CREATE,
                    defaultJson.parseToJsonElement(
                        """{"id":"i2","application_id":"app","type":3,"token":"t2","version":1,"user":{"id":"uB","username":"b","discriminator":"0"},"data":{"custom_id":"open:shared","component_type":2}}"""
                    )
                )
            )
            // Small yield via mock engine order; now User A submits first, then User B submits
            kotlinx.coroutines.delay(50)
            rootEvents.emit(
                GatewayDispatchEvent(
                    DiscordEvent.INTERACTION_CREATE,
                    defaultJson.parseToJsonElement(
                        """{"id":"i3","application_id":"app","type":5,"token":"t3","version":1,"user":{"id":"uA","username":"a","discriminator":"0"},"data":{"custom_id":"shared-modal","components":[{"type":18,"component":{"type":4,"custom_id":"note","value":"fromA"}}]}}"""
                    )
                )
            )
            rootEvents.emit(
                GatewayDispatchEvent(
                    DiscordEvent.INTERACTION_CREATE,
                    defaultJson.parseToJsonElement(
                        """{"id":"i4","application_id":"app","type":5,"token":"t4","version":1,"user":{"id":"uB","username":"b","discriminator":"0"},"data":{"custom_id":"shared-modal","components":[{"type":18,"component":{"type":4,"custom_id":"note","value":"fromB"}}]}}"""
                    )
                )
            )

            // Then
            val received = setOf(
                withTimeout(5.seconds) { results.receive() },
                withTimeout(5.seconds) { results.receive() }
            )
            assertEquals(setOf("uA->uA:fromA", "uB->uB:fromB"), received)
        } finally {
            bot.stop()
            rest.close()
        }
    }

    @Test
    fun givenInteractionResponderFollowupHelpers_whenUsed_thenOriginalAndFollowupEndpointsAreInvoked(): Unit = runBlocking {
        // Given
        val rootEvents = MutableSharedFlow<GatewayDispatchEvent>(extraBufferCapacity = 8)
        val paths = mutableListOf<Pair<HttpMethod, String>>()
        val done = CompletableDeferred<Unit>()

        val engine = MockEngine { request ->
            paths += request.method to request.url.encodedPath
            when {
                request.method == HttpMethod.Delete -> respond("", HttpStatusCode.NoContent)
                request.url.encodedPath.contains("/callback") -> respond("", HttpStatusCode.NoContent)
                else -> respond(messageJson("fu-1", "ok"), HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
            }
        }
        val rest = DefaultRestClient(DiscordUserType.BOT, "tok", engine = engine)

        val bot = buildBot("tok") {
            dispatcher = Dispatchers.Default
            eventSource = rootEvents
            restClient = rest

            interactions {
                autoSync = false
                slashCommand("manage", "Manage followups") {
                    handle {
                        respond("Initial")
                        val original = getOriginal()
                        assertEquals("fu-1", original.id)
                        val fu = followUp("Followup")
                        editFollowUp(fu.id, "Edited followup")
                        deleteFollowUp(fu.id)
                        done.complete(Unit)
                    }
                }
            }
        }

        // When
        bot.start()
        try {
            rootEvents.emit(
                GatewayDispatchEvent(
                    DiscordEvent.INTERACTION_CREATE,
                    defaultJson.parseToJsonElement(
                        """{"id":"i-m","application_id":"app","type":2,"token":"tok-m","version":1,"data":{"id":"c1","name":"manage","type":1}}"""
                    )
                )
            )
            withTimeout(5.seconds) { done.await() }
        } finally {
            bot.stop()
            rest.close()
        }

        // Then
        assertTrue(paths.any { it.first == HttpMethod.Get && it.second.endsWith("/messages/@original") })
        assertTrue(paths.any { it.first == HttpMethod.Patch && it.second.endsWith("/messages/fu-1") })
        assertTrue(paths.any { it.first == HttpMethod.Delete && it.second.endsWith("/messages/fu-1") })
    }

    @Test
    fun givenMessageBuilderPollAndLocalizedOptions_whenBuilt_thenModelsContainExpectedFields() {
        // Given / When
        val msgBuilder = MessageBuilder().apply {
            text("Vote below")
            poll("Favorite language?", durationHours = 12, allowMultiselect = true) {
                answer("Kotlin")
                answer("Rust")
            }
            file("hello".toFileData("hello.txt"))
        }
        val bot = buildBot("tok") {
            restClient = DefaultRestClient(DiscordUserType.BOT, "tok", engine = MockEngine { respond("", HttpStatusCode.NoContent) })
            interactions {
                autoSync = false
                commandGroup("settings", "Manage settings") {
                    subgroup("user", "User settings") {
                        localizedNames = mapOf("es-ES" to "usuario")
                        subcommand("theme", "Set theme") {
                            localizedNames = mapOf("es-ES" to "tema")
                            val mode by string("mode", "Theme mode") {
                                localizedNames = mapOf("es-ES" to "modo")
                                choice("Dark", "dark", localizedNames = mapOf("es-ES" to "Oscuro"))
                            }
                            handle { respond(mode()) }
                        }
                    }
                }
            }
        }

        // Then
        val createMsg = msgBuilder.toCreateMessage()
        assertNotNull(createMsg.poll)
        assertEquals("Favorite language?", createMsg.poll!!.question.text)
        assertEquals(2, createMsg.poll!!.answers.size)
        assertTrue(createMsg.poll!!.allowMultiselect)
        assertEquals(1, msgBuilder.attachments.size)

        val groupOpt = bot.interactions.declaration.globalCommands.single().options!!.single()
        assertEquals(mapOf("es-ES" to "usuario"), groupOpt.localizedNames)
        val subOpt = groupOpt.options.single()
        assertEquals(mapOf("es-ES" to "tema"), subOpt.localizedNames)
        val modeOpt = subOpt.options.single()
        assertEquals(mapOf("es-ES" to "modo"), modeOpt.localizedNames)
        assertEquals(mapOf("es-ES" to "Oscuro"), modeOpt.choices.single().localizedNames)
    }

    @Test
    fun givenRestClientsHelpers_whenSendingAndEditingMessages_thenMultipartAndJsonPayloadsWork(): Unit = runBlocking {
        // Given
        val methods = mutableListOf<HttpMethod>()
        val engine = MockEngine { request ->
            methods += request.method
            respond(messageJson("m2", "ok"), HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }
        val rest = DefaultRestClient(DiscordUserType.BOT, "tok", engine = engine)
        val bot = buildBot("tok") { restClient = rest }

        // When
        bot.channel("c1").sendMessage {
            text("With file")
            file("abc".toFileData("a.txt"))
        }
        bot.channel("c1").editMessage("m2", "Updated")
        rest.close()

        // Then
        assertEquals(listOf(HttpMethod.Post, HttpMethod.Patch), methods)
    }
}
