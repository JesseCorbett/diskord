package com.jessecorbett.diskord.api.gateway.model

import com.jessecorbett.diskord.api.common.UserStatus
import com.jessecorbett.diskord.api.gateway.commands.Identify
import com.jessecorbett.diskord.api.gateway.commands.IdentifyProperties
import com.jessecorbett.diskord.api.gateway.commands.IdentifyShard
import com.jessecorbett.diskord.api.gateway.commands.RequestGuildMembers
import com.jessecorbett.diskord.api.gateway.commands.Resume
import com.jessecorbett.diskord.api.gateway.commands.UpdateStatus
import com.jessecorbett.diskord.util.defaultJson
import com.jessecorbett.diskord.util.omitNullsJson
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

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
        assertEquals(OpCode.REQUEST_SOUNDBOARD_SOUNDS, defaultJson.decodeFromString(OpCodeSerializer, "31"))
        assertEquals(OpCode.REQUEST_CHANNEL_INFO, defaultJson.decodeFromString(OpCodeSerializer, "43"))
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

    @Test
    fun testHeartbeatAckWithoutDataPayloadDeserializes() {
        val decoded = defaultJson.decodeFromString(GatewayMessage.serializer(), """{"op": 11}""")
        assertEquals(OpCode.HEARTBEAT_ACK, decoded.opCode)
        assertNull(decoded.dataPayload)
        assertNull(decoded.sequenceNumber)
        assertNull(decoded.event)
    }

    @Test
    fun testActivityButtonsDeserializeBothStringAndObjectFormats() {
        val receivedJson = """
            {
                "name": "Spotify",
                "type": 2,
                "buttons": ["Listen on Spotify", "View Profile"],
                "assets": {
                    "large_image": "spotify:abc",
                    "large_text": "Album",
                    "large_url": "https://example.com/large",
                    "small_image": "spotify:def",
                    "small_text": "Artist",
                    "small_url": "https://example.com/small",
                    "invite_cover_image": "cover_123"
                }
            }
        """.trimIndent()

        val received = defaultJson.decodeFromString(UserStatusActivity.serializer(), receivedJson)
        assertEquals(2, received.buttons?.size)
        assertEquals(ActivityButton("Listen on Spotify", null), received.buttons?.get(0))
        assertEquals(ActivityButton("View Profile", null), received.buttons?.get(1))
        assertEquals("https://example.com/large", received.assets?.largeUrl)
        assertEquals("https://example.com/small", received.assets?.smallUrl)
        assertEquals("cover_123", received.assets?.inviteCoverImage)

        val outgoing = UserStatusActivity(
            name = "My App",
            type = ActivityType.GAME,
            buttons = listOf(ActivityButton("Visit", "https://example.com"))
        )
        val encoded = defaultJson.encodeToString(UserStatusActivity.serializer(), outgoing)
        val roundTripped = defaultJson.decodeFromString(UserStatusActivity.serializer(), encoded)
        assertEquals(listOf(ActivityButton("Visit", "https://example.com")), roundTripped.buttons)
    }

    @Test
    fun testUpdateStatusUsesLongIdleSinceAndPreservesNull() {
        val epochMs = 1_735_300_000_000L
        val status = UpdateStatus(
            idleSince = epochMs,
            activities = emptyList(),
            status = UserStatus.IDLE,
            isAfk = true
        )
        val encoded = defaultJson.encodeToString(UpdateStatus.serializer(), status)
        val decoded = defaultJson.decodeFromString(UpdateStatus.serializer(), encoded)
        assertEquals(epochMs, decoded.idleSince)

        val notIdle = UpdateStatus(idleSince = null, activities = emptyList(), status = UserStatus.ONLINE, isAfk = false)
        val notIdleObj = defaultJson.encodeToJsonElement(notIdle).jsonObject
        assertEquals(JsonNull, notIdleObj["since"])
    }

    @Test
    fun testIdentifyShardAndRequestGuildMembersWithOmitNullsJson() {
        val identifyShard = IdentifyShard(
            token = "tok",
            shard = listOf(0, 1),
            intents = GatewayIntents.of(GatewayIntent.GUILDS)
        )
        val identifyObj = omitNullsJson.encodeToJsonElement(identifyShard).jsonObject
        assertTrue("properties" in identifyObj, "Required properties must be encoded even with omitNullsJson")
        assertFalse("presence" in identifyObj)
        assertFalse("capabilities" in identifyObj)

        val req = RequestGuildMembers(snowflakeId = "12345", userIds = listOf("999"))
        val reqObj = omitNullsJson.encodeToJsonElement(req).jsonObject
        assertTrue("guild_id" in reqObj)
        assertTrue("user_ids" in reqObj)
        assertFalse("query" in reqObj)
        assertFalse("limit" in reqObj)
        assertFalse("nonce" in reqObj)
    }
}
