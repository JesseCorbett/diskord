package com.jessecorbett.diskord.api.gateway.model

import com.jessecorbett.diskord.api.gateway.commands.Identify
import com.jessecorbett.diskord.api.gateway.commands.IdentifyProperties
import com.jessecorbett.diskord.api.gateway.commands.Resume
import com.jessecorbett.diskord.util.defaultJson
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GatewayMessageTest {

    @Test
    fun testOpCodeSerializer() {
        assertEquals(OpCode.DISPATCH, defaultJson.decodeFromString(OpCodeSerializer, "0"))
        assertEquals(OpCode.HEARTBEAT, defaultJson.decodeFromString(OpCodeSerializer, "1"))
        assertEquals(OpCode.IDENTIFY, defaultJson.decodeFromString(OpCodeSerializer, "2"))
        assertEquals(OpCode.STATUS_UPDATE, defaultJson.decodeFromString(OpCodeSerializer, "3"))
        assertEquals(OpCode.VOICE_STATE_UPDATE, defaultJson.decodeFromString(OpCodeSerializer, "4"))
        assertEquals(OpCode.RESUME, defaultJson.decodeFromString(OpCodeSerializer, "6"))
        assertEquals(OpCode.RECONNECT, defaultJson.decodeFromString(OpCodeSerializer, "7"))
        assertEquals(OpCode.REQUEST_GUILD_MEMBERS, defaultJson.decodeFromString(OpCodeSerializer, "8"))
        assertEquals(OpCode.INVALID_SESSION, defaultJson.decodeFromString(OpCodeSerializer, "9"))
        assertEquals(OpCode.HELLO, defaultJson.decodeFromString(OpCodeSerializer, "10"))
        assertEquals(OpCode.HEARTBEAT_ACK, defaultJson.decodeFromString(OpCodeSerializer, "11"))
        assertEquals(OpCode.UNKNOWN, defaultJson.decodeFromString(OpCodeSerializer, "999"))

        assertEquals("1", defaultJson.encodeToString(OpCodeSerializer, OpCode.HEARTBEAT))
    }

    @Test
    fun testGatewayMessageSerialization() {
        val msg = GatewayMessage(
            opCode = OpCode.HEARTBEAT,
            dataPayload = JsonPrimitive(42),
            sequenceNumber = null,
            event = null
        )

        val json = defaultJson.encodeToString(GatewayMessage.serializer(), msg)
        val decoded = defaultJson.decodeFromString(GatewayMessage.serializer(), json)

        assertEquals(OpCode.HEARTBEAT, decoded.opCode)
        assertEquals(JsonPrimitive(42), decoded.dataPayload)
        assertNull(decoded.sequenceNumber)
        assertNull(decoded.event)
    }

    @Test
    fun testGatewayMessageDeserializationWithDispatchEvent() {
        val json = """
            {
                "op": 0,
                "d": {"custom": "payload"},
                "s": 123,
                "t": "MESSAGE_CREATE"
            }
        """.trimIndent()

        val decoded = defaultJson.decodeFromString(GatewayMessage.serializer(), json)
        assertEquals(OpCode.DISPATCH, decoded.opCode)
        assertEquals(123, decoded.sequenceNumber)
        assertEquals("MESSAGE_CREATE", decoded.event)
    }

    @Test
    fun testIdentifyCommandSerialization() {
        val identify = Identify(
            token = "secret-token",
            canCompress = false,
            memberCountThreshold = 100,
            presence = null,
            properties = IdentifyProperties("macOS", "diskord", "diskord"),
            intents = GatewayIntents.ALL
        )

        val json = defaultJson.encodeToString(Identify.serializer(), identify)
        val decoded = defaultJson.decodeFromString(Identify.serializer(), json)

        assertEquals("secret-token", decoded.token)
        assertEquals(100, decoded.memberCountThreshold)
        assertEquals("macOS", decoded.properties.os)
        assertEquals(GatewayIntents.ALL, decoded.intents)
    }

    @Test
    fun testResumeCommandSerialization() {
        val resume = Resume(
            token = "secret-token",
            sessionId = "session-1234",
            sequenceNumber = 42
        )

        val json = defaultJson.encodeToString(Resume.serializer(), resume)
        val decoded = defaultJson.decodeFromString(Resume.serializer(), json)

        assertEquals("secret-token", decoded.token)
        assertEquals("session-1234", decoded.sessionId)
        assertEquals(42, decoded.sequenceNumber)
    }

    @Test
    fun testUserStatusActivitySerialization() {
        val activity = UserStatusActivity(
            name = "Kotlin Multiplatform",
            type = ActivityType.GAME,
            details = "Coding"
        )

        val json = defaultJson.encodeToString(UserStatusActivity.serializer(), activity)
        val decoded = defaultJson.decodeFromString(UserStatusActivity.serializer(), json)

        assertEquals("Kotlin Multiplatform", decoded.name)
        assertEquals(ActivityType.GAME, decoded.type)
        assertEquals("Coding", decoded.details)
    }

    @Test
    fun testActivityTypeSerializationAndFallback() {
        assertEquals(ActivityType.GAME, defaultJson.decodeFromString(ActivityTypeSerializer, "0"))
        assertEquals(ActivityType.STREAMING, defaultJson.decodeFromString(ActivityTypeSerializer, "1"))
        assertEquals(ActivityType.LISTENING, defaultJson.decodeFromString(ActivityTypeSerializer, "2"))
        assertEquals(ActivityType.CUSTOM_STATUS, defaultJson.decodeFromString(ActivityTypeSerializer, "4"))
        assertEquals(ActivityType.COMPETING, defaultJson.decodeFromString(ActivityTypeSerializer, "5"))
        assertEquals(ActivityType.UNKNOWN, defaultJson.decodeFromString(ActivityTypeSerializer, "99"))

        assertEquals("0", defaultJson.encodeToString(ActivityTypeSerializer, ActivityType.GAME))
    }
}
