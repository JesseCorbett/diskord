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
        assertTrue(userAgentHeader!!.startsWith("DiscordBot ("))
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

    @Test
    fun testStatus405ThrowsMethodNotAllowed() = runTest {
        val engine = MockEngine {
            respond(
                content = "Method Not Allowed",
                status = HttpStatusCode.MethodNotAllowed
            )
        }

        val client = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        assertFailsWith<DiscordMethodNotAllowedException> {
            client.GET("/method-not-allowed")
        }
    }

    @Test
    fun testGlobal429WithoutResetHeaderDoesNotHang() = runTest {
        var attempts = 0
        val engine = MockEngine {
            attempts++
            if (attempts == 1) {
                respond(
                    content = """{"message": "You are being rate limited.", "retry_after": 0.01, "global": true}""",
                    status = HttpStatusCode.TooManyRequests,
                    headers = headersOf(
                        HttpHeaders.ContentType to listOf("application/json"),
                        "Retry-After" to listOf("0.01"),
                        "X-RateLimit-Global" to listOf("true"),
                        "X-RateLimit-Scope" to listOf("global")
                    )
                )
            } else {
                respond(
                    content = """{"ok": true}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            }
        }

        val client = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val response = client.GET("/global-limited")
        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(2, attempts)
    }

    @Test
    fun testNonJson429FallsBackToRetryAfterHeader() = runTest {
        var attempts = 0
        val engine = MockEngine {
            attempts++
            if (attempts == 1) {
                respond(
                    content = "<html>Cloudflare 429</html>",
                    status = HttpStatusCode.TooManyRequests,
                    headers = headersOf(
                        HttpHeaders.ContentType to listOf("text/html"),
                        "Retry-After" to listOf("0.01")
                    )
                )
            } else {
                respond(
                    content = """{"ok": true}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            }
        }

        val client = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val response = client.GET("/cf-limited")
        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(2, attempts)
    }

    @Test
    fun testSharedScope429RetriesWithoutPoisoningBucket() = runTest {
        var attempts = 0
        val engine = MockEngine {
            attempts++
            if (attempts == 1) {
                respond(
                    content = """{"message": "The resource is being rate limited.", "retry_after": 0.01, "global": false}""",
                    status = HttpStatusCode.TooManyRequests,
                    headers = headersOf(
                        HttpHeaders.ContentType to listOf("application/json"),
                        "X-RateLimit-Limit" to listOf("10"),
                        "X-RateLimit-Remaining" to listOf("9"),
                        "X-RateLimit-Reset-After" to listOf("60.0"),
                        "X-RateLimit-Bucket" to listOf("shared-bucket"),
                        "X-RateLimit-Scope" to listOf("shared")
                    )
                )
            } else {
                respond(
                    content = """{"ok": true}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            }
        }

        val client = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val response = client.POST("/channels/123/messages")
        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(2, attempts)
    }
}
