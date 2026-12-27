package com.jessecorbett.diskord.api.gateway

import com.jessecorbett.diskord.api.common.UserStatus
import com.jessecorbett.diskord.api.gateway.commands.RequestGuildMembers
import com.jessecorbett.diskord.api.gateway.events.DiscordEvent
import com.jessecorbett.diskord.api.gateway.model.GatewayIntent
import com.jessecorbett.diskord.api.gateway.model.GatewayIntents
import com.jessecorbett.diskord.api.gateway.model.GatewayMessage
import com.jessecorbett.diskord.api.gateway.model.OpCode
import com.jessecorbett.diskord.util.defaultJson
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class GatewaySessionLifecycleTest {

    private class FakeGatewaySocket(
        initialUrl: String,
        val emitMessage: suspend (GatewayMessage) -> Unit,
        val onDisconnect: suspend (WebSocketCloseCode?, Short?, Throwable?) -> Unit
    ) : GatewaySocket {
        val initialGatewayUrl: String = initialUrl
        var currentUrl: String = initialUrl
            private set
        override var running: Boolean = false
            private set
        override var alive: Boolean = false
            private set

        val sentMessages: MutableList<GatewayMessage> = mutableListOf()
        val restartCalls: MutableList<Boolean> = mutableListOf()
        var closeCalled: Boolean = false
            private set

        override fun updateUrl(newUrl: String) {
            currentUrl = newUrl
        }

        override fun resetToInitialUrl() {
            currentUrl = initialGatewayUrl
        }

        override suspend fun open() {
            running = true
            alive = true
        }

        override suspend fun close() {
            running = false
            alive = false
            closeCalled = true
        }

        override suspend fun restartConnection(resume: Boolean) {
            restartCalls += resume
        }

        override suspend fun send(gatewayMessage: GatewayMessage) {
            sentMessages += gatewayMessage
        }
    }

    private fun readyPayload(
        sessionId: String = "sess-1",
        resumeUrl: String = "wss://gateway-us-east1-b.discord.gg/"
    ) = defaultJson.parseToJsonElement(
        """
        {
            "v": 10,
            "user": {"id": "1", "username": "bot", "discriminator": "0", "avatar": null},
            "guilds": [],
            "session_id": "$sessionId",
            "resume_gateway_url": "$resumeUrl"
        }
        """.trimIndent()
    )

    private fun helloMessage(intervalMs: Long = 10_000L) = GatewayMessage(
        opCode = OpCode.HELLO,
        dataPayload = defaultJson.parseToJsonElement("""{"heartbeat_interval": $intervalMs}""")
    )

    @Test
    fun testBuildGatewayUrlHandlesTrailingSlashAndParams() {
        val withSlash = SocketManager.buildGatewayUrl("wss://gateway.discord.gg/")
        assertEquals("wss", withSlash.protocol.name)
        assertEquals("gateway.discord.gg", withSlash.host)
        assertEquals("10", withSlash.parameters["v"])
        assertEquals("json", withSlash.parameters["encoding"])

        val bareHost = SocketManager.buildGatewayUrl("gateway-us-east1-b.discord.gg")
        assertEquals("wss", bareHost.protocol.name)
        assertEquals("gateway-us-east1-b.discord.gg", bareHost.host)
        assertEquals("10", bareHost.parameters["v"])
        assertEquals("json", bareHost.parameters["encoding"])

        val resumeUrl = SocketManager.buildGatewayUrl("wss://gateway-us-east1-b.discord.gg/?v=9")
        assertEquals("gateway-us-east1-b.discord.gg", resumeUrl.host)
        assertEquals("10", resumeUrl.parameters["v"])
        assertEquals("json", resumeUrl.parameters["encoding"])
    }

    @Test
    fun testIdentifyHeartbeatAckAndZombieDetection() = runTest {
        val scheduler = testScheduler
        val testDispatcher = StandardTestDispatcher(scheduler)
        lateinit var socket: FakeGatewaySocket
        val eventSink = MutableSharedFlow<GatewayDispatchEvent>(extraBufferCapacity = 64)

        val session = GatewaySession(
            token = "test-token",
            intents = GatewayIntents.of(GatewayIntent.GUILDS),
            shardCount = 1,
            shardNumber = 0,
            eventSink = eventSink,
            socketFactory = { emit, onDisc ->
                FakeGatewaySocket("wss://gateway.discord.gg/", emit, onDisc).also { socket = it }
            },
            heartbeatDispatcher = testDispatcher,
            dispatchDispatcher = testDispatcher,
            jitterProvider = { 0.5 }
        )

        session.startSession()
        socket.emitMessage(helloMessage(10_000L))

        // First message should be IDENTIFY with properties present and null optional fields omitted
        assertEquals(1, socket.sentMessages.size)
        val identifyMsg = socket.sentMessages[0]
        assertEquals(OpCode.IDENTIFY, identifyMsg.opCode)
        val identifyJson = identifyMsg.dataPayload!!.jsonObject
        assertTrue("properties" in identifyJson)
        assertFalse("presence" in identifyJson)
        assertFalse("capabilities" in identifyJson)

        // Advance to jitter point (5000ms) -> first heartbeat sent with null seq
        advanceTimeBy(5_000L)
        runCurrent()
        assertEquals(2, socket.sentMessages.size)
        assertEquals(OpCode.HEARTBEAT, socket.sentMessages[1].opCode)
        assertEquals(JsonNull, socket.sentMessages[1].dataPayload)

        // Acknowledge first heartbeat
        socket.emitMessage(GatewayMessage(OpCode.HEARTBEAT_ACK))

        // Advance full interval (10000ms) -> second heartbeat sent, no zombie reconnect
        advanceTimeBy(10_000L)
        runCurrent()
        assertEquals(3, socket.sentMessages.size)
        assertEquals(OpCode.HEARTBEAT, socket.sentMessages[2].opCode)
        assertTrue(socket.restartCalls.isEmpty())

        // Do NOT send HEARTBEAT_ACK -> next interval detects zombied connection and closes with resume = true
        advanceTimeBy(10_000L)
        runCurrent()
        assertEquals(listOf(true), socket.restartCalls)

        session.closeSession()
    }

    @Test
    fun testReconnectAndInvalidSessionResumableVsNonResumable() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        lateinit var socket: FakeGatewaySocket
        val eventSink = MutableSharedFlow<GatewayDispatchEvent>(extraBufferCapacity = 64)

        val session = GatewaySession(
            token = "test-token",
            intents = GatewayIntents.of(GatewayIntent.GUILDS),
            shardCount = 1,
            shardNumber = 0,
            eventSink = eventSink,
            socketFactory = { emit, onDisc ->
                FakeGatewaySocket("wss://gateway.discord.gg/", emit, onDisc).also { socket = it }
            },
            heartbeatDispatcher = testDispatcher,
            dispatchDispatcher = testDispatcher,
            jitterProvider = { 0.5 }
        )

        session.startSession()
        socket.emitMessage(helloMessage(40_000L))
        socket.emitMessage(
            GatewayMessage(
                opCode = OpCode.DISPATCH,
                dataPayload = readyPayload("sess-abc", "wss://resume.discord.gg/"),
                sequenceNumber = 42,
                event = DiscordEvent.READY.name
            )
        )
        runCurrent()
        assertEquals("wss://resume.discord.gg/", socket.currentUrl)

        // Dispatch with null sequence number must NOT clear cached seq
        socket.emitMessage(
            GatewayMessage(
                opCode = OpCode.DISPATCH,
                dataPayload = defaultJson.parseToJsonElement("{}"),
                sequenceNumber = null,
                event = DiscordEvent.RESUMED.name
            )
        )

        // Server Op 1 Heartbeat request -> replies immediately with seq 42
        socket.emitMessage(GatewayMessage(OpCode.HEARTBEAT))
        assertEquals(OpCode.HEARTBEAT, socket.sentMessages.last().opCode)
        assertEquals(42, socket.sentMessages.last().dataPayload?.jsonPrimitive?.int)

        // Op 7 Reconnect -> restarts with resume = true and keeps resume URL
        socket.emitMessage(GatewayMessage(OpCode.RECONNECT))
        assertEquals(listOf(true), socket.restartCalls)
        assertEquals("wss://resume.discord.gg/", socket.currentUrl)

        // On reconnect HELLO -> sends RESUME with sess-abc & seq 42
        socket.emitMessage(helloMessage(40_000L))
        val resumeMsg = socket.sentMessages.last()
        assertEquals(OpCode.RESUME, resumeMsg.opCode)
        assertEquals("sess-abc", resumeMsg.dataPayload?.jsonObject?.get("session_id")?.jsonPrimitive?.content)
        assertEquals(42, resumeMsg.dataPayload?.jsonObject?.get("seq")?.jsonPrimitive?.int)

        // Op 9 Invalid Session (d = true) -> restarts with resume = true
        socket.emitMessage(GatewayMessage(OpCode.INVALID_SESSION, JsonPrimitive(true)))
        assertEquals(listOf(true, true), socket.restartCalls)

        // Op 9 Invalid Session (d = false) -> clears session, resets URL, restarts with resume = false
        socket.emitMessage(GatewayMessage(OpCode.INVALID_SESSION, JsonPrimitive(false)))
        assertEquals(listOf(true, true, false), socket.restartCalls)
        assertEquals("wss://gateway.discord.gg/", socket.currentUrl)

        // Next HELLO must send IDENTIFY (not RESUME)
        socket.emitMessage(helloMessage(40_000L))
        assertEquals(OpCode.IDENTIFY, socket.sentMessages.last().opCode)

        session.closeSession()
    }

    @Test
    fun testSessionInvalidatingCloseCodesResetSessionAndUrl() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        lateinit var socket: FakeGatewaySocket
        val eventSink = MutableSharedFlow<GatewayDispatchEvent>(extraBufferCapacity = 64)

        val session = GatewaySession(
            token = "test-token",
            intents = GatewayIntents.of(GatewayIntent.GUILDS),
            shardCount = 1,
            shardNumber = 0,
            eventSink = eventSink,
            socketFactory = { emit, onDisc ->
                FakeGatewaySocket("wss://gateway.discord.gg/", emit, onDisc).also { socket = it }
            },
            heartbeatDispatcher = testDispatcher,
            dispatchDispatcher = testDispatcher,
            jitterProvider = { 0.5 }
        )

        session.startSession()
        socket.emitMessage(helloMessage(40_000L))
        socket.emitMessage(
            GatewayMessage(
                opCode = OpCode.DISPATCH,
                dataPayload = readyPayload("sess-xyz", "wss://resume.discord.gg/"),
                sequenceNumber = 7,
                event = DiscordEvent.READY.name
            )
        )
        runCurrent()
        assertEquals("wss://resume.discord.gg/", socket.currentUrl)

        // 4000 Unknown Error -> resumable, preserves resume URL & session
        socket.onDisconnect(WebSocketCloseCode.UNKNOWN_ERROR, 4000, null)
        assertEquals("wss://resume.discord.gg/", socket.currentUrl)

        // 4009 Session Timed Out -> invalidates session and resets URL
        socket.onDisconnect(WebSocketCloseCode.SESSION_TIMEOUT, 4009, null)
        assertEquals("wss://gateway.discord.gg/", socket.currentUrl)

        // Next HELLO must IDENTIFY
        socket.emitMessage(helloMessage(40_000L))
        assertEquals(OpCode.IDENTIFY, socket.sentMessages.last().opCode)

        session.closeSession()
    }

    @Test
    fun testUnknownOpCodeIgnoredAndSlowListenerDoesNotBlockHeartbeatAck() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        lateinit var socket: FakeGatewaySocket
        val eventSink = MutableSharedFlow<GatewayDispatchEvent>(extraBufferCapacity = 64)
        val blocker = CompletableDeferred<Unit>()
        var handlerCompleted = false

        val session = GatewaySession(
            token = "test-token",
            intents = GatewayIntents.of(GatewayIntent.GUILDS),
            shardCount = 1,
            shardNumber = 0,
            eventSink = eventSink,
            socketFactory = { emit, onDisc ->
                FakeGatewaySocket("wss://gateway.discord.gg/", emit, onDisc).also { socket = it }
            },
            heartbeatDispatcher = testDispatcher,
            dispatchDispatcher = testDispatcher,
            jitterProvider = { 0.5 }
        )

        val collectJob = launch(testDispatcher) {
            session.events.collect { dispatch ->
                if (dispatch.event == DiscordEvent.READY) {
                    blocker.await()
                    handlerCompleted = true
                }
            }
        }
        runCurrent()

        session.startSession()
        socket.emitMessage(helloMessage(10_000L))

        // Unknown opcode should be ignored without throwing
        socket.emitMessage(GatewayMessage(OpCode.UNKNOWN))

        // Dispatch READY whose listener blocks on `blocker` — emitMessage must return immediately!
        socket.emitMessage(
            GatewayMessage(
                opCode = OpCode.DISPATCH,
                dataPayload = readyPayload(),
                sequenceNumber = 1,
                event = DiscordEvent.READY.name
            )
        )
        assertFalse(handlerCompleted)

        // Heartbeat fires and ACK can still be processed while listener is blocked
        advanceTimeBy(5_000L)
        runCurrent()
        socket.emitMessage(GatewayMessage(OpCode.HEARTBEAT_ACK))
        advanceTimeBy(10_000L)
        runCurrent()
        assertTrue(socket.restartCalls.isEmpty())

        blocker.complete(Unit)
        runCurrent()
        assertTrue(handlerCompleted)

        // Verify setStatus (Long epoch ms) and requestGuildMembers (omit nulls)
        session.setStatus(UserStatus.IDLE, isAfk = true, idleTime = 1_735_300_000_000L)
        val statusMsg = socket.sentMessages.last()
        assertEquals(OpCode.STATUS_UPDATE, statusMsg.opCode)
        assertEquals("1735300000000", statusMsg.dataPayload?.jsonObject?.get("since")?.jsonPrimitive?.content)

        session.requestGuildMembers(RequestGuildMembers(snowflakeId = "g1", userIds = listOf("u1")))
        val reqMsg = socket.sentMessages.last()
        assertEquals(OpCode.REQUEST_GUILD_MEMBERS, reqMsg.opCode)
        assertFalse("query" in reqMsg.dataPayload!!.jsonObject)

        collectJob.cancel()
        session.closeSession()
        assertTrue(socket.closeCalled)
    }
}
