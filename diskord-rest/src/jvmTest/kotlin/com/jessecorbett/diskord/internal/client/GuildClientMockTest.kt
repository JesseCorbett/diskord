package com.jessecorbett.diskord.internal.client

import com.jessecorbett.diskord.api.DiscordUserType
import com.jessecorbett.diskord.api.common.Permission
import com.jessecorbett.diskord.api.common.audit.AuditLogActionType
import com.jessecorbett.diskord.api.guild.GuildClient
import com.jessecorbett.diskord.api.guild.GuildPosition
import com.jessecorbett.diskord.api.guild.PatchGuild
import com.jessecorbett.diskord.api.guild.PatchGuildMember
import com.jessecorbett.diskord.api.guild.PatchGuildMemberNickname
import com.jessecorbett.diskord.api.guild.PatchWelcomeScreen
import io.ktor.client.engine.mock.*
import io.ktor.http.*
import io.ktor.http.content.*
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GuildClientMockTest {

    private val sampleMemberJson = """
        {
            "user": {
                "id": "user_1",
                "username": "tester",
                "discriminator": "0",
                "avatar": null
            },
            "nick": "New Nick",
            "roles": [],
            "joined_at": "2024-01-01T00:00:00Z",
            "deaf": false,
            "mute": false
        }
    """.trimIndent()

    @Test
    fun testChangeMemberNicknameWithPathAndReason() = runTest {
        var requestedPath: String? = null
        var requestedMethod: HttpMethod? = null
        var auditLogReason: String? = null

        val engine = MockEngine { request ->
            requestedPath = request.url.fullPath
            requestedMethod = request.method
            auditLogReason = request.headers["X-Audit-Log-Reason"]
            respond(
                content = sampleMemberJson,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val guildClient = GuildClient("guild_123", restClient)

        val updated = guildClient.changeMemberNickname(
            PatchGuildMemberNickname("New Nick"),
            reason = "Role promotion"
        )

        assertEquals("/api/v10/guilds/guild_123/members/@me", requestedPath)
        assertEquals(HttpMethod.Patch, requestedMethod)
        assertEquals("Role%20promotion", auditLogReason)
        assertEquals("New Nick", updated.nickname)
    }

    @Test
    fun testUpdateMemberWithReason() = runTest {
        var requestedPath: String? = null
        var requestedMethod: HttpMethod? = null
        var auditLogReason: String? = null

        val engine = MockEngine { request ->
            requestedPath = request.url.fullPath
            requestedMethod = request.method
            auditLogReason = request.headers["X-Audit-Log-Reason"]
            respond(
                content = sampleMemberJson,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val guildClient = GuildClient("guild_123", restClient)

        val updated = guildClient.updateMember("user_456", PatchGuildMember(nickname = "Moderated"), reason = "Inappropriate name")

        assertEquals("/api/v10/guilds/guild_123/members/user_456", requestedPath)
        assertEquals(HttpMethod.Patch, requestedMethod)
        assertEquals("Inappropriate%20name", auditLogReason)
        assertEquals("New Nick", updated.nickname)
    }

    @Test
    fun testRemoveMemberWithAuditLogReason() = runTest {
        var requestedPath: String? = null
        var requestedMethod: HttpMethod? = null
        var auditLogReason: String? = null

        val engine = MockEngine { request ->
            requestedPath = request.url.fullPath
            requestedMethod = request.method
            auditLogReason = request.headers["X-Audit-Log-Reason"]
            respond(
                content = "",
                status = HttpStatusCode.NoContent
            )
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val guildClient = GuildClient("guild_123", restClient)

        guildClient.removeMember("user_456", reason = "Broke server rules")

        assertEquals("/api/v10/guilds/guild_123/members/user_456", requestedPath)
        assertEquals(HttpMethod.Delete, requestedMethod)
        assertEquals("Broke%20server%20rules", auditLogReason)
    }

    @Test
    fun testRemoveMemberWithoutReasonDoesNotSendHeader() = runTest {
        var auditLogReason: String? = null

        val engine = MockEngine { request ->
            auditLogReason = request.headers["X-Audit-Log-Reason"]
            respond(
                content = "",
                status = HttpStatusCode.NoContent
            )
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val guildClient = GuildClient("guild_123", restClient)

        guildClient.removeMember("user_456")
        assertNull(auditLogReason)
    }

    @Test
    fun testVoiceStateEndpoints() = runTest {
        val sampleVoiceStateJson = """
            {
                "guild_id": "guild_123",
                "channel_id": "chan_voice_1",
                "user_id": "user_456",
                "session_id": "sess_abc",
                "deaf": false,
                "mute": false,
                "self_deaf": false,
                "self_mute": false,
                "self_video": false,
                "suppress": false,
                "request_to_speak_timestamp": "2024-01-01T00:00:00Z"
            }
        """.trimIndent()

        var requestedPath: String? = null
        var requestedMethod: HttpMethod? = null

        val engine = MockEngine { request ->
            requestedPath = request.url.fullPath
            requestedMethod = request.method
            if (request.method == HttpMethod.Get) {
                respond(
                    content = sampleVoiceStateJson,
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            } else {
                respond(content = "", status = HttpStatusCode.NoContent)
            }
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val guildClient = GuildClient("guild_123", restClient)

        val myState = guildClient.getCurrentUserVoiceState()
        assertEquals("/api/v10/guilds/guild_123/voice-states/@me", requestedPath)
        assertEquals(HttpMethod.Get, requestedMethod)
        assertEquals("user_456", myState.userId)
        assertEquals("2024-01-01T00:00:00Z", myState.requestToSpeakTimestamp)

        val userState = guildClient.getUserVoiceState("user_789")
        assertEquals("/api/v10/guilds/guild_123/voice-states/user_789", requestedPath)
        assertEquals(HttpMethod.Get, requestedMethod)

        guildClient.modifyCurrentUserVoiceState(com.jessecorbett.diskord.api.guild.ModifyCurrentUserVoiceState(suppress = true))
        assertEquals("/api/v10/guilds/guild_123/voice-states/@me", requestedPath)
        assertEquals(HttpMethod.Patch, requestedMethod)

        guildClient.modifyUserVoiceState("user_789", com.jessecorbett.diskord.api.guild.ModifyUserVoiceState(channelId = "chan_voice_1", suppress = false))
        assertEquals("/api/v10/guilds/guild_123/voice-states/user_789", requestedPath)
        assertEquals(HttpMethod.Patch, requestedMethod)
    }

    @Test
    fun testAuditLogActionTypeCodeAndVanityUrlAndPermissions() = runTest {
        val requestedPaths = mutableListOf<String>()

        val engine = MockEngine { request ->
            requestedPaths += request.url.fullPath
            when {
                request.url.fullPath.contains("/audit-logs") -> respond(
                    content = """{"audit_log_entries": [], "users": [], "webhooks": []}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
                request.url.fullPath.endsWith("/vanity-url") -> respond(
                    content = """{"code": null, "uses": 0}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
                request.url.fullPath.contains("/permissions/") -> respond(
                    content = """{"permissions": "4503599627370496"}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
                request.url.fullPath.endsWith("/threads/active") -> respond(
                    content = """{"threads": [], "members": []}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
                request.url.fullPath.endsWith("/widget.json") -> respond(
                    content = """{"id": "guild_123", "name": "Test", "instant_invite": null, "channels": [], "members": [], "presence_count": 3}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
                else -> respond(
                    content = """{"description": "Welcome!", "welcome_channels": []}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            }
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val guildClient = GuildClient("guild_123", restClient)

        guildClient.getAuditLog(actionType = AuditLogActionType.MEMBER_BAN_ADD, limit = 10)
        assertEquals("/api/v10/guilds/guild_123/audit-logs?limit=10&action_type=22", requestedPaths.last())

        val vanity = guildClient.getVanityUrl()
        assertNull(vanity.code)
        assertEquals(0, vanity.uses)

        val memberPerms = guildClient.getMemberPermissions("user_1")
        assertTrue(Permission.BYPASS_SLOWMODE in memberPerms.permissions)

        val rolePerms = guildClient.getRolePermissions("role_1")
        assertTrue(Permission.BYPASS_SLOWMODE in rolePerms.permissions)

        val threads = guildClient.getActiveThreads()
        assertFalse(threads.hasMore)

        val widgetData = guildClient.getWidgetData()
        assertEquals(3, widgetData.presenceCount)

        val welcome = guildClient.getWelcomeScreen()
        assertEquals("Welcome!", welcome.description)
        guildClient.modifyWelcomeScreen(PatchWelcomeScreen(enabled = true))
        assertEquals("/api/v10/guilds/guild_123/welcome-screen", requestedPaths.last())
    }

    @Test
    fun testSearchMessagesAndBansPaginationAndOmitNulls() = runTest {
        val paths = mutableListOf<String>()
        var patchBody: String? = null

        val engine = MockEngine { request ->
            paths += request.url.fullPath
            when {
                request.url.fullPath.contains("/messages/search") -> respond(
                    content = """{"message": "Index not yet available", "code": 110000, "documents_indexed": 0, "retry_after": 2}""",
                    status = HttpStatusCode.Accepted,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
                request.url.fullPath.contains("/bans") -> respond(
                    content = "[]",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
                request.method == HttpMethod.Patch && request.url.fullPath.endsWith("/roles") -> {
                    patchBody = (request.body as TextContent).text
                    respond(
                        content = "[]",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json")
                    )
                }
                else -> respond(
                    content = "",
                    status = HttpStatusCode.NoContent
                )
            }
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val guildClient = GuildClient("guild_123", restClient)

        val searchResp = guildClient.searchMessages(
            content = "hello",
            authorTypes = listOf("user", "-bot"),
            has = listOf("embed"),
            pinned = true,
            sortBy = "relevance",
            includeNsfw = true
        )
        assertEquals(110000, searchResp.code)
        assertEquals(2.0, searchResp.retryAfter)
        assertTrue(paths.last().contains("author_type=user&author_type=-bot"))
        assertTrue(paths.last().contains("pinned=true"))
        assertTrue(paths.last().contains("include_nsfw=true"))

        guildClient.getBans(limit = 50, after = "100")
        assertEquals("/api/v10/guilds/guild_123/bans?limit=50&after=100", paths.last())

        val roles = guildClient.modifyRolePositions(listOf(GuildPosition(id = "r1", position = 2)))
        assertEquals(emptyList(), roles)
        assertFalse(patchBody!!.contains("lock_permissions"))
    }
}
