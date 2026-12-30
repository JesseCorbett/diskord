package com.jessecorbett.diskord.util.interaction

import com.jessecorbett.diskord.api.common.Permission
import com.jessecorbett.diskord.api.common.Permissions
import com.jessecorbett.diskord.api.interaction.CommandIntegrationType
import com.jessecorbett.diskord.api.interaction.CreateCommand
import com.jessecorbett.diskord.api.interaction.InteractionContextType
import com.jessecorbett.diskord.api.interaction.command.Command
import com.jessecorbett.diskord.api.interaction.command.CommandOption
import com.jessecorbett.diskord.api.interaction.command.CommandType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CommandComparisonTest {

    private val baseCommand = Command(
        id = "1001",
        type = CommandType.ChatInput,
        applicationId = "app-123",
        guildId = null,
        name = "test-cmd",
        localizedNames = mapOf("es-ES" to "comando-prueba"),
        description = "Test description",
        localizedDescriptions = mapOf("es-ES" to "Descripcion de prueba"),
        options = listOf(
            CommandOption(
                type = 3, // String
                name = "arg1",
                description = "Argument 1",
                required = true
            )
        ),
        defaultMemberPermissions = Permissions.of(Permission.SEND_MESSAGES),
        availableInDMs = true,
        nsfw = false,
        integrationTypes = setOf(CommandIntegrationType.GUILD),
        contexts = setOf(InteractionContextType.GUILD),
        version = "1"
    )

    private val matchingCreateCommand = CreateCommand(
        name = "test-cmd",
        localizedNames = mapOf("es-ES" to "comando-prueba"),
        description = "Test description",
        localizedDescriptions = mapOf("es-ES" to "Descripcion de prueba"),
        options = listOf(
            CommandOption(
                type = 3,
                name = "arg1",
                description = "Argument 1",
                required = true
            )
        ),
        defaultPermission = Permissions.of(Permission.SEND_MESSAGES),
        allowedInDms = true,
        nsfw = false,
        type = CommandType.ChatInput,
        integrationTypes = setOf(CommandIntegrationType.GUILD),
        contexts = setOf(InteractionContextType.GUILD)
    )

    @Test
    fun testIdenticalCommandMatches() {
        assertTrue(baseCommand.matches(matchingCreateCommand))
    }

    @Test
    fun testNameMismatch() {
        val diffName = matchingCreateCommand.copy(name = "different-name")
        assertFalse(baseCommand.matches(diffName))
    }

    @Test
    fun testDescriptionMismatch() {
        val diffDesc = matchingCreateCommand.copy(description = "Updated description")
        assertFalse(baseCommand.matches(diffDesc))
    }

    @Test
    fun testOptionMismatch() {
        // Changed required flag
        val diffOptions = matchingCreateCommand.copy(
            options = listOf(
                CommandOption(
                    type = 3,
                    name = "arg1",
                    description = "Argument 1",
                    required = false
                )
            )
        )
        assertFalse(baseCommand.matches(diffOptions))

        // Added option
        val addedOptions = matchingCreateCommand.copy(
            options = matchingCreateCommand.options!! + CommandOption(type = 5, name = "arg2", description = "Boolean flag")
        )
        assertFalse(baseCommand.matches(addedOptions))

        // Empty options vs null
        val emptyOptsCommand = baseCommand.copy(options = emptyList())
        val nullOptsCreate = matchingCreateCommand.copy(options = null)
        assertTrue(emptyOptsCommand.matches(nullOptsCreate))
    }

    @Test
    fun testPermissionsMismatch() {
        val diffPerms = matchingCreateCommand.copy(defaultPermission = Permissions.of(Permission.ADMINISTRATOR))
        assertFalse(baseCommand.matches(diffPerms))
    }

    @Test
    fun testDmMismatch() {
        val diffDm = matchingCreateCommand.copy(allowedInDms = false)
        assertFalse(baseCommand.matches(diffDm))
    }

    @Test
    fun testGuildCommandIgnoresGlobalOnlyDmIntegrationAndContextFields() {
        val existingGuildCommand = baseCommand.copy(
            guildId = "guild-999",
            availableInDMs = true,
            integrationTypes = emptySet(),
            contexts = null
        )
        val declaredGuildCommand = matchingCreateCommand.copy(
            allowedInDms = false,
            integrationTypes = setOf(CommandIntegrationType.GUILD, CommandIntegrationType.USER),
            contexts = setOf(InteractionContextType.GUILD)
        )
        assertTrue(existingGuildCommand.matches(declaredGuildCommand))
    }

    @Test
    fun testNsfwMismatch() {
        val diffNsfw = matchingCreateCommand.copy(nsfw = true)
        assertFalse(baseCommand.matches(diffNsfw))
    }

    @Test
    fun testLocalizationsMismatch() {
        val diffLoc = matchingCreateCommand.copy(
            localizedDescriptions = mapOf("fr" to "Description en francais")
        )
        assertFalse(baseCommand.matches(diffLoc))
    }

    @Test
    fun testContextMenuCommandIgnoresDescription() {
        val userCmd = Command(
            id = "2001",
            type = CommandType.User,
            applicationId = "app-123",
            name = "View User",
            description = "",
            version = "1"
        )
        val userCreate = CreateCommand(
            name = "View User",
            description = null, // or ""
            type = CommandType.User
        )
        assertTrue(userCmd.matches(userCreate))
    }

    @Test
    fun testToPatchConversion() {
        val patch = matchingCreateCommand.toPatch()
        assertEquals(matchingCreateCommand.name, patch.name)
        assertEquals(matchingCreateCommand.description, patch.description)
        assertEquals(matchingCreateCommand.options, patch.options)
        assertEquals(matchingCreateCommand.defaultPermission, patch.defaultMemberPermissions)
        assertEquals(matchingCreateCommand.allowedInDms, patch.allowedInDms)
        assertEquals(matchingCreateCommand.nsfw, patch.nsfw)
        assertEquals(matchingCreateCommand.integrationTypes, patch.integrationTypes)
        assertEquals(matchingCreateCommand.contexts, patch.contexts)
        assertEquals(matchingCreateCommand.localizedNames, patch.localizedNames)
        assertEquals(matchingCreateCommand.localizedDescriptions, patch.localizedDescriptions)
    }
}
