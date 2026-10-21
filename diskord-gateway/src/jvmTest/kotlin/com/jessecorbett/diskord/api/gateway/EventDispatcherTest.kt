package com.jessecorbett.diskord.api.gateway

import com.jessecorbett.diskord.api.common.Message
import com.jessecorbett.diskord.api.gateway.events.DiscordEvent
import com.jessecorbett.diskord.api.gateway.events.Ready
import com.jessecorbett.diskord.util.defaultJson
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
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
    fun testListenerExceptionIsolation() = runTest {
        val handler = CoroutineExceptionHandler { _, _ -> /* Suppress for test */ }
        val scope = CoroutineScope(SupervisorJob() + handler)
        val dispatcher = EventDispatcher.build(scope)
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
}
