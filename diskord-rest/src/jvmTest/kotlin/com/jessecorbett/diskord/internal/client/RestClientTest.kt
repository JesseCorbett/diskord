package com.jessecorbett.diskord.internal.client

import com.jessecorbett.diskord.api.DiscordUserType
import com.jessecorbett.diskord.api.exceptions.*
import io.ktor.client.engine.mock.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import kotlin.test.*

class RestClientTest {

    @Test
    fun testHeadersSentOnRequest() = runTest {
        var authHeader: String? = null
        var userAgentHeader: String? = null

        val engine = MockEngine { request ->
            authHeader = request.headers["Authorization"]
            userAgentHeader = request.headers["User-Agent"]
            respond(
                content = """{"id": "123"}""",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val client = DefaultRestClient(DiscordUserType.BOT, "my-secret-token", engine = engine)
        val response = client.GET("/users/@me")

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("Bot my-secret-token", authHeader)
        assertNotNull(userAgentHeader)
        assertTrue(userAgentHeader!!.startsWith("DiscordBot: ("))
    }

    @Test
    fun testStatus400ThrowsBadRequest() = runTest {
        val engine = MockEngine {
            respond(
                content = """{"message": "Invalid Form Body"}""",
                status = HttpStatusCode.BadRequest,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val client = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        assertFailsWith<DiscordBadRequestException> {
            client.GET("/bad")
        }
    }

    @Test
    fun testStatus401ThrowsUnauthorized() = runTest {
        val engine = MockEngine {
            respond(
                content = "Unauthorized",
                status = HttpStatusCode.Unauthorized
            )
        }

        val client = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        assertFailsWith<DiscordUnauthorizedException> {
            client.GET("/unauthorized")
        }
    }

    @Test
    fun testStatus403ThrowsBadPermissions() = runTest {
        val engine = MockEngine {
            respond(
                content = "Missing permissions",
                status = HttpStatusCode.Forbidden
            )
        }

        val client = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        assertFailsWith<DiscordBadPermissionsException> {
            client.GET("/forbidden")
        }
    }

    @Test
    fun testStatus404ThrowsNotFound() = runTest {
        val engine = MockEngine {
            respond(
                content = "Unknown Channel",
                status = HttpStatusCode.NotFound
            )
        }

        val client = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        assertFailsWith<DiscordNotFoundException> {
            client.GET("/missing")
        }
    }

    @Test
    fun testStatus429RetriesAndSucceeds() = runTest {
        var attempts = 0
        val engine = MockEngine {
            attempts++
            if (attempts == 1) {
                respond(
                    content = """{"message": "Rate limited", "retry_after": 0.01, "global": false}""",
                    status = HttpStatusCode.TooManyRequests,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            } else {
                respond(
                    content = """{"success": true}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            }
        }

        val client = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val response = client.GET("/ratelimited")
        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(2, attempts)
    }

    @Test
    fun testStatus502ThrowsGatewayException() = runTest {
        val engine = MockEngine {
            respond(
                content = "Bad Gateway",
                status = HttpStatusCode.BadGateway
            )
        }

        val client = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        assertFailsWith<DiscordGatewayException> {
            client.GET("/gateway-error")
        }
    }

    @Test
    fun testStatus500ThrowsInternalServerException() = runTest {
        val engine = MockEngine {
            respond(
                content = "Internal Server Error",
                status = HttpStatusCode.InternalServerError
            )
        }

        val client = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        assertFailsWith<DiscordInternalServerException> {
            client.GET("/internal-error")
        }
    }

    @Test
    fun testStatusUnhandledThrowsCompatibilityException() = runTest {
        val engine = MockEngine {
            respond(
                content = "I am a teapot",
                status = HttpStatusCode.fromValue(418)
            )
        }

        val client = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        assertFailsWith<DiscordCompatibilityException> {
            client.GET("/teapot")
        }
    }

    @Test
    fun testHttpMethods() = runTest {
        val executedMethods = mutableListOf<HttpMethod>()

        val engine = MockEngine { request ->
            executedMethods.add(request.method)
            respond(
                content = """{"ok": true}""",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val client = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        client.GET("/test")
        client.POST("/test")
        client.PUT("/test")
        client.PATCH("/test")
        client.DELETE("/test")

        assertEquals(
            listOf(HttpMethod.Get, HttpMethod.Post, HttpMethod.Put, HttpMethod.Patch, HttpMethod.Delete),
            executedMethods
        )
    }
}
