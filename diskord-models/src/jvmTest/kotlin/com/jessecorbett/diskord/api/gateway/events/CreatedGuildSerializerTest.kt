package com.jessecorbett.diskord.api.gateway.events

import com.jessecorbett.diskord.util.defaultJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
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
}
