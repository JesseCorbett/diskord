package com.jessecorbett.diskord.util.interaction

import com.jessecorbett.diskord.api.interaction.CreateCommand
import com.jessecorbett.diskord.api.interaction.PatchCommand
import com.jessecorbett.diskord.api.interaction.command.Command
import com.jessecorbett.diskord.api.interaction.command.CommandOption
import com.jessecorbett.diskord.api.interaction.command.CommandType

/**
 * Unique key identifying an application command within a given scope.
 *
 * In Discord, commands are unique per scope (global or guild) by their lowercase [name] and [type].
 *
 * @property name The lowercase name of the command.
 * @property type The command type (ChatInput, User, Message).
 */
public data class CommandKey(
    public val name: String,
    public val type: CommandType
)

/**
 * Returns the [CommandKey] for this [Command].
 */
public val Command.key: CommandKey
    get() = CommandKey(name.lowercase(), type)

/**
 * Returns the [CommandKey] for this [CreateCommand].
 */
public val CreateCommand.key: CommandKey
    get() = CommandKey(name.lowercase(), type)

/**
 * Converts a [CreateCommand] definition into an equivalent [PatchCommand] for in-place updates.
 */
public fun CreateCommand.toPatch(): PatchCommand = PatchCommand(
    name = name,
    localizedNames = localizedNames,
    description = description,
    localizedDescriptions = localizedDescriptions,
    options = options,
    defaultMemberPermissions = defaultPermission,
    allowedInDms = allowedInDms,
    nsfw = nsfw,
    integrationTypes = integrationTypes,
    contexts = contexts,
    handler = handler
)

/**
 * Performs a deep structural comparison to determine if an existing [Command] in the Discord API
 * already matches the [declared] command definition, requiring no update.
 */
public fun Command.matches(declared: CreateCommand): Boolean {
    if (this.key != declared.key) return false

    // Descriptions: ChatInput and PrimaryEntryPoint commands compare descriptions; User/Message context commands ignore it
    if (type == CommandType.ChatInput || type == CommandType.PrimaryEntryPoint) {
        val declaredDesc = declared.description ?: ""
        if (description != declaredDesc) return false
    }

    // Entry point handler type
    if (declared.handler != null && handler != declared.handler) return false

    // Name and Description Localizations (normalize null to empty)
    val existingNameLoc = localizedNames ?: emptyMap()
    val declaredNameLoc = declared.localizedNames ?: emptyMap()
    if (existingNameLoc != declaredNameLoc) return false

    val existingDescLoc = localizedDescriptions ?: emptyMap()
    val declaredDescLoc = declared.localizedDescriptions ?: emptyMap()
    if (existingDescLoc != declaredDescLoc) return false

    // Options (subcommands, arguments, choices)
    val existingOpts = normalizeOptions(options)
    val declaredOpts = normalizeOptions(declared.options)
    if (existingOpts != declaredOpts) return false

    // Permissions
    if (defaultMemberPermissions != declared.defaultPermission) return false

    // NSFW flag
    if (nsfw != declared.nsfw) return false

    // Global-only fields: Discord ignores dm_permission, integration_types, and contexts on guild commands
    if (guildId == null) {
        if (availableInDMs != declared.allowedInDms) return false

        if (declared.integrationTypes != null && integrationTypes != declared.integrationTypes) {
            return false
        }

        if (declared.contexts != null && contexts != declared.contexts) {
            return false
        }
    }

    return true
}

private fun normalizeOptions(options: List<CommandOption>?): List<CommandOption> {
    return options?.map { it.normalized() } ?: emptyList()
}

private fun CommandOption.normalized(): CommandOption {
    return copy(
        localizedNames = localizedNames.ifEmpty { emptyMap() },
        nameLocalized = null,
        localizedDescriptions = localizedDescriptions.ifEmpty { emptyMap() },
        descriptionLocalized = null,
        options = options.map { it.normalized() },
        choices = choices.map { choice ->
            choice.copy(
                localizedNames = choice.localizedNames.ifEmpty { emptyMap() },
                nameLocalized = null
            )
        }
    )
}
