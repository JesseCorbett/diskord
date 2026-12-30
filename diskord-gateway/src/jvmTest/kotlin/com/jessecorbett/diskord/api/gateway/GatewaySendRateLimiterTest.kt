package com.jessecorbett.diskord.api.gateway

import com.jessecorbett.diskord.api.gateway.model.GatewayIntents
import com.jessecorbett.diskord.api.gateway.model.GatewayMessage
import com.jessecorbett.diskord.api.gateway.model.OpCode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

class GatewaySendRateLimiterTest {

    @Test
    fun testNormalEventsThrottleAfterLimitAndResumeAfterWindow() = runBlocking {
        val clock = TestTimeSource()
        val delays = mutableListOf<Duration>()
        val limiter = GatewaySendRateLimiter(
            maxEventsPerWindow = 5,
            reservedControlSlots = 2,
            window = 60.seconds,
            timeSource = clock,
            delayFn = { d ->
                delays += d
                clock += d
            }
        )

        // First 3 normal events (5 - 2 reserved) pass without delay
        repeat(3) { limiter.acquire(OpCode.STATUS_UPDATE) }
        assertTrue(delays.isEmpty())

        // 4th normal event must wait for the 60s window to expire
        limiter.acquire(OpCode.STATUS_UPDATE)
        assertEquals(listOf(60.seconds), delays)
    }

    @Test
    fun testControlFramesBypassThrottleWait() = runBlocking {
        val clock = TestTimeSource()
        val delays = mutableListOf<Duration>()
        val limiter = GatewaySendRateLimiter(
            maxEventsPerWindow = 3,
            reservedControlSlots = 1,
            window = 60.seconds,
            timeSource = clock,
            delayFn = { d ->
                delays += d
                clock += d
            }
        )

        repeat(2) { limiter.acquire(OpCode.STATUS_UPDATE) }
        limiter.acquire(OpCode.HEARTBEAT)
        limiter.acquire(OpCode.IDENTIFY)
        limiter.acquire(OpCode.RESUME)

        assertTrue(delays.isEmpty())
    }

    @Test
    fun testGatewaySessionUpdateVoiceStateSendsOpCode4WithExplicitNullChannel() = runBlocking {
        val sent = mutableListOf<GatewayMessage>()
        val fakeSocket = object : GatewaySocket {
            override val running: Boolean = true
            override val alive: Boolean = true
            override fun updateUrl(newUrl: String) {}
            override fun resetToInitialUrl() {}
            override suspend fun open() {}
            override suspend fun close() {}
            override suspend fun restartConnection(resume: Boolean) {}
            override suspend fun send(gatewayMessage: GatewayMessage) {
                sent += gatewayMessage
            }
        }

        val session = GatewaySession(
            token = "test-token",
            intents = GatewayIntents.NONE,
            shardCount = 1,
            shardNumber = 0,
            eventSink = MutableSharedFlow(),
            socketFactory = { _, _ -> fakeSocket }
        )

        try {
            session.updateVoiceState(guildId = "g1", channelId = null, selfMute = true, selfDeaf = false)
            assertEquals(1, sent.size)
            val msg = sent.single()
            assertEquals(OpCode.VOICE_STATE_UPDATE, msg.opCode)
            val payload = msg.dataPayload!!.jsonObject
            assertEquals("g1", payload["guild_id"]!!.jsonPrimitive.content)
            assertEquals(JsonNull, payload["channel_id"])
            assertEquals(true, payload["self_mute"]!!.jsonPrimitive.boolean)
            assertEquals(false, payload["self_deaf"]!!.jsonPrimitive.boolean)
        } finally {
            session.closeSession()
        }
    }
}
