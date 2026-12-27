package com.jessecorbett.diskord.internal.client

import com.jessecorbett.diskord.api.DiscordUserType
import com.jessecorbett.diskord.api.channel.FileData
import com.jessecorbett.diskord.api.common.WebhookType
import com.jessecorbett.diskord.api.webhook.CreateWebhookMessage
import com.jessecorbett.diskord.api.webhook.PatchWebhook
import com.jessecorbett.diskord.api.webhook.PatchWebhookMessage
import com.jessecorbett.diskord.api.webhook.WebhookClient
import io.ktor.client.engine.mock.*
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import kotlinx.io.Buffer
import kotlinx.io.writeString
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WebhookClientMockTest {

    private val sampleMessageJson = """
        {
            "id": "msg_1",
            "channel_id": "chan_1",
            "author": { "id": "wh_1", "username": "Hook", "discriminator": "0000", "avatar": null },
            "content": "hello",
            "timestamp": "2026-01-01T00:00:00Z",
            "edited_timestamp": null,
            "tts": false,
            "mention_everyone": false,
            "pinned": false,
            "type": 0
        }
    """.trimIndent()

    @Test
    fun testGetChannelFollowerWebhookAndUpdateWithReason() = runTest {
        val followerWebhookJson = """
            {
                "id": "wh_1",
                "type": 2,
                "name": "News",
                "channel_id": "chan_1",
                "source_guild": { "id": "sg_1", "name": "Source Guild", "icon": null },
                "source_channel": { "id": "sc_1", "name": "announcements" }
            }
        """.trimIndent()

        var requestBody: String? = null
        var auditReason: String? = null

        val engine = MockEngine { request ->
            requestBody = request.body.toByteArray().decodeToString()
            auditReason = request.headers["X-Audit-Log-Reason"]
            respond(
                content = followerWebhookJson,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val client = WebhookClient("wh_1", restClient)

        val wh = client.getWebhook()
        assertEquals(WebhookType.CHANNEL_FOLLOWER, wh.type)
        assertEquals("Source Guild", wh.sourceGuild?.name)
        assertEquals("announcements", wh.sourceChannel?.name)

        client.update(PatchWebhook(name = "Renamed"), reason = "Cleanup hook")
        assertEquals("""{"name":"Renamed"}""", requestBody)
        assertEquals("Cleanup%20hook", auditReason)
    }

    @Test
    fun testExecuteWaitFalseReturnsNullAndWaitTrueReturnsMessage() = runTest {
        var requestedPath: String? = null

        val engine = MockEngine { request ->
            requestedPath = request.url.fullPath
            if (request.url.parameters["wait"] == "false") {
                respond(content = "", status = HttpStatusCode.NoContent)
            } else {
                respond(
                    content = sampleMessageJson,
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            }
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val client = WebhookClient("wh_1", restClient)

        val noWaitResult = client.execute("tok", CreateWebhookMessage(content = "hi"), waitForValidation = false)
        assertNull(noWaitResult)
        assertEquals("/api/v10/webhooks/wh_1/tok?wait=false", requestedPath)

        val waitResult = client.execute("tok", CreateWebhookMessage(content = "hi"), waitForValidation = true, withComponents = true)
        assertNotNull(waitResult)
        assertEquals("msg_1", waitResult.id)
        assertEquals("/api/v10/webhooks/wh_1/tok?wait=true&with_components=true", requestedPath)
    }

    @Test
    fun testExecuteMultipartAndUpdateWebhookMessageAndSlackGithub() = runTest {
        var requestedPath: String? = null
        var isMultipart = false
        var lastBody: String? = null

        val engine = MockEngine { request ->
            requestedPath = request.url.fullPath
            isMultipart = request.body is MultiPartFormDataContent
            lastBody = if (!isMultipart) request.body.toByteArray().decodeToString() else null
            if (request.url.encodedPath.endsWith("/slack") || request.url.encodedPath.endsWith("/github")) {
                respond(content = "", status = HttpStatusCode.NoContent)
            } else {
                respond(
                    content = sampleMessageJson,
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            }
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val client = WebhookClient("wh_1", restClient)

        val buffer = Buffer().apply { writeString("hello file") }
        val sent = client.execute("tok", CreateWebhookMessage(content = "file"), FileData(buffer, "note.txt", "text/plain"))
        assertTrue(isMultipart)
        assertEquals("msg_1", sent?.id)

        client.updateWebhookMessage(
            "tok",
            "msg_1",
            PatchWebhookMessage(content = "edited"),
            threadId = "t_1",
            withComponents = true
        )
        assertEquals("/api/v10/webhooks/wh_1/tok/messages/msg_1?thread_id=t_1&with_components=true", requestedPath)
        assertEquals("""{"content":"edited"}""", lastBody)

        assertNull(client.executeSlack("tok", buildJsonObject { put("text", "hi") }, wait = false, threadId = "t_1"))
        assertEquals("/api/v10/webhooks/wh_1/tok/slack?wait=false&thread_id=t_1", requestedPath)

        assertNull(client.executeGithub("tok", buildJsonObject { put("action", "opened") }, wait = false))
        assertEquals("/api/v10/webhooks/wh_1/tok/github?wait=false", requestedPath)
    }
}
