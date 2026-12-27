package com.jessecorbett.diskord.api.gateway.events

import com.jessecorbett.diskord.api.common.ChannelType
import com.jessecorbett.diskord.api.gateway.model.OpCode
import com.jessecorbett.diskord.util.defaultJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GatewayEventsSerializationTest {

    @Test
    fun testRateLimitedEventDeserialization() {
        val json = """
            {
                "opcode": 8,
                "retry_after": 12.5,
                "meta": {
                    "guild_id": "123456",
                    "nonce": "chunk-nonce-1"
                }
            }
        """.trimIndent()

        val event = defaultJson.decodeFromString(RateLimited.serializer(), json)
        assertEquals(OpCode.REQUEST_GUILD_MEMBERS, event.opcode)
        assertEquals(12.5, event.retryAfter)
        assertEquals("123456", event.guildId)
        assertEquals("chunk-nonce-1", event.nonce)
    }

    @Test
    fun testGuildScheduledEventUserEventDeserialization() {
        val json = """
            {
                "guild_scheduled_event_id": "111",
                "user_id": "222",
                "guild_id": "333"
            }
        """.trimIndent()

        val event = defaultJson.decodeFromString(GuildScheduledEventUserEvent.serializer(), json)
        assertEquals("111", event.guildScheduledEventId)
        assertEquals("222", event.userId)
        assertEquals("333", event.guildId)
    }

    @Test
    fun testPartialPresenceUpdateDeserialization() {
        val json = """{"user": {"id": "42"}}"""
        val presence = defaultJson.decodeFromString(PresenceUpdate.serializer(), json)
        assertEquals("42", presence.user.id)
        assertNull(presence.guildId)
        assertEquals("", presence.status)
        assertEquals(emptyList(), presence.activities)
        assertNull(presence.clientStatus.desktop)
    }

    @Test
    fun testMessageUpdateWithModernFields() {
        val json = """
            {
                "id": "msg1",
                "channel_id": "chan1",
                "guild_id": "guild1",
                "channel_type": 0,
                "flags": 16,
                "application_id": "app1",
                "position": 5,
                "content": "edited"
            }
        """.trimIndent()

        val update = defaultJson.decodeFromString(MessageUpdate.serializer(), json)
        assertEquals("msg1", update.id)
        assertEquals("guild1", update.guildId)
        assertEquals(ChannelType.GUILD_TEXT, update.channelType)
        assertEquals(16, update.flags)
        assertEquals("app1", update.applicationId)
        assertEquals(5, update.position)
    }

    @Test
    fun testGuildMemberAddAndUpdateWithCollectiblesAndNullJoinedAt() {
        val addJson = """
            {
                "user": {
                    "id": "10",
                    "username": "guest",
                    "discriminator": "0",
                    "avatar": null
                },
                "roles": [],
                "joined_at": null,
                "deaf": false,
                "mute": false,
                "guild_id": "99",
                "collectibles": {
                    "nameplate": {
                        "sku_id": "sku1",
                        "asset": "asset1",
                        "label": "Sparkle",
                        "palette": "berry"
                    }
                }
            }
        """.trimIndent()

        val added = defaultJson.decodeFromString(GuildMemberAdd.serializer(), addJson)
        assertNull(added.joinedAt)
        assertEquals("sku1", added.collectibles?.nameplate?.skuId)

        val updateJson = """
            {
                "guild_id": "99",
                "roles": ["r1"],
                "user": {
                    "id": "10",
                    "username": "guest",
                    "discriminator": "0",
                    "avatar": null
                },
                "avatar": null,
                "banner": null,
                "joined_at": null,
                "collectibles": {
                    "nameplate": {
                        "sku_id": "sku2"
                    }
                }
            }
        """.trimIndent()

        val updated = defaultJson.decodeFromString(GuildMemberUpdate.serializer(), updateJson)
        assertEquals("sku2", updated.collectibles?.nameplate?.skuId)
    }

    @Test
    fun testVoiceServerUpdateAndVoiceChannelEffectSend() {
        val voiceServer = defaultJson.decodeFromString(
            VoiceServerUpdate.serializer(),
            """{"token": "tok", "guild_id": "123"}"""
        )
        assertNull(voiceServer.voiceServerHost)

        val effectWithIntSoundId = defaultJson.decodeFromString(
            VoiceChannelEffectSend.serializer(),
            """
            {
                "channel_id": "1",
                "guild_id": "2",
                "user_id": "3",
                "animation_type": 0,
                "sound_id": 42,
                "sound_volume": 0.75
            }
            """.trimIndent()
        )
        assertEquals("42", effectWithIntSoundId.soundId)
        assertEquals(VoiceChannelEffectAnimationType.PREMIUM.code, effectWithIntSoundId.animationType)
        assertEquals(0.75, effectWithIntSoundId.soundVolume)
    }
}
