package com.jessecorbett.diskord.api.gateway.events

import com.jessecorbett.diskord.util.defaultJson
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CreatedGuildSerializerTest {

    @Test
    fun testDeserializeUnavailableGuild() {
        val json = """
            {
                "id": "123456789",
                "unavailable": true
            }
        """.trimIndent()

        val result = defaultJson.decodeFromString(CreatedGuild.serializer(), json)
        assertIs<UnavailableGuild>(result)
        assertEquals("123456789", result.id)
        assertTrue(result.unavailable)
    }

    @Test
    fun testDeserializeAvailableGuild() {
        val json = """
            {
                "id": "987654321",
                "name": "Diskord Test Guild",
                "icon": null,
                "splash": null,
                "discovery_splash": null,
                "owner_id": "111222333",
                "afk_channel_id": null,
                "afk_timeout": 300,
                "verification_level": 0,
                "default_message_notifications": 0,
                "explicit_content_filter": 0,
                "roles": [],
                "emojis": [],
                "features": [],
                "mfa_level": 0,
                "application_id": null,
                "system_channel_id": null,
                "system_channel_flags": 0,
                "rules_channel_id": null,
                "vanity_url_code": null,
                "description": null,
                "banner": null,
                "premium_tier": 0,
                "preferred_locale": "en-US",
                "public_updates_channel_id": null,
                "nsfw_level": 0,
                "unavailable": false,
                "joined_at": "2024-01-01T00:00:00Z",
                "large": false,
                "member_count": 1,
                "voice_states": [],
                "members": [],
                "channels": [],
                "threads": [],
                "presences": [],
                "stage_instances": []
            }
        """.trimIndent()

        val result = defaultJson.decodeFromString(CreatedGuild.serializer(), json)
        assertIs<AvailableGuild>(result)
        assertEquals("987654321", result.id)
        assertFalse(result.unavailable)
        assertEquals("Diskord Test Guild", result.guild.name)
        assertEquals("111222333", result.guild.ownerId)
        assertEquals("2024-01-01T00:00:00Z", result.extras.joinedAt)
        assertEquals(1, result.extras.memberCount)
    }

    @Test
    fun testRoundTripUnavailableGuild() {
        val original = UnavailableGuild(id = "55555", unavailable = true)
        val encoded = defaultJson.encodeToString(CreatedGuild.serializer(), original)
        val decoded = defaultJson.decodeFromString(CreatedGuild.serializer(), encoded)
        assertIs<UnavailableGuild>(decoded)
        assertEquals("55555", decoded.id)
        assertTrue(decoded.unavailable)
    }

    @Test
    fun testDeserializeGuildDeleteWithoutUnavailableField() {
        val json = """{"id": "123456789"}"""
        val result = defaultJson.decodeFromString(UnavailableGuild.serializer(), json)
        assertEquals("123456789", result.id)
        assertFalse(result.unavailable)
    }

    @Test
    fun testDeserializeAvailableGuildWithPartialPresencesAndStageInstancesAndFlatRoundTrip() {
        val json = """
            {
                "id": "987654321",
                "name": "Diskord Test Guild",
                "icon": null,
                "splash": null,
                "discovery_splash": null,
                "owner_id": "111222333",
                "afk_channel_id": null,
                "afk_timeout": 300,
                "verification_level": 0,
                "default_message_notifications": 0,
                "explicit_content_filter": 0,
                "roles": [],
                "emojis": [],
                "features": [],
                "mfa_level": 0,
                "application_id": null,
                "system_channel_id": null,
                "system_channel_flags": 0,
                "rules_channel_id": null,
                "vanity_url_code": null,
                "description": null,
                "banner": null,
                "premium_tier": 0,
                "preferred_locale": "en-US",
                "public_updates_channel_id": null,
                "nsfw_level": 0,
                "joined_at": "2024-01-01T00:00:00Z",
                "large": false,
                "member_count": 2,
                "voice_states": [],
                "members": [],
                "channels": [],
                "threads": [],
                "presences": [
                    {
                        "user": {"id": "555"},
                        "status": "online",
                        "activities": [
                            {"name": "Game", "type": 0, "buttons": ["Play Now"]}
                        ],
                        "client_status": {"desktop": "online"}
                    }
                ],
                "stage_instances": [
                    {
                        "id": "777",
                        "guild_id": "987654321",
                        "channel_id": "888",
                        "topic": "Live Stage",
                        "privacy_level": 2,
                        "guild_scheduled_event_id": "999"
                    }
                ]
            }
        """.trimIndent()

        val result = defaultJson.decodeFromString(CreatedGuild.serializer(), json)
        assertIs<AvailableGuild>(result)
        assertEquals(1, result.extras.presences.size)
        assertNull(result.extras.presences[0].guildId)
        assertEquals("Play Now", result.extras.presences[0].activities[0].buttons?.get(0)?.label)
        assertEquals("999", result.extras.stageInstances[0].guildScheduledEventId)

        // Verify flat serialization round-trip
        val reencoded = defaultJson.encodeToString(CreatedGuild.serializer(), result)
        val reencodedObj = defaultJson.parseToJsonElement(reencoded).jsonObject
        assertFalse("guild" in reencodedObj, "AvailableGuild should serialize flat, not nested")
        assertEquals("987654321", result.id)
        val roundTripped = defaultJson.decodeFromString(CreatedGuild.serializer(), reencoded)
        assertIs<AvailableGuild>(roundTripped)
        assertEquals("Diskord Test Guild", roundTripped.guild.name)
        assertEquals(2, roundTripped.extras.memberCount)
    }
}
