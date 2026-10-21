package com.jessecorbett.diskord.integration.rest

import com.jessecorbett.diskord.api.interaction.CreateCommand
import com.jessecorbett.diskord.integration.IntegrationTestConfig
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class RestGuildCommandIntegrationTest {

    @BeforeEach
    fun setUp() {
        IntegrationTestConfig.ensureConfigured()
    }

    @Test
    fun testGuildCommandLifecycle() = runTest {
        val runId = Random.nextInt(100000, 999999)
        val commandName = "it_ping_$runId"
        val commandClient = IntegrationTestConfig.getCommandClient()
        val guildId = IntegrationTestConfig.guildId

        var commandId: String? = null
        try {
            // 1. Create guild command
            val created = commandClient.createGuildCommand(
                guildId,
                CreateCommand(
                    name = commandName,
                    description = "Temporary integration test slash command"
                )
            )
            commandId = created.id
            assertNotNull(commandId)
            assertEquals(commandName, created.name)

            // 2. Fetch guild commands and verify our command is present
            val commands = commandClient.getGuildCommands(guildId)
            assertTrue(commands.any { it.id == commandId }, "Created command should appear in guild commands list")

            // 3. Fetch single command
            val fetched = commandClient.getGuildCommand(guildId, commandId)
            assertEquals(commandName, fetched.name)
        } finally {
            // Clean up: delete guild command
            if (commandId != null) {
                try {
                    commandClient.deleteGuildCommand(guildId, commandId)
                } catch (e: Exception) {
                    // Ignore cleanup error
                }
            }
        }
    }
}
