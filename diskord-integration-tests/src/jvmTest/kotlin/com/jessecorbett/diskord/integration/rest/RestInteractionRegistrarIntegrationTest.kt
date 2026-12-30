package com.jessecorbett.diskord.integration.rest

import com.jessecorbett.diskord.api.interaction.CreateCommand
import com.jessecorbett.diskord.api.interaction.InteractionContextType
import com.jessecorbett.diskord.integration.IntegrationTestConfig
import com.jessecorbett.diskord.util.interaction.CommandScope
import com.jessecorbett.diskord.util.interaction.InteractionRegistrar
import com.jessecorbett.diskord.util.interaction.SyncOptions
import com.jessecorbett.diskord.util.interaction.syncGuildCommands
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class RestInteractionRegistrarIntegrationTest {

    @BeforeEach
    fun setUp() {
        IntegrationTestConfig.ensureConfigured()
    }

    @Test
    fun testIntelligentInteractionRegistrationLifecycle() = runTest {
        val runId = Random.nextInt(100000, 999999)
        val cmdAName = "it_reg_a_$runId"
        val cmdBName = "it_reg_b_$runId"
        val commandClient = IntegrationTestConfig.getCommandClient()
        val guildId = IntegrationTestConfig.guildId

        val createdCommandIds = mutableListOf<String>()

        try {
            val registrar = InteractionRegistrar(commandClient)

            // Step 1: Initial registration of cmdA
            val initialCmdA = CreateCommand(
                name = cmdAName,
                description = "Initial description for command A"
            )

            val initialResult = registrar.syncGuild(
                guildId = guildId,
                commands = listOf(initialCmdA),
                options = SyncOptions(deleteUnregistered = false)
            )

            assertEquals(1, initialResult.created.size, "cmdA should be created")
            assertEquals(0, initialResult.updated.size)
            assertEquals(0, initialResult.unchanged.size)
            val createdCmdA = initialResult.created.first()
            assertEquals(cmdAName, createdCmdA.name)
            assertNotNull(createdCmdA.id)
            createdCommandIds += createdCmdA.id

            // Step 2: Idempotent re-sync (no changes) -> Should NOT make any write/patch requests
            val idempotentResult = registrar.syncGuild(
                guildId = guildId,
                commands = listOf(initialCmdA),
                options = SyncOptions(deleteUnregistered = false)
            )

            assertEquals(0, idempotentResult.created.size, "Should not create duplicate command")
            assertEquals(0, idempotentResult.updated.size, "Should not update identical command")
            assertTrue(idempotentResult.unchanged.any { it.id == createdCmdA.id }, "cmdA should be detected as unchanged")

            // Step 3: Delta update -> Modify description of cmdA and add new cmdB
            val updatedCmdA = initialCmdA.copy(description = "Updated description for command A")
            val newCmdB = CreateCommand(
                name = cmdBName,
                description = "New command B description"
            )

            val deltaResult = registrar.syncGuild(
                guildId = guildId,
                commands = listOf(updatedCmdA, newCmdB),
                options = SyncOptions(deleteUnregistered = false)
            )

            assertEquals(1, deltaResult.created.size, "cmdB should be created")
            val createdCmdB = deltaResult.created.first()
            assertEquals(cmdBName, createdCmdB.name)
            createdCommandIds += createdCmdB.id

            assertEquals(1, deltaResult.updated.size, "cmdA should be updated")
            val updatedPair = deltaResult.updated.first()
            assertEquals(createdCmdA.id, updatedPair.updated.id, "Updated command should preserve command ID")
            assertEquals("Updated description for command A", updatedPair.updated.description)

            // Step 4: Verify via DSL extension as well
            val dslResult = commandClient.syncGuildCommands(
                guildId = guildId,
                commands = listOf(updatedCmdA, newCmdB),
                options = SyncOptions(deleteUnregistered = false)
            )
            assertEquals(0, dslResult.created.size)
            assertEquals(0, dslResult.updated.size)
            assertEquals(2, dslResult.unchanged.size)

        } finally {
            // Clean up all commands created by this test run
            for (id in createdCommandIds) {
                try {
                    commandClient.deleteGuildCommand(guildId, id)
                } catch (e: Exception) {
                    // Ignore cleanup failures
                }
            }
        }
    }

    @Test
    fun testBotInteractionsDslRegistrationAndIdempotentGuildNoDmSync() = runTest {
        val runId = Random.nextInt(100000, 999999)
        val cmdName = "it_bot_dsl_$runId"
        val groupName = "it_bot_grp_$runId"
        val guildId = IntegrationTestConfig.guildId
        val commandClient = IntegrationTestConfig.getCommandClient()
        val registrar = InteractionRegistrar(commandClient)

        val bot = IntegrationTestConfig.buildTestBot {
            interactions {
                autoSync = false
                syncOptions = SyncOptions(deleteUnregistered = false)

                guild(guildId) {
                    slashCommand(cmdName, "Bot DSL guild command") {
                        contexts = setOf(InteractionContextType.GUILD)
                        val text by string("text", "Text argument") {
                            autocomplete { listOf(focusedValue) }
                        }
                        handle { respond(text()) }
                    }

                    commandGroup(groupName, "Bot DSL command group") {
                        subcommand("ping", "Ping subcommand") {
                            handle { respond("pong") }
                        }
                    }
                }
            }
        }

        val createdIds = mutableListOf<String>()
        try {
            // First sync creates both declared guild commands
            val firstSync = bot.interactions.sync(registrar)
            val firstGuild = firstSync.forScope(CommandScope.Guild(guildId))
            assertNotNull(firstGuild)
            assertEquals(2, firstGuild.created.size, "Both bot DSL guild commands should be created")
            createdIds += firstGuild.created.map { it.id }

            // Second sync must be a complete no-op even with allowedInDms = false on a guild command
            val secondSync = bot.interactions.sync(registrar)
            val secondGuild = secondSync.forScope(CommandScope.Guild(guildId))
            assertNotNull(secondGuild)
            assertEquals(0, secondGuild.created.size)
            assertEquals(0, secondGuild.updated.size, "Guild command with allowedInDms = false must not re-register")
            assertEquals(2, secondGuild.unchanged.size)
        } finally {
            for (id in createdIds) {
                try {
                    commandClient.deleteGuildCommand(guildId, id)
                } catch (_: Exception) {
                    // Ignore cleanup failures
                }
            }
        }
    }
}
