package com.jessecorbett.diskord.internal.client

import com.jessecorbett.diskord.api.DiscordUserType
import com.jessecorbett.diskord.api.channel.ChannelClient
import com.jessecorbett.diskord.api.channel.CreateMessage
import com.jessecorbett.diskord.api.common.FileData
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteChannel
import io.ktor.utils.io.readRemaining
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.io.Buffer
import kotlinx.io.readByteArray
import kotlinx.io.writeString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReviewBugFixesRestTest {

    @Test
    fun givenMultiLineKtorLogWithAuthHeader_whenRedacted_thenTokenIsHidden() {
        // Given
        val rawLog = """
            REQUEST: https://discord.com/api/v10/users/@me
            METHOD: HttpMethod(value=GET)
            COMMON HEADERS
            -> Accept: application/json
            -> Authorization: Bot super-secret-token-123
            -> User-Agent: DiscordBot (https://example.com, 6.0.0)
        """.trimIndent()

        // When
        val redacted = redactAuthorizationHeaders(rawLog)

        // Then
        assertFalse(redacted.contains("super-secret-token-123"))
        assertTrue(redacted.contains("-> Authorization: Bot <token hidden>"))
    }

    @Test
    fun givenMultipartUploadHitting429_whenRetried_thenFullFileContentIsReplayed() = runBlocking {
        // Given
        val capturedBodies = mutableListOf<String>()
        var attempts = 0
        val engine = MockEngine { request ->
            attempts++
            val multipart = request.body as MultiPartFormDataContent
            val channel = ByteChannel()
            val writer = launch {
                multipart.writeTo(channel)
                channel.close()
            }
            val bytes = channel.readRemaining().readByteArray()
            writer.join()
            capturedBodies += bytes.decodeToString()

            if (attempts == 1) {
                respond(
                    content = """{"message":"You are being rate limited.","retry_after":0.01,"global":false}""",
                    status = HttpStatusCode.TooManyRequests,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            } else {
                respond(
                    content = """{"id":"m1","channel_id":"c1","author":{"id":"u1","username":"bot","discriminator":"0"},"content":"hi","timestamp":"2026-01-01T00:00:00Z","tts":false,"mention_everyone":false,"pinned":false,"type":0}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            }
        }
        val restClient: RestClient = DefaultRestClient(DiscordUserType.BOT, "tok", engine = engine)
        val channelClient = ChannelClient("c1", restClient)
        val fileData = FileData(Buffer().apply { writeString("important-file-bytes") }, "doc.txt", "text/plain")

        // When
        val msg = channelClient.createMessage(CreateMessage(content = "hi"), listOf(fileData))
        restClient.close()

        // Then
        assertEquals("m1", msg.id)
        assertEquals(2, capturedBodies.size)
        assertTrue(capturedBodies[0].contains("important-file-bytes"))
        assertTrue(capturedBodies[1].contains("important-file-bytes"))
    }
}
