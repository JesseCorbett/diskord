package com.jessecorbett.diskord.internal.client

import com.jessecorbett.diskord.api.DiscordUserType
import com.jessecorbett.diskord.api.common.InviteType
import com.jessecorbett.diskord.api.invite.InviteClient
import io.ktor.client.engine.mock.*
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class InviteClientMockTest {

    private val sampleInviteJson = """
        {
            "type": 0,
            "code": "abc123",
            "guild": { "id": "g_1", "name": "Test Guild", "icon": null },
            "channel": { "id": "c_1", "name": "general", "type": 0 },
            "uses": 2,
            "max_uses": 5,
            "max_age": 3600,
            "temporary": false,
            "created_at": "2026-01-01T00:00:00Z"
        }
    """.trimIndent()

    @Test
    fun testGetDeleteAndUpdateTargetUsers() = runTest {
        var requestedPath: String? = null
        var requestedMethod: HttpMethod? = null
        var auditReason: String? = null
        var isMultipart = false

        val engine = MockEngine { request ->
            requestedPath = request.url.fullPath
            requestedMethod = request.method
            auditReason = request.headers["X-Audit-Log-Reason"]
            isMultipart = request.body is MultiPartFormDataContent
            if (request.method == HttpMethod.Put) {
                respond(content = "", status = HttpStatusCode.NoContent)
            } else {
                respond(
                    content = sampleInviteJson,
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            }
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val inviteClient = InviteClient("abc123", restClient)

        val invite = inviteClient.getInvite(withCounts = true, guildScheduledEventId = "ev_1")
        assertEquals("/api/v10/invites/abc123?with_counts=true&guild_scheduled_event_id=ev_1", requestedPath)
        assertEquals(InviteType.GUILD, invite.type)
        assertEquals(2, invite.uses)
        assertEquals("Test Guild", invite.guild?.name)

        inviteClient.updateTargetUsers("user_id\n123456\n789012\n")
        assertEquals("/api/v10/invites/abc123/target-users", requestedPath)
        assertEquals(HttpMethod.Put, requestedMethod)
        assertTrue(isMultipart)

        val deleted = inviteClient.deleteInvite(reason = "Expired invite")
        assertEquals("/api/v10/invites/abc123", requestedPath)
        assertEquals(HttpMethod.Delete, requestedMethod)
        assertEquals("Expired%20invite", auditReason)
        assertEquals("abc123", deleted.code)
    }
}
