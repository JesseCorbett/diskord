package com.jessecorbett.diskord.api.common

import kotlin.test.Test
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
    }

    @Test
    fun `should handle removing permissions`() {
        var permissions = Permissions.ALL
        Permission.values().forEach {
            assertTrue(it in permissions)
        }

        permissions -= Permissions.of(Permission.READ_MESSAGE_HISTORY, Permission.ADMINISTRATOR)
        Permission.values().forEach {
            if (it in arrayOf(Permission.READ_MESSAGE_HISTORY, Permission.ADMINISTRATOR)) {
                assertFalse(it in permissions)
            } else {
                assertTrue(it in permissions)
            }
        }

        permissions -= Permissions.of(Permission.SEND_MESSAGES)
        Permission.values().forEach {
            if (it in arrayOf(Permission.SEND_MESSAGES, Permission.READ_MESSAGE_HISTORY, Permission.ADMINISTRATOR)) {
                assertFalse(it in permissions)
            } else {
                assertTrue(it in permissions)
            }
        }
    }
}
