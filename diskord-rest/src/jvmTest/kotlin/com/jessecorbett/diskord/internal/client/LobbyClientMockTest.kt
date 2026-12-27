package com.jessecorbett.diskord.internal.client

import com.jessecorbett.diskord.api.DiscordUserType
import com.jessecorbett.diskord.api.lobby.CreateLobby
import com.jessecorbett.diskord.api.lobby.LobbyClient
import com.jessecorbett.diskord.api.lobby.LobbyMemberUpdate
import com.jessecorbett.diskord.api.lobby.SendLobbyMessage
import io.ktor.client.engine.mock.*
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class LobbyClientMockTest {

    private val sampleLobbyJson = """
        {
            "id": "lobby_123",
            "application_id": "app_456",
            "metadata": {
                "region": "us-east"
            },
            "members": [
                {
                    "id": "user_789",
                    "metadata": null,
                    "flags": 1,
                    "additional_name": "ShadowNinja"
                }
            ],
            "linked_channel": null
        }
    """.trimIndent()

    private val sampleMemberJson = """
        {
            "id": "user_789",
            "metadata": {
                "role": "healer"
            },
            "flags": 1,
            "additional_name": "ShadowNinja"
        }
    """.trimIndent()

    private val sampleMessageJson = """
        {
            "id": "msg_1",
            "type": 0,
            "content": "Ready to play!",
            "lobby_id": "lobby_123",
            "channel_id": "lobby_123",
            "author": {
                "id": "user_789",
                "username": "tester",
                "discriminator": "0",
                "avatar": null
            },
            "flags": 0,
            "application_id": "app_456"
        }
    """.trimIndent()

    @Test
    fun testCreateAndGetLobby() = runTest {
        var requestedPath: String? = null
        var requestedMethod: HttpMethod? = null

        val engine = MockEngine { request ->
            requestedPath = request.url.fullPath
            requestedMethod = request.method
            respond(
                content = sampleLobbyJson,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val lobbyClient = LobbyClient(restClient)

        val created = lobbyClient.createLobby(CreateLobby(metadata = mapOf("region" to "us-east")))
        assertEquals("/api/v10/lobbies", requestedPath)
        assertEquals(HttpMethod.Post, requestedMethod)
        assertEquals("lobby_123", created.id)
        assertEquals(1, created.members.size)

        val retrieved = lobbyClient.getLobby("lobby_123")
        assertEquals("/api/v10/lobbies/lobby_123", requestedPath)
        assertEquals(HttpMethod.Get, requestedMethod)
        assertEquals("lobby_123", retrieved.id)
    }

    @Test
    fun testLobbyMemberOperations() = runTest {
        var requestedPath: String? = null
        var requestedMethod: HttpMethod? = null

        val engine = MockEngine { request ->
            requestedPath = request.url.fullPath
            requestedMethod = request.method
            if (request.method == HttpMethod.Put) {
                respond(
                    content = sampleMemberJson,
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            } else {
                respond(content = "", status = HttpStatusCode.NoContent)
            }
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val lobbyClient = LobbyClient(restClient)

        val member = lobbyClient.addMember("lobby_123", "user_789", LobbyMemberUpdate(additionalName = "ShadowNinja"))
        assertEquals("/api/v10/lobbies/lobby_123/members/user_789", requestedPath)
        assertEquals(HttpMethod.Put, requestedMethod)
        assertEquals("ShadowNinja", member.additionalName)

        lobbyClient.removeMember("lobby_123", "user_789")
        assertEquals("/api/v10/lobbies/lobby_123/members/user_789", requestedPath)
        assertEquals(HttpMethod.Delete, requestedMethod)

        lobbyClient.leaveLobby("lobby_123")
        assertEquals("/api/v10/lobbies/lobby_123/members/@me", requestedPath)
        assertEquals(HttpMethod.Delete, requestedMethod)
    }

    @Test
    fun testLobbyMessages() = runTest {
        var requestedPath: String? = null
        var requestedMethod: HttpMethod? = null

        val engine = MockEngine { request ->
            requestedPath = request.url.fullPath
            requestedMethod = request.method
            if (request.method == HttpMethod.Post) {
                respond(
                    content = sampleMessageJson,
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            } else {
                respond(
                    content = "[$sampleMessageJson]",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            }
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val lobbyClient = LobbyClient(restClient)

        val sent = lobbyClient.sendMessage("lobby_123", SendLobbyMessage(content = "Ready to play!"))
        assertEquals("/api/v10/lobbies/lobby_123/messages", requestedPath)
        assertEquals(HttpMethod.Post, requestedMethod)
        assertEquals("msg_1", sent.id)

        val messages = lobbyClient.getMessages("lobby_123", limit = 10)
        assertEquals("/api/v10/lobbies/lobby_123/messages?limit=10", requestedPath)
        assertEquals(1, messages.size)
    }

    @Test
    fun testLinkAndUnlinkChannel() = runTest {
        var requestedPath: String? = null
        var requestBody: String? = null

        val engine = MockEngine { request ->
            requestedPath = request.url.fullPath
            requestBody = request.body.toByteArray().decodeToString()
            respond(
                content = sampleLobbyJson,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val lobbyClient = LobbyClient(restClient)

        lobbyClient.linkChannel("lobby_123", "chan_999")
        assertEquals("/api/v10/lobbies/lobby_123/channel-linking", requestedPath)
        assertEquals("""{"channel_id":"chan_999"}""", requestBody)

        lobbyClient.unlinkChannel("lobby_123")
        assertEquals("/api/v10/lobbies/lobby_123/channel-linking", requestedPath)
        assertEquals("{}", requestBody)
    }
}
