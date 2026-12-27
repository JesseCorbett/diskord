package com.jessecorbett.diskord.internal.client

import com.jessecorbett.diskord.api.DiscordUserType
import com.jessecorbett.diskord.api.interaction.CommandClient
import com.jessecorbett.diskord.api.interaction.CreateCommand
import com.jessecorbett.diskord.api.interaction.PatchCommand
import com.jessecorbett.diskord.api.interaction.command.CommandPermissions
import com.jessecorbett.diskord.api.interaction.command.CommandPermissionsType
import com.jessecorbett.diskord.api.interaction.command.CommandType
import com.jessecorbett.diskord.api.interaction.command.EntryPointCommandHandlerType
import com.jessecorbett.diskord.util.defaultJson
import io.ktor.client.engine.mock.*
import io.ktor.http.*
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CommandClientMockTest {

    private val sampleCommandJson = """
        {
            "id": "cmd_100",
            "type": 1,
            "application_id": "app_123",
            "name": "ping",
            "description": "Ping!",
            "version": "999999999999999999"
        }
    """.trimIndent()

    private val samplePermissionsJson = """
        {
            "id": "cmd_100",
            "application_id": "app_123",
            "guild_id": "guild_456",
            "permissions": [
                {"id": "chan_789", "type": 3, "permission": false}
            ]
        }
    """.trimIndent()

    @Test
    fun testCreateAndUpdateGlobalCommandsOmitNullsAndEncodeIntType() = runTest {
        val capturedBodies = mutableListOf<String>()
        val capturedPaths = mutableListOf<String>()

        val engine = MockEngine { request ->
            capturedPaths += "${request.method.value} ${request.url.fullPath}"
            capturedBodies += (request.body as? TextContent)?.text.orEmpty()
            respond(
                content = sampleCommandJson,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val client = CommandClient("app_123", DefaultRestClient(DiscordUserType.BOT, "token", engine = engine))

        val created = client.createGlobalCommand(
            CreateCommand(
                name = "Launch",
                description = "Start activity",
                type = CommandType.PrimaryEntryPoint,
                handler = EntryPointCommandHandlerType.APP_HANDLER
            )
        )
        assertEquals("cmd_100", created.id)
        assertEquals("POST /api/v10/applications/app_123/commands", capturedPaths[0])

        val createObj = defaultJson.parseToJsonElement(capturedBodies[0]).jsonObject
        assertEquals(4, createObj["type"]?.jsonPrimitive?.int)
        assertEquals(1, createObj["handler"]?.jsonPrimitive?.int)
        assertNull(createObj["options"])
        assertNull(createObj["default_member_permissions"])

        client.updateGlobalCommand("cmd_100", PatchCommand(description = "New desc"))
        assertEquals("PATCH /api/v10/applications/app_123/commands/cmd_100", capturedPaths[1])

        val patchObj = defaultJson.parseToJsonElement(capturedBodies[1]).jsonObject
        assertEquals("New desc", patchObj["description"]?.jsonPrimitive?.content)
        assertFalse("name" in patchObj)
        assertFalse("options" in patchObj)
        assertFalse("nsfw" in patchObj)
    }

    @Test
    fun testUpdateGuildCommandPermissionsWrapsObjectAndReturnsGuildPermissions() = runTest {
        var capturedPath: String? = null
        var capturedMethod: HttpMethod? = null
        var capturedBody = ""

        val engine = MockEngine { request ->
            capturedPath = request.url.fullPath
            capturedMethod = request.method
            capturedBody = (request.body as? TextContent)?.text.orEmpty()
            respond(
                content = samplePermissionsJson,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val client = CommandClient("app_123", DefaultRestClient(DiscordUserType.BOT, "token", engine = engine))
        val updated = client.updateGuildCommandPermissions(
            guildId = "guild_456",
            commandId = "cmd_100",
            permissions = listOf(
                CommandPermissions(id = "chan_789", type = CommandPermissionsType.Channel, permission = false)
            )
        )

        assertEquals(HttpMethod.Put, capturedMethod)
        assertEquals("/api/v10/applications/app_123/guilds/guild_456/commands/cmd_100/permissions", capturedPath)

        val bodyObj = defaultJson.parseToJsonElement(capturedBody).jsonObject
        assertTrue("permissions" in bodyObj)
        val permsArray = bodyObj["permissions"]!!.jsonArray
        assertEquals(1, permsArray.size)
        assertEquals(3, permsArray[0].jsonObject["type"]?.jsonPrimitive?.int)

        assertEquals("cmd_100", updated.id)
        assertEquals("guild_456", updated.guildId)
        assertEquals(CommandPermissionsType.Channel, updated.permissions.single().type)
        assertFalse(updated.permissions.single().permission)
    }

    @Test
    fun testGetGlobalAndGuildCommandsWithLocalizations() = runTest {
        val paths = mutableListOf<String>()

        val engine = MockEngine { request ->
            paths += request.url.fullPath
            respond(
                content = "[$sampleCommandJson]",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val client = CommandClient("app_123", DefaultRestClient(DiscordUserType.BOT, "token", engine = engine))
        client.getGlobalCommands(withLocalizations = true)
        client.getGuildCommands("guild_456", withLocalizations = true)

        assertEquals(
            listOf(
                "/api/v10/applications/app_123/commands?with_localizations=true",
                "/api/v10/applications/app_123/guilds/guild_456/commands?with_localizations=true"
            ),
            paths
        )
    }
}
