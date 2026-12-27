package com.jessecorbett.diskord.api.gateway

import com.jessecorbett.diskord.api.common.Message
import com.jessecorbett.diskord.api.gateway.events.DiscordEvent
import com.jessecorbett.diskord.api.gateway.events.GuildScheduledEventUserEvent
import com.jessecorbett.diskord.api.gateway.events.RateLimited
import com.jessecorbett.diskord.api.gateway.model.OpCode
import com.jessecorbett.diskord.util.defaultJson
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonElement
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class EventDispatcherTest {

    private val sampleMessageJson = """
        {
            "id": "msg_123",
            "channel_id": "chan_456",
            "author": {
                "id": "user_789",
                "username": "tester",
                "discriminator": "0",
                "avatar": null
            },
            "content": "Hello world",
            "timestamp": "2024-01-01T00:00:00Z",
            "edited_timestamp": null,
            "tts": false,
            "mention_everyone": false,
            "pinned": false,
            "type": 0
        }
    """.trimIndent()

    private val sampleReadyJson = """
        {
            "v": 10,
            "user": {
                "id": "111",
                "username": "bot",
                "discriminator": "0",
                "avatar": null
            },
            "private_channels": [],
            "guilds": [],
            "session_id": "sess_123",
            "_trace": []
        }
    """.trimIndent()

    @Test
    fun testEventDispatchingToMessageCreate() = runTest {
        val dispatcher = EventDispatcher.build(this)
        var receivedMessage: Message? = null

        dispatcher.onMessageCreate { message ->
            receivedMessage = message
        }

        val jsonElement: JsonElement = defaultJson.parseToJsonElement(sampleMessageJson)
        dispatcher.handleEvent(DiscordEvent.MESSAGE_CREATE, jsonElement)

        assertNotNull(receivedMessage)
        val msg = receivedMessage ?: error("Message should not be null")
        assertEquals("msg_123", msg.id)
        assertEquals("Hello world", msg.content)
    }

    @Test
    fun testMultipleListenersReceiveEvent() = runTest {
        val dispatcher = EventDispatcher.build(this)
        var count1 = 0
        var count2 = 0

        dispatcher.onMessageCreate { count1++ }
        dispatcher.onMessageCreate { count2++ }

        val jsonElement: JsonElement = defaultJson.parseToJsonElement(sampleMessageJson)
        dispatcher.handleEvent(DiscordEvent.MESSAGE_CREATE, jsonElement)

        assertEquals(1, count1)
        assertEquals(1, count2)
    }

    @Test
    fun testOnInitRunsOnlyOnceAcrossMultipleReadyEvents() = runTest {
        val dispatcher = EventDispatcher.build(this)
        var initCalls = 0
        var readyCalls = 0

        dispatcher.onInit { initCalls++ }
        dispatcher.onReady { readyCalls++ }

        val jsonElement: JsonElement = defaultJson.parseToJsonElement(sampleReadyJson)
        dispatcher.handleEvent(DiscordEvent.READY, jsonElement)
        dispatcher.handleEvent(DiscordEvent.READY, jsonElement)

        assertEquals(1, initCalls, "onInit should only be called once")
        assertEquals(2, readyCalls, "onReady should be called on every ready event")
    }

    @Test
    fun testListenerExceptionIsolationWithoutSupervisorJob() = runTest {
        val dispatcher = EventDispatcher.build(this)
        var secondListenerRan = false

        dispatcher.onMessageCreate {
            error("Failing listener")
        }
        dispatcher.onMessageCreate {
            secondListenerRan = true
        }

        val jsonElement: JsonElement = defaultJson.parseToJsonElement(sampleMessageJson)
        dispatcher.handleEvent(DiscordEvent.MESSAGE_CREATE, jsonElement)

        assertEquals(true, secondListenerRan)
    }

    @Test
    fun testRateLimitedAndGuildScheduledEventUserEventsDispatch() = runTest {
        val dispatcher = EventDispatcher.build(this)
        var rateLimited: RateLimited? = null
        var userAdd: GuildScheduledEventUserEvent? = null
        var userRemove: GuildScheduledEventUserEvent? = null

        dispatcher.onRateLimited { rateLimited = it }
        dispatcher.onGuildScheduledEventUserAdd { userAdd = it }
        dispatcher.onGuildScheduledEventUserRemove { userRemove = it }

        dispatcher.handleEvent(
            DiscordEvent.RATE_LIMITED,
            defaultJson.parseToJsonElement("""{"opcode":8,"retry_after":3.5,"meta":{"guild_id":"g1","nonce":"n1"}}""")
        )
        dispatcher.handleEvent(
            DiscordEvent.GUILD_SCHEDULED_EVENT_USER_ADD,
            defaultJson.parseToJsonElement("""{"guild_scheduled_event_id":"e1","user_id":"u1","guild_id":"g1"}""")
        )
        dispatcher.handleEvent(
            DiscordEvent.GUILD_SCHEDULED_EVENT_USER_REMOVE,
            defaultJson.parseToJsonElement("""{"guild_scheduled_event_id":"e1","user_id":"u2","guild_id":"g1"}""")
        )

        assertEquals(OpCode.REQUEST_GUILD_MEMBERS, rateLimited?.opcode)
        assertEquals(3.5, rateLimited?.retryAfter)
        assertEquals("g1", rateLimited?.guildId)
        assertEquals("n1", rateLimited?.nonce)

        assertEquals(GuildScheduledEventUserEvent("e1", "u1", "g1"), userAdd)
        assertEquals(GuildScheduledEventUserEvent("e1", "u2", "g1"), userRemove)
    }
}
