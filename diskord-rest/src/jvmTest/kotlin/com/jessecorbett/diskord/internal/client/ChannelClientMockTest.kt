package com.jessecorbett.diskord.internal.client

import com.jessecorbett.diskord.api.DiscordUserType
import com.jessecorbett.diskord.api.channel.ChannelClient
import com.jessecorbett.diskord.api.channel.CreateMessage
import com.jessecorbett.diskord.api.channel.FileData
import com.jessecorbett.diskord.api.channel.MessageEdit
import com.jessecorbett.diskord.api.channel.PatchChannel
import com.jessecorbett.diskord.api.common.GuildTextChannel
import com.jessecorbett.diskord.api.common.Permission
import io.ktor.client.engine.mock.*
import io.ktor.client.request.forms.*
import io.ktor.http.*
import io.ktor.http.content.*
import kotlinx.coroutines.test.runTest
import kotlinx.io.Buffer
import kotlinx.io.writeString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ChannelClientMockTest {

    private val sampleMessageJson = """
        {
            "id": "msg_123",
            "channel_id": "chan_456",
            "author": {
                "id": "user_789",
                "username": "tester",
                "discriminator": "0",
                "avatar": null
            },
            "content": "Hello world",
            "timestamp": "2024-01-01T00:00:00Z",
            "edited_timestamp": null,
            "tts": false,
            "mention_everyone": false,
            "pinned": false,
            "type": 0
        }
    """.trimIndent()

    @Test
    fun testGetMessagesQueryParameters() = runTest {
        var requestedUrl: String? = null

        val engine = MockEngine { request ->
            requestedUrl = request.url.fullPath
            respond(
                content = "[$sampleMessageJson]",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val channelClient = ChannelClient("chan_456", restClient)

        channelClient.getMessages(limit = 25)
        assertEquals("/api/v10/channels/chan_456/messages?limit=25", requestedUrl)

        channelClient.getMessagesBefore(limit = 10, messageId = "msg_001")
        assertEquals("/api/v10/channels/chan_456/messages?limit=10&before=msg_001", requestedUrl)

        channelClient.getMessagesAfter(limit = 15, messageId = "msg_002")
        assertEquals("/api/v10/channels/chan_456/messages?limit=15&after=msg_002", requestedUrl)

        channelClient.getMessagesAround(limit = 20, messageId = "msg_003")
        assertEquals("/api/v10/channels/chan_456/messages?limit=20&around=msg_003", requestedUrl)
    }

    @Test
    fun testGetMessageAndReturn() = runTest {
        var requestedUrl: String? = null

        val engine = MockEngine { request ->
            requestedUrl = request.url.fullPath
            respond(
                content = sampleMessageJson,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val channelClient = ChannelClient("chan_456", restClient)

        val message = channelClient.getMessage("msg_123")
        assertEquals("/api/v10/channels/chan_456/messages/msg_123", requestedUrl)
        assertEquals("msg_123", message.id)
        assertEquals("Hello world", message.content)
    }

    @Test
    fun testDeleteMessageUrl() = runTest {
        var requestedUrl: String? = null
        var requestedMethod: HttpMethod? = null

        val engine = MockEngine { request ->
            requestedUrl = request.url.fullPath
            requestedMethod = request.method
            respond(
                content = "",
                status = HttpStatusCode.NoContent
            )
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val channelClient = ChannelClient("chan_456", restClient)

        channelClient.deleteMessage("msg_999")
        assertEquals("/api/v10/channels/chan_456/messages/msg_999", requestedUrl)
        assertEquals(HttpMethod.Delete, requestedMethod)
    }

    @Test
    fun testCreateMessageWithAttachmentMultipart() = runTest {
        var requestContentType: ContentType? = null
        var hasMultiPartBody = false

        val engine = MockEngine { request ->
            requestContentType = request.body.contentType
            hasMultiPartBody = request.body is MultiPartFormDataContent
            respond(
                content = sampleMessageJson,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val channelClient = ChannelClient("chan_456", restClient)

        val buffer = Buffer().apply { writeString("file contents here") }
        val fileData = FileData(packet = buffer, filename = "test.txt", contentType = "text/plain")

        val message = channelClient.createMessage(CreateMessage("Here is a file"), fileData)
        assertNotNull(message)
        assertEquals("msg_123", message.id)
        assertTrue(hasMultiPartBody)
        assertNotNull(requestContentType)
        assertEquals("multipart", requestContentType?.contentType)
        assertEquals("form-data", requestContentType?.contentSubtype)
    }

    @Test
    fun testPermissionsEndpointsAndDeleteChannelReturn() = runTest {
        val paths = mutableListOf<String>()
        val reasons = mutableListOf<String?>()

        val engine = MockEngine { request ->
            paths += request.url.fullPath
            reasons += request.headers["X-Audit-Log-Reason"]
            when {
                request.url.fullPath.contains("/permissions/") -> respond(
                    content = """{"permissions": "2251799813685248"}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
                request.method == HttpMethod.Delete -> respond(
                    content = """{"id": "chan_456", "type": 0, "name": "general", "position": 0}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
                else -> respond(
                    content = """{"id": "chan_456", "type": 0, "name": "updated", "position": 0}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            }
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val channelClient = ChannelClient("chan_456", restClient)

        val memberPerms = channelClient.getMemberPermissions("user_1", implicit = false)
        assertEquals("/api/v10/channels/chan_456/permissions/member/user_1?implicit=false", paths.last())
        assertTrue(Permission.PIN_MESSAGES in memberPerms.permissions)

        val rolePerms = channelClient.getRolePermissions("role_1")
        assertEquals("/api/v10/channels/chan_456/permissions/role/role_1?implicit=true", paths.last())
        assertTrue(Permission.PIN_MESSAGES in rolePerms.permissions)

        val deleted = channelClient.deleteChannel(reason = "Cleanup channel")
        assertTrue(deleted is GuildTextChannel)
        assertEquals("Cleanup%20channel", reasons.last())
    }

    @Test
    fun testEditMessageAndUpdateChannelOmitNulls() = runTest {
        val bodies = mutableListOf<String>()

        val engine = MockEngine { request ->
            bodies += (request.body as TextContent).text
            respond(
                content = if (request.url.fullPath.endsWith("/messages/msg_123")) {
                    sampleMessageJson
                } else {
                    """{"id": "chan_456", "type": 0, "name": "renamed", "position": 0}"""
                },
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val channelClient = ChannelClient("chan_456", restClient)

        channelClient.editMessage("msg_123", MessageEdit(content = "Edited only"))
        assertFalse(bodies.last().contains("embeds"))
        assertFalse(bodies.last().contains("attachments"))

        channelClient.updateChannel(PatchChannel(name = "renamed", archived = true))
        assertTrue(bodies.last().contains("\"archived\":true"))
        assertFalse(bodies.last().contains("topic"))
    }

    @Test
    fun testArchivedThreadsPaginationAndVoiceStatusClear() = runTest {
        val paths = mutableListOf<String>()
        var voiceBody: String? = null

        val engine = MockEngine { request ->
            paths += request.url.fullPath
            if (request.url.fullPath.endsWith("/voice-status")) {
                voiceBody = (request.body as TextContent).text
                respond(content = "", status = HttpStatusCode.NoContent)
            } else {
                respond(
                    content = """{"threads": [], "members": [], "has_more": false}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            }
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val channelClient = ChannelClient("chan_456", restClient)

        channelClient.getPublicArchivedThreads(before = "2026-01-01T00:00:00+00:00", limit = 25)
        assertTrue(paths.last().contains("/threads/archived/public?before="))
        assertTrue(paths.last().contains("limit=25"))

        channelClient.getJoinedPrivateArchivedThreads(before = "999", limit = 10)
        assertEquals("/api/v10/channels/chan_456/users/@me/threads/archived/private?before=999&limit=10", paths.last())

        channelClient.setVoiceChannelStatus(null)
        assertEquals("""{"status":null}""", voiceBody)
    }
}
