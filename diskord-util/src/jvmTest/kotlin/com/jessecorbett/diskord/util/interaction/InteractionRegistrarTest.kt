package com.jessecorbett.diskord.util.interaction

import com.jessecorbett.diskord.api.DiscordUserType
import com.jessecorbett.diskord.api.interaction.CommandClient
import com.jessecorbett.diskord.api.interaction.CreateCommand
import com.jessecorbett.diskord.api.interaction.command.Command
import com.jessecorbett.diskord.api.interaction.command.CommandOption
import com.jessecorbett.diskord.api.interaction.command.CommandType
import com.jessecorbett.diskord.internal.client.DefaultRestClient
import com.jessecorbett.diskord.util.defaultJson
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class InteractionRegistrarTest {

    private val appId = "123456789012345678"

    private fun commandJson(cmd: Command): String =
        defaultJson.encodeToString(Command.serializer(), cmd)

    private fun commandsJson(cmds: List<Command>): String =
        defaultJson.encodeToString(cmds)

    @Test
    fun testSyncCreatesNewCommands() = runTest {
        val capturedMethods = mutableListOf<HttpMethod>()

        val engine = MockEngine { request ->
            capturedMethods += request.method
            when (request.method) {
                HttpMethod.Get -> respond(
                    content = "[]",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
                HttpMethod.Post -> {
                    val created = Command(
                        id = "cmd-new-1",
                        name = "ping",
                        description = "Ping command",
                        applicationId = appId,
                        version = "1"
                    )
                    respond(
                        content = commandJson(created),
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json")
                    )
                }
                else -> error("Unexpected method ${request.method}")
            }
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val commandClient = CommandClient(appId, restClient)

        val result = commandClient.syncGlobalCommands(
            listOf(CreateCommand(name = "ping", description = "Ping command"))
        )

        assertEquals(1, result.created.size)
        assertEquals("ping", result.created[0].name)
        assertEquals("cmd-new-1", result.created[0].id)
        assertTrue(result.updated.isEmpty())
        assertTrue(result.unchanged.isEmpty())
        assertTrue(result.deleted.isEmpty())
        assertEquals(listOf(HttpMethod.Get, HttpMethod.Post), capturedMethods)
    }

    @Test
    fun testSyncIdenticalCommandsDoesNotMakeWriteRequests() = runTest {
        val existing = Command(
            id = "cmd-100",
            name = "ping",
            description = "Ping command",
            applicationId = appId,
            version = "1"
        )

        val capturedMethods = mutableListOf<HttpMethod>()

        val engine = MockEngine { request ->
            capturedMethods += request.method
            if (request.method == HttpMethod.Get) {
                respond(
                    content = commandsJson(listOf(existing)),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            } else {
                error("No mutating calls expected! Received: ${request.method} ${request.url}")
            }
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val commandClient = CommandClient(appId, restClient)

        val result = commandClient.syncGlobalCommands(
            listOf(CreateCommand(name = "ping", description = "Ping command"))
        )

        assertTrue(result.isUpToDate)
        assertEquals(0, result.totalChanges)
        assertEquals(1, result.unchanged.size)
        assertEquals("cmd-100", result.unchanged[0].id)
        assertTrue(result.created.isEmpty())
        assertTrue(result.updated.isEmpty())
        assertTrue(result.deleted.isEmpty())
        assertEquals(listOf(HttpMethod.Get), capturedMethods)
    }

    @Test
    fun testSyncUpdatesModifiedCommandInPlace() = runTest {
        val existing = Command(
            id = "cmd-100",
            name = "ping",
            description = "Old description",
            applicationId = appId,
            version = "1"
        )

        val capturedMethods = mutableListOf<HttpMethod>()

        val engine = MockEngine { request ->
            capturedMethods += request.method
            when (request.method) {
                HttpMethod.Get -> respond(
                    content = commandsJson(listOf(existing)),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
                HttpMethod.Patch -> {
                    val updated = existing.copy(description = "New description")
                    respond(
                        content = commandJson(updated),
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json")
                    )
                }
                else -> error("Unexpected method ${request.method}")
            }
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val commandClient = CommandClient(appId, restClient)

        val result = commandClient.syncGlobalCommands(
            listOf(CreateCommand(name = "ping", description = "New description"))
        )

        assertFalse(result.isUpToDate)
        assertEquals(1, result.updated.size)
        assertEquals("Old description", result.updated[0].previous.description)
        assertEquals("New description", result.updated[0].updated.description)
        assertEquals("cmd-100", result.updated[0].updated.id) // ID preserved!
        assertTrue(result.created.isEmpty())
        assertTrue(result.unchanged.isEmpty())
        assertTrue(result.deleted.isEmpty())
        assertEquals(listOf(HttpMethod.Get, HttpMethod.Patch), capturedMethods)
    }

    @Test
    fun testSyncDeletesUndeclaredCommandsWhenDeleteUnregisteredIsTrue() = runTest {
        val kept = Command(
            id = "cmd-1",
            name = "ping",
            description = "Ping command",
            applicationId = appId,
            version = "1"
        )
        val stale = Command(
            id = "cmd-2",
            name = "old-command",
            description = "Should be deleted",
            applicationId = appId,
            version = "1"
        )

        val capturedPaths = mutableListOf<String>()

        val engine = MockEngine { request ->
            capturedPaths += "${request.method.value} ${request.url.encodedPath}"
            when (request.method) {
                HttpMethod.Get -> respond(
                    content = commandsJson(listOf(kept, stale)),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
                HttpMethod.Delete -> respond(
                    content = "",
                    status = HttpStatusCode.NoContent
                )
                else -> error("Unexpected method ${request.method}")
            }
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val commandClient = CommandClient(appId, restClient)

        val result = commandClient.syncGlobalCommands(
            listOf(CreateCommand(name = "ping", description = "Ping command")),
            SyncOptions(deleteUnregistered = true)
        )

        assertEquals(1, result.deleted.size)
        assertEquals("old-command", result.deleted[0].name)
        assertEquals("cmd-2", result.deleted[0].id)
        assertEquals(1, result.unchanged.size)
        assertTrue(result.created.isEmpty())
        assertTrue(result.updated.isEmpty())
        assertTrue(capturedPaths.contains("DELETE /api/v10/applications/$appId/commands/cmd-2"))
    }

    @Test
    fun testSyncPreservesUndeclaredCommandsWhenDeleteUnregisteredIsFalse() = runTest {
        val kept = Command(
            id = "cmd-1",
            name = "ping",
            description = "Ping command",
            applicationId = appId,
            version = "1"
        )
        val stale = Command(
            id = "cmd-2",
            name = "old-command",
            description = "Should NOT be deleted",
            applicationId = appId,
            version = "1"
        )

        val engine = MockEngine { request ->
            if (request.method == HttpMethod.Get) {
                respond(
                    content = commandsJson(listOf(kept, stale)),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            } else {
                error("No mutating calls expected! Received: ${request.method}")
            }
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val commandClient = CommandClient(appId, restClient)

        val result = commandClient.syncGlobalCommands(
            listOf(CreateCommand(name = "ping", description = "Ping command")),
            SyncOptions(deleteUnregistered = false)
        )

        assertTrue(result.deleted.isEmpty())
        assertEquals(1, result.unchanged.size)
        assertTrue(result.isUpToDate)
    }

    @Test
    fun testDryRunPerformsNoMutatingCalls() = runTest {
        val stale = Command(
            id = "cmd-old",
            name = "old-cmd",
            description = "Stale command",
            applicationId = appId,
            version = "1"
        )

        val engine = MockEngine { request ->
            if (request.method == HttpMethod.Get) {
                respond(
                    content = commandsJson(listOf(stale)),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            } else {
                error("No mutating calls allowed during dry run! Received: ${request.method}")
            }
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val commandClient = CommandClient(appId, restClient)

        val result = commandClient.syncGlobalCommands(
            listOf(CreateCommand(name = "new-cmd", description = "Brand new command")),
            SyncOptions(dryRun = true)
        )

        assertEquals(1, result.created.size)
        assertEquals("new-cmd", result.created[0].name)
        assertEquals(1, result.deleted.size)
        assertEquals("old-cmd", result.deleted[0].name)
        assertEquals(2, result.totalChanges)
        assertFalse(result.isUpToDate)
    }

    @Test
    fun testDslMultiScopeRegistration() = runTest {
        val guildId = "987654321098765432"

        val engine = MockEngine { request ->
            respond(
                content = "[]",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val commandClient = CommandClient(appId, restClient)

        val multiResult = commandClient.registerInteractions(SyncOptions(dryRun = true)) {
            global {
                slashCommand("ping", "Ping the bot")
                userCommand("Inspect User")
            }
            guild(guildId) {
                slashCommand("guild-only", "Guild only command")
                messageCommand("Pin Message")
            }
        }

        assertEquals(2, multiResult.results.size)

        val globalResult = multiResult.forScope(CommandScope.Global)
        assertEquals(2, globalResult?.created?.size)

        val guildResult = multiResult.forScope(CommandScope.Guild(guildId))
        assertEquals(2, guildResult?.created?.size)
    }

    @Test
    fun testSyncGuildCommandWithAllowedInDmsFalseDoesNotReRegister() = runTest {
        val guildId = "987654321098765432"
        val existing = Command(
            id = "cmd-guild-1",
            name = "guild-only",
            description = "Guild only command",
            applicationId = appId,
            guildId = guildId,
            availableInDMs = true,
            version = "1"
        )

        val engine = MockEngine { request ->
            if (request.method == HttpMethod.Get) {
                respond(
                    content = commandsJson(listOf(existing)),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            } else {
                error("No mutating calls expected for up-to-date guild command! Received: ${request.method} ${request.url}")
            }
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val commandClient = CommandClient(appId, restClient)

        val result = commandClient.syncGuildCommands(
            guildId,
            listOf(CreateCommand(name = "guild-only", description = "Guild only command", allowedInDms = false))
        )

        assertTrue(result.isUpToDate)
        assertEquals(1, result.unchanged.size)
    }
}
