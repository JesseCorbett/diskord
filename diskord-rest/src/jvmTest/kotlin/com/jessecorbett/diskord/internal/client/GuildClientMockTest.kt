package com.jessecorbett.diskord.internal.client

import com.jessecorbett.diskord.api.DiscordUserType
import com.jessecorbett.diskord.api.guild.GuildClient
import com.jessecorbett.diskord.api.guild.PatchGuildMember
import com.jessecorbett.diskord.api.guild.PatchGuildMemberNickname
import io.ktor.client.engine.mock.*
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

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
        assertEquals("Role promotion", auditLogReason)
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
        assertEquals("Inappropriate name", auditLogReason)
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
        assertEquals("Broke server rules", auditLogReason)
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
}
