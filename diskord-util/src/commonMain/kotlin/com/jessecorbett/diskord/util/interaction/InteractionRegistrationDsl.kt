package com.jessecorbett.diskord.util.interaction

import com.jessecorbett.diskord.api.common.Permissions
import com.jessecorbett.diskord.api.interaction.CommandClient
import com.jessecorbett.diskord.api.interaction.CommandIntegrationType
import com.jessecorbett.diskord.api.interaction.CreateCommand
import com.jessecorbett.diskord.api.interaction.InteractionContextType
import com.jessecorbett.diskord.api.interaction.command.CommandOption
import com.jessecorbett.diskord.api.interaction.command.CommandType

/**
 * Representation of declared commands grouped by scope.
 *
 * @property globalCommands Declared global commands.
 * @property syncGlobalScope Whether global scope should be synchronized (even if empty, to prune global commands).
 * @property guildCommands Declared guild commands mapped by guild ID.
 */
public data class InteractionDeclaration(
    public val globalCommands: List<CreateCommand> = emptyList(),
    public val syncGlobalScope: Boolean = false,
    public val guildCommands: Map<String, List<CreateCommand>> = emptyMap()
) {
    public val hasGlobalCommands: Boolean get() = globalCommands.isNotEmpty()
}

/**
 * Builder for declaring commands within a specific scope.
 */
public class CommandScopeBuilder {
    internal val commands = mutableListOf<CreateCommand>()

    /**
     * Appends an existing [CreateCommand] instance.
     */
    public fun command(command: CreateCommand) {
        commands += command
    }

    /**
     * Declares a ChatInput (slash) command.
     */
    public fun slashCommand(
        name: String,
        description: String,
        options: List<CommandOption>? = null,
        defaultPermission: Permissions? = null,
        allowedInDms: Boolean = true,
        nsfw: Boolean = false,
        integrationTypes: Set<CommandIntegrationType>? = null,
        contexts: Set<InteractionContextType>? = null,
        localizedNames: Map<String, String>? = null,
        localizedDescriptions: Map<String, String>? = null
    ) {
        commands += CreateCommand(
            name = name,
            description = description,
            options = options,
            defaultPermission = defaultPermission,
            allowedInDms = allowedInDms,
            nsfw = nsfw,
            type = CommandType.ChatInput,
            integrationTypes = integrationTypes,
            contexts = contexts,
            localizedNames = localizedNames,
            localizedDescriptions = localizedDescriptions
        )
    }

    /**
     * Declares a User context menu command.
     */
    public fun userCommand(
        name: String,
        defaultPermission: Permissions? = null,
        allowedInDms: Boolean = true,
        nsfw: Boolean = false,
        integrationTypes: Set<CommandIntegrationType>? = null,
        contexts: Set<InteractionContextType>? = null,
        localizedNames: Map<String, String>? = null
    ) {
        commands += CreateCommand(
            name = name,
            description = "",
            defaultPermission = defaultPermission,
            allowedInDms = allowedInDms,
            nsfw = nsfw,
            type = CommandType.User,
            integrationTypes = integrationTypes,
            contexts = contexts,
            localizedNames = localizedNames
        )
    }

    /**
     * Declares a Message context menu command.
     */
    public fun messageCommand(
        name: String,
        defaultPermission: Permissions? = null,
        allowedInDms: Boolean = true,
        nsfw: Boolean = false,
        integrationTypes: Set<CommandIntegrationType>? = null,
        contexts: Set<InteractionContextType>? = null,
        localizedNames: Map<String, String>? = null
    ) {
        commands += CreateCommand(
            name = name,
            description = "",
            defaultPermission = defaultPermission,
            allowedInDms = allowedInDms,
            nsfw = nsfw,
            type = CommandType.Message,
            integrationTypes = integrationTypes,
            contexts = contexts,
            localizedNames = localizedNames
        )
    }
}

/**
 * Fluent builder for declaring commands across global and guild scopes.
 */
public class InteractionDeclarationBuilder {
    internal val globalScopeBuilder = CommandScopeBuilder()
    internal var syncGlobalScope: Boolean = false
    internal val guildScopeBuilders = mutableMapOf<String, CommandScopeBuilder>()

    /**
     * Declares commands for the global scope.
     */
    public fun global(block: CommandScopeBuilder.() -> Unit) {
        syncGlobalScope = true
        globalScopeBuilder.apply(block)
    }

    /**
     * Declares commands for the specified guild.
     *
     * @param guildId The target guild ID.
     */
    public fun guild(guildId: String, block: CommandScopeBuilder.() -> Unit) {
        guildScopeBuilders.getOrPut(guildId) { CommandScopeBuilder() }.apply(block)
    }

    /**
     * Builds the [InteractionDeclaration].
     */
    public fun build(): InteractionDeclaration = InteractionDeclaration(
        globalCommands = globalScopeBuilder.commands,
        syncGlobalScope = syncGlobalScope,
        guildCommands = guildScopeBuilders.mapValues { it.value.commands }
    )
}

/**
 * Accessor for creating an [InteractionRegistrar] backed by this [CommandClient].
 */
public val CommandClient.registrar: InteractionRegistrar
    get() = InteractionRegistrar(this)

/**
 * Synchronizes declared global commands with Discord.
 */
public suspend fun CommandClient.syncGlobalCommands(
    commands: Collection<CreateCommand>,
    options: SyncOptions = SyncOptions.DEFAULT
): CommandSyncResult = registrar.syncGlobal(commands, options)

/**
 * Synchronizes declared guild commands with Discord for the given [guildId].
 */
public suspend fun CommandClient.syncGuildCommands(
    guildId: String,
    commands: Collection<CreateCommand>,
    options: SyncOptions = SyncOptions.DEFAULT
): CommandSyncResult = registrar.syncGuild(guildId, commands, options)

/**
 * Synchronizes commands across multiple declared scopes using a type-safe DSL.
 */
public suspend fun CommandClient.registerInteractions(
    options: SyncOptions = SyncOptions.DEFAULT,
    builder: InteractionDeclarationBuilder.() -> Unit
): MultiScopeSyncResult = registrar.sync(InteractionDeclarationBuilder().apply(builder).build(), options)
