package com.jessecorbett.diskord.internal.client

import com.jessecorbett.diskord.api.DiscordUserType
import com.jessecorbett.diskord.api.channel.FileData
import com.jessecorbett.diskord.api.common.TextDisplay
import com.jessecorbett.diskord.api.interaction.InteractionClient
import com.jessecorbett.diskord.api.interaction.callback.ChannelMessageWithSource
import com.jessecorbett.diskord.api.interaction.callback.InteractionCommandCallbackDataFlags
import com.jessecorbett.diskord.api.webhook.CreateWebhookMessage
import com.jessecorbett.diskord.api.webhook.PatchWebhookMessage
import com.jessecorbett.diskord.util.defaultJson
import io.ktor.client.engine.mock.*
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.http.*
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import kotlinx.io.Buffer
import kotlinx.io.writeString
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InteractionClientMockTest {

    private val sampleMessageJson = """
        {
            "id": "msg_123",
            "channel_id": "chan_456",
            "author": {"id": "app_1", "username": "Bot", "discriminator": "0", "avatar": null},
            "content": "Response",
            "timestamp": "2026-01-01T00:00:00Z",
            "edited_timestamp": null,
            "tts": false,
            "mention_everyone": false,
            "pinned": false,
            "type": 0
        }
    """.trimIndent()

    private val sampleCallbackResponseJson = """
        {
            "interaction": {
                "id": "int_1",
                "type": 2,
                "response_message_id": "msg_123",
                "response_message_ephemeral": true
            },
            "resource": {
                "type": 4,
                "message": $sampleMessageJson
            }
        }
    """.trimIndent()

    @Test
    fun testCreateInteractionResponseWithAndWithoutResponseAndMultipart() = runTest {
        val paths = mutableListOf<String>()
        var lastBodyText = ""
        var lastWasMultipart = false

        val engine = MockEngine { request ->
            paths += request.url.fullPath
            lastWasMultipart = request.body is MultiPartFormDataContent
            lastBodyText = (request.body as? TextContent)?.text.orEmpty()
            if (request.url.fullPath.contains("with_response=true")) {
                respond(
                    content = sampleCallbackResponseJson,
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            } else {
                respond(content = "", status = HttpStatusCode.NoContent)
            }
        }

        val client = InteractionClient("app_1", "tok_abc", DefaultRestClient(DiscordUserType.BOT, "token", engine = engine))

        val v2Response = ChannelMessageWithSource(
            ChannelMessageWithSource.Data(
                flags = InteractionCommandCallbackDataFlags.IS_COMPONENTS_V2,
                components = listOf(TextDisplay("Hello V2"))
            )
        )

        val callbackResult = client.createInteractionResponse("int_1", v2Response, withResponse = true)
        assertNotNull(callbackResult)
        assertEquals("msg_123", callbackResult.interaction.responseMessageId)
        assertEquals("msg_123", callbackResult.resource?.message?.id)
        assertEquals("/api/v10/interactions/int_1/tok_abc/callback?with_response=true", paths[0])

        val sentObj = defaultJson.parseToJsonElement(lastBodyText).jsonObject
        assertEquals(4, sentObj["type"]?.jsonPrimitive?.int)
        assertNull(sentObj["data"]?.jsonObject?.get("content"))
        assertEquals(32768, sentObj["data"]?.jsonObject?.get("flags")?.jsonPrimitive?.int)

        val file = FileData(Buffer().apply { writeString("hello") }, "hello.txt", "text/plain")
        val multipartResult = client.createInteractionResponse("int_1", v2Response, file, withResponse = false)
        assertNull(multipartResult)
        assertTrue(lastWasMultipart)
        assertEquals("/api/v10/interactions/int_1/tok_abc/callback", paths[1])
    }

    @Test
    fun testOriginalAndFollowupEndpointsQueryParamsAndMultipart() = runTest {
        val calls = mutableListOf<Pair<HttpMethod, String>>()
        val multipartFlags = mutableListOf<Boolean>()

        val engine = MockEngine { request ->
            calls += request.method to request.url.fullPath
            multipartFlags += (request.body is MultiPartFormDataContent)
            if (request.method == HttpMethod.Delete) {
                respond(content = "", status = HttpStatusCode.NoContent)
            } else {
                respond(
                    content = sampleMessageJson,
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            }
        }

        val client = InteractionClient("app_1", "tok_abc", DefaultRestClient(DiscordUserType.BOT, "token", engine = engine))

        client.getOriginalInteractionResponse(threadId = "th_1")
        client.updateOriginalInteractionResponse(PatchWebhookMessage(content = "Edit"), threadId = "th_1", withComponents = true)
        client.updateOriginalInteractionResponse(
            PatchWebhookMessage(content = "Edit w/ file"),
            FileData(Buffer().apply { writeString("a") }, "a.txt", "text/plain"),
            threadId = "th_1"
        )
        client.deleteOriginalInteractionResponse(threadId = "th_1")
        client.createFollowupMessage(CreateWebhookMessage(content = "Follow"))
        client.createFollowupMessage(
            CreateWebhookMessage(content = "Follow w/ file"),
            FileData(Buffer().apply { writeString("b") }, "b.txt", "text/plain")
        )
        client.getFollowupMessage("msg_123", threadId = "th_1")
        client.updateFollowupMessage("msg_123", PatchWebhookMessage(content = "Edit follow"), threadId = "th_1", withComponents = true)
        client.deleteFollowupMessage("msg_123", threadId = "th_1")

        assertEquals(
            listOf(
                HttpMethod.Get to "/api/v10/webhooks/app_1/tok_abc/messages/@original?thread_id=th_1",
                HttpMethod.Patch to "/api/v10/webhooks/app_1/tok_abc/messages/@original?thread_id=th_1&with_components=true",
                HttpMethod.Patch to "/api/v10/webhooks/app_1/tok_abc/messages/@original?thread_id=th_1",
                HttpMethod.Delete to "/api/v10/webhooks/app_1/tok_abc/messages/@original?thread_id=th_1",
                HttpMethod.Post to "/api/v10/webhooks/app_1/tok_abc",
                HttpMethod.Post to "/api/v10/webhooks/app_1/tok_abc",
                HttpMethod.Get to "/api/v10/webhooks/app_1/tok_abc/messages/msg_123?thread_id=th_1",
                HttpMethod.Patch to "/api/v10/webhooks/app_1/tok_abc/messages/msg_123?thread_id=th_1&with_components=true",
                HttpMethod.Delete to "/api/v10/webhooks/app_1/tok_abc/messages/msg_123?thread_id=th_1"
            ),
            calls
        )
        assertEquals(listOf(false, false, true, false, false, true, false, false, false), multipartFlags)
    }
}
