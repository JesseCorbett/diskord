package com.jessecorbett.diskord.util.interaction

import com.jessecorbett.diskord.api.interaction.CommandClient
import com.jessecorbett.diskord.api.interaction.CreateCommand
import com.jessecorbett.diskord.api.interaction.PatchCommand
import com.jessecorbett.diskord.api.interaction.command.Command
import io.github.oshai.kotlinlogging.KotlinLogging

/**
 * Intelligent registrar that synchronizes Application Commands with the Discord API.
 *
 * Compares declared commands against existing commands in the Discord API, only issuing `POST` or `PATCH`
 * when necessary, omitting up-to-date commands to conserve API rate limits, and pruning undeclared commands.
 *
 * @property commandClient The [CommandClient] used to interact with Discord's Application Commands API.
 */
public class InteractionRegistrar(public val commandClient: CommandClient) {
    private val logger = KotlinLogging.logger {}

    /**
     * Synchronizes globally scoped commands with the Discord API.
     *
     * @param commands The declared set of global commands.
     * @param options Configuration options governing deletion, dry-run, and localization settings.
     * @return [CommandSyncResult] detailing created, updated, unchanged, and deleted commands.
     */
    public suspend fun syncGlobal(
        commands: Collection<CreateCommand>,
        options: SyncOptions = SyncOptions.DEFAULT
    ): CommandSyncResult {
        return syncScope(
            scope = CommandScope.Global,
            commands = commands,
            options = options,
            fetchCommands = { commandClient.getGlobalCommands(withLocalizations = options.withLocalizations) },
            createCommand = { commandClient.createGlobalCommand(it) },
            updateCommand = { id, patch -> commandClient.updateGlobalCommand(id, patch) },
            deleteCommand = { id -> commandClient.deleteGlobalCommand(id) }
        )
    }

    /**
     * Synchronizes guild-scoped commands for the specified [guildId] with the Discord API.
     *
     * @param guildId The target guild ID.
     * @param commands The declared set of commands for this guild.
     * @param options Configuration options governing deletion, dry-run, and localization settings.
     * @return [CommandSyncResult] detailing created, updated, unchanged, and deleted commands.
     */
    public suspend fun syncGuild(
        guildId: String,
        commands: Collection<CreateCommand>,
        options: SyncOptions = SyncOptions.DEFAULT
    ): CommandSyncResult {
        return syncScope(
            scope = CommandScope.Guild(guildId),
            commands = commands,
            options = options,
            fetchCommands = { commandClient.getGuildCommands(guildId, withLocalizations = options.withLocalizations) },
            createCommand = { commandClient.createGuildCommand(guildId, it) },
            updateCommand = { id, patch -> commandClient.updateGuildCommand(guildId, id, patch) },
            deleteCommand = { id -> commandClient.deleteGuildCommand(guildId, id) }
        )
    }

    /**
     * Synchronizes multiple scopes (global and/or guild commands) defined in an [InteractionDeclaration].
     *
     * @param declaration The multi-scope declaration.
     * @param options Configuration options governing deletion, dry-run, and localization settings.
     * @return [MultiScopeSyncResult] containing results for all synchronized scopes.
     */
    public suspend fun sync(
        declaration: InteractionDeclaration,
        options: SyncOptions = SyncOptions.DEFAULT
    ): MultiScopeSyncResult {
        val results = mutableListOf<CommandSyncResult>()
        if (declaration.hasGlobalCommands || declaration.syncGlobalScope) {
            results += syncGlobal(declaration.globalCommands, options)
        }
        for ((guildId, guildCommands) in declaration.guildCommands) {
            results += syncGuild(guildId, guildCommands, options)
        }
        return MultiScopeSyncResult(results)
    }

