package com.jessecorbett.diskord.internal.client

import com.jessecorbett.diskord.api.DiscordUserType
import com.jessecorbett.diskord.api.application.ApplicationClient
import com.jessecorbett.diskord.api.application.CreateApplicationEmoji
import com.jessecorbett.diskord.api.application.DynamicField
import com.jessecorbett.diskord.api.application.PatchApplicationEmoji
import com.jessecorbett.diskord.api.application.ProfileData
import com.jessecorbett.diskord.api.application.UpdateApplicationIdentityProfile
import com.jessecorbett.diskord.api.common.PatchApplication
import io.ktor.client.engine.mock.*
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ApplicationClientMockTest {

    private val sampleApplicationJson = """
        {
            "id": "app_123",
            "name": "TestApp",
            "icon": null,
            "description": "A test application",
            "bot_public": true,
            "bot_require_code_grant": false,
            "verify_key": "abc123key",
            "flags": 0
        }
    """.trimIndent()

    private val sampleProfileJson = """
        {
            "username": "Gamer123",
            "metadata": null,
            "data": {
                "primary": {
                    "season": "Season 1",
                    "total_wins": 42
                },
                "dynamic": [
                    {
                        "type": 1,
                        "name": "clan",
                        "value": "TopTier"
                    },
                    {
                        "type": 2,
                        "name": "score",
                        "value": 99.5
                    }
                ]
            }
        }
    """.trimIndent()

    private val sampleIdentitiesJson = """
        {
            "identities": [
                {
                    "user_id": "u_1",
                    "provider_type": "steam",
                    "provider_id": null,
                    "provider_issued_user_id": "76561198000000000"
                }
            ]
        }
    """.trimIndent()

    @Test
    fun testGetCurrentApplication() = runTest {
        var requestedPath: String? = null

        val engine = MockEngine { request ->
            requestedPath = request.url.fullPath
            respond(
                content = sampleApplicationJson,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val appClient = ApplicationClient("@me", restClient)

        val app = appClient.getCurrentApplication()
        assertEquals("/api/v10/applications/@me", requestedPath)
        assertEquals("app_123", app.id)
        assertEquals("TestApp", app.name)
    }

    @Test
    fun testEditCurrentApplication() = runTest {
        var requestedPath: String? = null
        var requestedMethod: HttpMethod? = null

        val engine = MockEngine { request ->
            requestedPath = request.url.fullPath
            requestedMethod = request.method
            respond(
                content = sampleApplicationJson,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val appClient = ApplicationClient("@me", restClient)

        appClient.editCurrentApplication(PatchApplication(description = "Updated description"))
        assertEquals("/api/v10/applications/@me", requestedPath)
        assertEquals(HttpMethod.Patch, requestedMethod)
    }

    @Test
    fun testApplicationIdentityProfile() = runTest {
        var requestedPath: String? = null
        var requestedMethod: HttpMethod? = null

        val engine = MockEngine { request ->
            requestedPath = request.url.fullPath
            requestedMethod = request.method
            if (request.method == HttpMethod.Get) {
                respond(
                    content = sampleProfileJson,
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            } else {
                respond(
                    content = "",
                    status = HttpStatusCode.NoContent
                )
            }
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val appClient = ApplicationClient("app_123", restClient)

        val profile = appClient.getApplicationIdentityProfile("user_456", "steam_789")
        assertEquals("/api/v10/applications/app_123/users/user_456/identities/steam_789/profile", requestedPath)
        assertEquals("Gamer123", profile.username)
        assertEquals(42, profile.data?.primary?.totalWins)
        assertEquals(2, profile.data?.dynamic?.size)

        appClient.updateApplicationIdentityProfile(
            "user_456",
            "steam_789",
            UpdateApplicationIdentityProfile(
                username = "Gamer123",
                data = ProfileData(
                    dynamic = listOf(DynamicField.StringField("clan", "TopTier"))
                )
            )
        )
        assertEquals("/api/v10/applications/app_123/users/user_456/identities/steam_789/profile", requestedPath)
        assertEquals(HttpMethod.Patch, requestedMethod)
    }

    @Test
    fun testGetAndDeleteApplicationIdentities() = runTest {
        var requestedPath: String? = null
        var requestedMethod: HttpMethod? = null

        val engine = MockEngine { request ->
            requestedPath = request.url.fullPath
            requestedMethod = request.method
            if (request.method == HttpMethod.Get) {
                respond(
                    content = sampleIdentitiesJson,
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            } else {
                respond(
                    content = "",
                    status = HttpStatusCode.NoContent
                )
            }
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val appClient = ApplicationClient("app_123", restClient)

        val identities = appClient.getApplicationIdentities("user_456")
        assertEquals("/api/v10/users/user_456/application-identities/app_123", requestedPath)
        assertEquals(1, identities.size)
        assertEquals("76561198000000000", identities[0].providerIssuedUserId)

        val externalIdentities = appClient.getApplicationIdentitiesByExternalId("steam", "76561198000000000", "p1")
        assertEquals("/api/v10/applications/app_123/application-identities/steam/76561198000000000?provider_id=p1", requestedPath)
        assertEquals(1, externalIdentities.size)

        appClient.deleteApplicationIdentity("user_456", "steam", "76561198000000000")
        assertEquals("/api/v10/users/user_456/application-identities/app_123/steam/76561198000000000/delete", requestedPath)
        assertEquals(HttpMethod.Post, requestedMethod)
    }

    @Test
    fun testOAuth2AndApplicationEmojisAndOmitNulls() = runTest {
        val sampleAuthJson = """
            {
                "application": $sampleApplicationJson,
                "scopes": ["identify"],
                "expires": "2026-12-31T00:00:00Z"
            }
        """.trimIndent()
        val sampleEmojiJson = """{"id":"em_1","name":"sparkle","roles":[]}"""

        var requestedPath: String? = null
        var requestBody: String? = null

        val engine = MockEngine { request ->
            requestedPath = request.url.fullPath
            requestBody = request.body.toByteArray().decodeToString()
            val content = when {
                request.url.encodedPath.endsWith("/oauth2/@me") -> sampleAuthJson
                request.url.encodedPath.contains("/emojis") -> sampleEmojiJson
                request.url.encodedPath.endsWith("/profile") -> ""
                else -> sampleApplicationJson
            }
            respond(
                content = content,
                status = if (content.isEmpty()) HttpStatusCode.NoContent else HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val appClient = ApplicationClient("app_123", restClient)

        val botApp = appClient.getCurrentBotApplicationInformation()
        assertEquals("/api/v10/oauth2/applications/@me", requestedPath)
        assertEquals("app_123", botApp.id)

        val auth = appClient.getCurrentAuthorizationInformation()
        assertEquals("/api/v10/oauth2/@me", requestedPath)
        assertEquals(listOf("identify"), auth.scopes)

        appClient.editCurrentApplication(PatchApplication(description = "Only desc"))
        assertEquals("""{"description":"Only desc"}""", requestBody)

        appClient.createEmoji(CreateApplicationEmoji("sparkle", "data:image/png;base64,abc"))
        assertEquals("/api/v10/applications/app_123/emojis", requestedPath)
        assertFalse(requestBody!!.contains("roles"))

        appClient.updateEmoji("em_1", PatchApplicationEmoji("sparkle2"))
        assertEquals("/api/v10/applications/app_123/emojis/em_1", requestedPath)
        assertEquals("""{"name":"sparkle2"}""", requestBody)

        appClient.updateApplicationIdentityProfile(
            "user_456",
            "steam_789",
            UpdateApplicationIdentityProfile(
                data = ProfileData(dynamic = listOf(DynamicField.StringField("clan", "TopTier")))
            )
        )
        assertTrue(requestBody!!.contains("\"type\":1"))
        assertFalse(requestBody!!.contains("\"username\""))
    }
}
