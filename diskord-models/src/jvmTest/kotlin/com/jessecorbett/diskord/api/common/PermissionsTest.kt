package com.jessecorbett.diskord.api.common

import com.jessecorbett.diskord.util.defaultJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PermissionsTest {
    @Test
    fun `administrator should have all permissions`() {
        val permissions = Permissions.of(Permission.ADMINISTRATOR)

        assertTrue(Permission.ADMINISTRATOR in permissions)
        assertTrue(Permission.VIEW_AUDIT_LOG in permissions)
        assertTrue(Permission.MANAGE_CHANNELS in permissions)
        assertTrue(Permission.READ_MESSAGE_HISTORY in permissions)
    }

    @Test
    fun `should handle roles which have certain permissions`() {
        val permissions = Permissions.of(Permission.READ_MESSAGE_HISTORY, Permission.KICK_MEMBERS)

        assertTrue(Permission.READ_MESSAGE_HISTORY in permissions)
        assertTrue(Permission.KICK_MEMBERS in permissions)
        assertFalse(Permission.BAN_MEMBERS in permissions)
    }

    @Test
    fun `should handle adding permissions`() {
        var permissions = Permissions.of(Permission.ADD_REACTIONS) + Permissions.of(Permission.READ_MESSAGE_HISTORY)

        assertTrue(Permission.ADD_REACTIONS in permissions)
        assertTrue(Permission.READ_MESSAGE_HISTORY in permissions)
        assertFalse(Permission.BAN_MEMBERS in permissions)

        permissions += Permission.BAN_MEMBERS
        assertTrue(Permission.BAN_MEMBERS in permissions)

        val withCollection = Permissions.NONE + listOf(Permission.PIN_MESSAGES, Permission.BYPASS_SLOWMODE)
        assertTrue(Permission.PIN_MESSAGES in withCollection)
        assertTrue(Permission.BYPASS_SLOWMODE in withCollection)
    }

    @Test
    fun `should handle removing permissions`() {
        var permissions = Permissions.ALL
        Permission.entries.forEach {
            assertTrue(it in permissions)
        }

        permissions -= Permissions.of(Permission.READ_MESSAGE_HISTORY, Permission.ADMINISTRATOR)
        Permission.entries.forEach {
            if (it in arrayOf(Permission.READ_MESSAGE_HISTORY, Permission.ADMINISTRATOR)) {
                assertFalse(it in permissions)
            } else {
                assertTrue(it in permissions)
            }
        }

        permissions -= Permissions.of(Permission.SEND_MESSAGES)
        Permission.entries.forEach {
            if (it in arrayOf(Permission.SEND_MESSAGES, Permission.READ_MESSAGE_HISTORY, Permission.ADMINISTRATOR)) {
                assertFalse(it in permissions)
            } else {
                assertTrue(it in permissions)
            }
        }

        val removedCollection = Permissions.of(Permission.PIN_MESSAGES, Permission.SET_VOICE_CHANNEL_STATUS) -
            listOf(Permission.PIN_MESSAGES)
        assertFalse(Permission.PIN_MESSAGES in removedCollection)
        assertTrue(Permission.SET_VOICE_CHANNEL_STATUS in removedCollection)
    }

    @Test
    fun `empty of returns NONE and serializer uses decimal string`() {
        assertEquals(Permissions.NONE, Permissions.of())
        val perms = Permissions.of(Permission.SET_VOICE_CHANNEL_STATUS, Permission.PIN_MESSAGES, Permission.BYPASS_SLOWMODE)
        val encoded = defaultJson.encodeToString(Permissions.serializer(), perms)
        assertEquals("\"${perms.value}\"", encoded)
        assertEquals(perms, defaultJson.decodeFromString(Permissions.serializer(), encoded))
        assertEquals(perms, defaultJson.decodeFromString(Permissions.serializer(), perms.value.toString()))
    }
}
