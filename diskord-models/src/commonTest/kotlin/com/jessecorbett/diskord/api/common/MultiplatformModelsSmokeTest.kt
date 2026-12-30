package com.jessecorbett.diskord.api.common

import com.jessecorbett.diskord.api.common.audit.AuditLogChange
import com.jessecorbett.diskord.api.common.audit.RoleAllowChange
import com.jessecorbett.diskord.api.common.audit.RoleDenyChange
import com.jessecorbett.diskord.api.gateway.model.GatewayIntent
import com.jessecorbett.diskord.api.gateway.model.GatewayIntents
import com.jessecorbett.diskord.util.defaultJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class MultiplatformModelsSmokeTest {

    @Test
    fun testPermissionsAndIntentsAcrossTargets() {
        val perms = Permissions.of(Permission.VIEW_CHANNEL, Permission.SEND_MESSAGES)
        assertTrue(Permission.VIEW_CHANNEL in perms)
        assertTrue(Permission.SEND_MESSAGES in perms)

        val intents = GatewayIntents.of(GatewayIntent.GUILDS, GatewayIntent.GUILD_MESSAGES)
        assertTrue(GatewayIntent.GUILDS in intents)
        assertTrue(GatewayIntent.GUILD_MESSAGES in intents)
    }

    @Test
    fun testAuditLogRoleAllowAndDenyDeserializeAsPermissions() {
        val allowJson = """{"key":"allow","old_value":"1024","new_value":"3072"}"""
        val allow = defaultJson.decodeFromString(AuditLogChange.serializer(), allowJson)
        assertIs<RoleAllowChange>(allow)
        assertEquals(Permissions.of(Permission.VIEW_CHANNEL), allow.oldAllow)
        assertEquals(Permissions.of(Permission.VIEW_CHANNEL, Permission.SEND_MESSAGES), allow.newAllow)

        val denyJson = """{"key":"deny","old_value":"0","new_value":"2048"}"""
        val deny = defaultJson.decodeFromString(AuditLogChange.serializer(), denyJson)
        assertIs<RoleDenyChange>(deny)
        assertEquals(Permissions.NONE, deny.oldDeny)
        assertEquals(Permissions.of(Permission.SEND_MESSAGES), deny.newDeny)
    }
}
