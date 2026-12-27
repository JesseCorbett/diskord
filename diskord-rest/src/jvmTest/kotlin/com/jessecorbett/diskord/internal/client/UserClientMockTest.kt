package com.jessecorbett.diskord.internal.client

import com.jessecorbett.diskord.api.DiscordUserType
import com.jessecorbett.diskord.api.common.ApplicationRoleConnection
import com.jessecorbett.diskord.api.common.ApplicationRoleConnectionMetadataType
import com.jessecorbett.diskord.api.global.ModifyUser
import com.jessecorbett.diskord.api.user.UserClient
import io.ktor.client.engine.mock.*
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class UserClientMockTest {

    private val sampleUserJson = """
        {
            "id": "123456",
            "username": "testuser",
            "discriminator": "0",
            "avatar": null,
            "bot": false
        }
    """.trimIndent()

    private val sampleRoleConnectionJson = """
        {
            "platform_name": "Steam",
            "platform_username": "player1",
            "metadata": {
                "level": "100"
            }
        }
    """.trimIndent()

    private val sampleGuildMemberJson = """
        {
            "user": $sampleUserJson,
            "roles": [],
            "joined_at": "2024-01-01T00:00:00Z",
            "deaf": false,
            "mute": false
        }
    """.trimIndent()

    @Test
    fun testGetCurrentUser() = runTest {
        var requestedPath: String? = null
        var requestedMethod: HttpMethod? = null

        val engine = MockEngine { request ->
            requestedPath = request.url.fullPath
            requestedMethod = request.method
            respond(
                content = sampleUserJson,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val userClient = UserClient("@me", restClient)

        val user = userClient.getCurrentUser()
        assertEquals("/api/v10/users/@me", requestedPath)
        assertEquals(HttpMethod.Get, requestedMethod)
        assertEquals("123456", user.id)
        assertEquals("testuser", user.username)
    }

    @Test
    fun testGetUserById() = runTest {
        var requestedPath: String? = null

        val engine = MockEngine { request ->
            requestedPath = request.url.fullPath
            respond(
                content = sampleUserJson,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val userClient = UserClient("999", restClient)

        val user = userClient.getUser("999")
        assertEquals("/api/v10/users/999", requestedPath)
        assertEquals("123456", user.id)
    }

    @Test
    fun testModifyCurrentUser() = runTest {
        var requestedPath: String? = null
        var requestedMethod: HttpMethod? = null

        val engine = MockEngine { request ->
            requestedPath = request.url.fullPath
            requestedMethod = request.method
            respond(
                content = sampleUserJson,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val userClient = UserClient("@me", restClient)

        userClient.modifyCurrentUser(ModifyUser(username = "newname"))
        assertEquals("/api/v10/users/@me", requestedPath)
        assertEquals(HttpMethod.Patch, requestedMethod)
    }

    @Test
    fun testGetCurrentUserGuildMember() = runTest {
        var requestedPath: String? = null

        val engine = MockEngine { request ->
            requestedPath = request.url.fullPath
            respond(
                content = sampleGuildMemberJson,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val userClient = UserClient("@me", restClient)

        val member = userClient.getCurrentUserGuildMember("guild_123")
        assertEquals("/api/v10/users/@me/guilds/guild_123/member", requestedPath)
        assertNotNull(member.user)
    }

    @Test
    fun testApplicationRoleConnection() = runTest {
        var requestedPath: String? = null
        var requestedMethod: HttpMethod? = null

        val engine = MockEngine { request ->
            requestedPath = request.url.fullPath
            requestedMethod = request.method
            respond(
                content = sampleRoleConnectionJson,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val userClient = UserClient("@me", restClient)

        val conn = userClient.getApplicationRoleConnection("app_456")
        assertEquals("/api/v10/users/@me/applications/app_456/role-connection", requestedPath)
        assertEquals(HttpMethod.Get, requestedMethod)
        assertEquals("Steam", conn.platformName)

        userClient.updateApplicationRoleConnection(
            "app_456",
            ApplicationRoleConnection("Steam", "player1", mapOf("level" to "100"))
        )
        assertEquals("/api/v10/users/@me/applications/app_456/role-connection", requestedPath)
        assertEquals(HttpMethod.Put, requestedMethod)
    }

    @Test
    fun testGetCurrentUserGuildsWithShardAndCountsAndModifyOmitsNulls() = runTest {
        var requestedPath: String? = null
        var requestBody: String? = null

        val engine = MockEngine { request ->
            requestedPath = request.url.fullPath
            requestBody = request.body.toByteArray().decodeToString()
            if (request.method == HttpMethod.Get) {
                respond(
                    content = """[{"id":"g1","name":"Guild","icon":null,"owner":true,"permissions":"0","approximate_member_count":42,"approximate_presence_count":7}]""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            } else {
                respond(
                    content = sampleUserJson,
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            }
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val userClient = UserClient("999", restClient)

        val guilds = userClient.getCurrentUserGuilds(limit = 50, withCounts = true, shard = 2)
        assertEquals("/api/v10/users/@me/guilds?limit=50&shard=2&with_counts=true", requestedPath)
        assertEquals(42, guilds.first().approximateMemberCount)

        userClient.modifyCurrentUser(ModifyUser(username = "onlyname"))
        assertEquals("""{"username":"onlyname"}""", requestBody)
    }
}
