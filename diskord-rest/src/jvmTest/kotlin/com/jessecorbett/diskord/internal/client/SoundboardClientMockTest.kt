package com.jessecorbett.diskord.internal.client

import com.jessecorbett.diskord.api.DiscordUserType
import com.jessecorbett.diskord.api.soundboard.CreateGuildSoundboardSound
import com.jessecorbett.diskord.api.soundboard.ModifyGuildSoundboardSound
import com.jessecorbett.diskord.api.soundboard.SendSoundboardSound
import com.jessecorbett.diskord.api.soundboard.SoundboardClient
import io.ktor.client.engine.mock.*
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SoundboardClientMockTest {

    private val sampleSoundJson = """
        {
            "name": "airhorn",
            "sound_id": "sound_1",
            "volume": 0.8,
            "emoji_id": null,
            "emoji_name": "📢",
            "guild_id": null,
            "available": true,
            "user": null
        }
    """.trimIndent()

    private val sampleGuildSoundsJson = """
        {
            "items": [
                {
                    "name": "quack",
                    "sound_id": "sound_2",
                    "volume": 1.0,
                    "emoji_id": null,
                    "emoji_name": "🦆",
                    "guild_id": "guild_123",
                    "available": true,
                    "user": null
                }
            ]
        }
    """.trimIndent()

    @Test
    fun testListDefaultSounds() = runTest {
        var requestedPath: String? = null

        val engine = MockEngine { request ->
            requestedPath = request.url.fullPath
            respond(
                content = "[$sampleSoundJson]",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val soundboardClient = SoundboardClient(restClient)

        val sounds = soundboardClient.listDefaultSounds()
        assertEquals("/api/v10/soundboard-default-sounds", requestedPath)
        assertEquals(1, sounds.size)
        assertEquals("airhorn", sounds[0].name)
    }

    @Test
    fun testSendSound() = runTest {
        var requestedPath: String? = null
        var requestedMethod: HttpMethod? = null

        val engine = MockEngine { request ->
            requestedPath = request.url.fullPath
            requestedMethod = request.method
            respond(content = "", status = HttpStatusCode.NoContent)
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val soundboardClient = SoundboardClient(restClient)

        soundboardClient.sendSound("chan_voice_1", SendSoundboardSound("sound_1"))
        assertEquals("/api/v10/channels/chan_voice_1/send-soundboard-sound", requestedPath)
        assertEquals(HttpMethod.Post, requestedMethod)
    }

    @Test
    fun testGuildSoundboardCrud() = runTest {
        var requestedPath: String? = null
        var requestedMethod: HttpMethod? = null

        val engine = MockEngine { request ->
            requestedPath = request.url.fullPath
            requestedMethod = request.method
            when (request.method) {
                HttpMethod.Get -> respond(
                    content = sampleGuildSoundsJson,
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
                HttpMethod.Post -> respond(
                    content = sampleSoundJson,
                    status = HttpStatusCode.Created,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
                HttpMethod.Patch -> respond(
                    content = sampleSoundJson,
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
                HttpMethod.Delete -> respond(
                    content = "",
                    status = HttpStatusCode.NoContent
                )
                else -> error("Unexpected method: ${request.method}")
            }
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val soundboardClient = SoundboardClient(restClient)

        val guildSounds = soundboardClient.listGuildSounds("guild_123")
        assertEquals("/api/v10/guilds/guild_123/soundboard-sounds", requestedPath)
        assertEquals(1, guildSounds.size)

        soundboardClient.createGuildSound(
            "guild_123",
            CreateGuildSoundboardSound(name = "test", soundData = "data:audio/mp3;base64,...")
        )
        assertEquals("/api/v10/guilds/guild_123/soundboard-sounds", requestedPath)
        assertEquals(HttpMethod.Post, requestedMethod)

        soundboardClient.modifyGuildSound(
            "guild_123",
            "sound_1",
            ModifyGuildSoundboardSound(volume = 0.5),
            reason = "Lower volume"
        )
        assertEquals("/api/v10/guilds/guild_123/soundboard-sounds/sound_1", requestedPath)
        assertEquals(HttpMethod.Patch, requestedMethod)

        soundboardClient.deleteGuildSound("guild_123", "sound_1")
        assertEquals("/api/v10/guilds/guild_123/soundboard-sounds/sound_1", requestedPath)
        assertEquals(HttpMethod.Delete, requestedMethod)
    }

    @Test
    fun testModifyGuildSoundOmitsNullsAndEncodesReason() = runTest {
        var requestBody: String? = null
        var auditReason: String? = null

        val engine = MockEngine { request ->
            requestBody = request.body.toByteArray().decodeToString()
            auditReason = request.headers["X-Audit-Log-Reason"]
            respond(
                content = sampleSoundJson,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val soundboardClient = SoundboardClient(restClient)

        soundboardClient.modifyGuildSound(
            "guild_123",
            "sound_1",
            ModifyGuildSoundboardSound(volume = 0.5),
            reason = "Too loud"
        )
        assertEquals("""{"volume":0.5}""", requestBody)
        assertEquals("Too%20loud", auditReason)
    }
}