    private suspend fun syncScope(
        scope: CommandScope,
        commands: Collection<CreateCommand>,
        options: SyncOptions,
        fetchCommands: suspend () -> List<Command>,
        createCommand: suspend (CreateCommand) -> Command,
        updateCommand: suspend (String, PatchCommand) -> Command,
        deleteCommand: suspend (String) -> Unit
    ): CommandSyncResult {
        logger.info { "Starting interaction synchronization for scope: $scope (${commands.size} declared commands)" }

        val existingCommands = fetchCommands()
        val existingByKey = existingCommands.associateBy { it.key }
        val declaredByKey = commands.associateBy { it.key }

        val created = mutableListOf<Command>()
        val updated = mutableListOf<CommandUpdatePair>()
        val unchanged = mutableListOf<Command>()
        val deleted = mutableListOf<Command>()

        for (declared in commands) {
            val key = declared.key
            val existing = existingByKey[key]

            if (existing == null) {
                // Command does not exist -> CREATE
                if (options.dryRun) {
                    logger.info { "[DryRun] Would create command '${declared.name}' (${declared.type}) in scope $scope" }
                    created += Command(
                        id = "dry-run-${declared.name}",
                        type = declared.type,
                        applicationId = commandClient.applicationId,
                        guildId = (scope as? CommandScope.Guild)?.guildId,
                        name = declared.name,
                        localizedNames = declared.localizedNames,
                        description = declared.description ?: "",
                        localizedDescriptions = declared.localizedDescriptions,
                        options = declared.options ?: emptyList(),
                        defaultMemberPermissions = declared.defaultPermission,
                        availableInDMs = declared.allowedInDms,
                        nsfw = declared.nsfw,
                        integrationTypes = declared.integrationTypes ?: emptySet(),
                        contexts = declared.contexts,
                        version = "0"
                    )
                } else {
                    logger.info { "Creating command '${declared.name}' (${declared.type}) in scope $scope" }
                    val newCommand = createCommand(declared)
                    created += newCommand
                }
            } else if (existing.matches(declared)) {
                // Command matches existing -> NO-OP
                logger.debug { "Command '${declared.name}' (${declared.type}) in scope $scope is up-to-date" }
                unchanged += existing
            } else {
                // Command exists but differs -> UPDATE via PATCH
                if (options.dryRun) {
                    logger.info { "[DryRun] Would update command '${declared.name}' (${declared.type}, id=${existing.id}) in scope $scope" }
                    val simulatedUpdated = existing.copy(
                        description = declared.description ?: existing.description,
                        localizedNames = declared.localizedNames ?: existing.localizedNames,
                        localizedDescriptions = declared.localizedDescriptions ?: existing.localizedDescriptions,
                        options = declared.options ?: emptyList(),
                        defaultMemberPermissions = declared.defaultPermission,
                        availableInDMs = declared.allowedInDms,
                        nsfw = declared.nsfw,
                        integrationTypes = declared.integrationTypes ?: existing.integrationTypes,
                        contexts = declared.contexts ?: existing.contexts
                    )
                    updated += CommandUpdatePair(previous = existing, updated = simulatedUpdated)
                } else {
                    logger.info { "Updating command '${declared.name}' (${declared.type}, id=${existing.id}) in scope $scope" }
                    val updatedCmd = updateCommand(existing.id, declared.toPatch())
                    updated += CommandUpdatePair(previous = existing, updated = updatedCmd)
                }
            }
        }

        // Check for commands to delete
        if (options.deleteUnregistered) {
            for (existing in existingCommands) {
                if (existing.key !in declaredByKey) {
                    if (options.dryRun) {
                        logger.info { "[DryRun] Would delete command '${existing.name}' (${existing.type}, id=${existing.id}) in scope $scope" }
                        deleted += existing
                    } else {
                        logger.info { "Deleting command '${existing.name}' (${existing.type}, id=${existing.id}) in scope $scope" }
                        deleteCommand(existing.id)
                        deleted += existing
                    }
                }
            }
        }

        logger.info {
            "Completed synchronization for scope $scope: " +
                "${created.size} created, ${updated.size} updated, ${unchanged.size} unchanged, ${deleted.size} deleted"
        }

        return CommandSyncResult(
            scope = scope,
            created = created,
            updated = updated,
            unchanged = unchanged,
            deleted = deleted
        )
    }
}
