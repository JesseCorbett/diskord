package com.jessecorbett.diskord.internal.client

import com.jessecorbett.diskord.api.DiscordUserType
import com.jessecorbett.diskord.api.channel.ChannelClient
import com.jessecorbett.diskord.api.channel.CreateMessage
import com.jessecorbett.diskord.api.channel.FileData
import io.ktor.client.engine.mock.*
import io.ktor.client.request.forms.*
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import kotlinx.io.Buffer
import kotlinx.io.writeString
import kotlin.test.Test
import kotlin.test.assertEquals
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
}
