package com.jessecorbett.diskord.api.common

import com.jessecorbett.diskord.util.defaultJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

import kotlin.test.assertNotNull

class RoleTagsTest {

    @Test
    fun testRoleTagsDeserializationWithNullMarker() {
        val json = """
            {
                "id": "123456789",
                "name": "Booster",
                "color": 0,
                "hoist": true,
                "position": 5,
                "permissions": "0",
                "managed": false,
                "mentionable": true,
                "tags": {
                    "premium_subscriber": null,
                    "bot_id": "987654321"
                }
            }
        """.trimIndent()

        val role = defaultJson.decodeFromString(Role.serializer(), json)
        assertEquals("123456789", role.id)
        val tags = assertNotNull(role.tags)
        assertEquals("987654321", tags.botId)
        assertTrue(tags.isPremiumSubscriber)
        assertFalse(tags.isAvailableForPurchase)
        assertFalse(tags.isGuildConnections)
    }

    @Test
    fun testRoleTagsWithoutTags() {
        val json = """
            {
                "id": "123456789",
                "name": "Member",
                "color": 0,
                "hoist": false,
                "position": 1,
                "permissions": "0",
                "managed": false,
                "mentionable": false
            }
        """.trimIndent()

        val role = defaultJson.decodeFromString(Role.serializer(), json)
        assertEquals("Member", role.name)
        assertEquals(null, role.tags)
    }
}
