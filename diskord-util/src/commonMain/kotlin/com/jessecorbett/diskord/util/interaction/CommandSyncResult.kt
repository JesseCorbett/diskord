package com.jessecorbett.diskord.util.interaction

import com.jessecorbett.diskord.api.interaction.command.Command

/**
 * Details an in-place update for an existing command.
 *
 * @property previous The command state prior to the update.
 * @property updated The updated command state returned by Discord.
 */
public data class CommandUpdatePair(
    public val previous: Command,
    public val updated: Command
)

/**
 * Represents the result of synchronizing a collection of commands within a given scope.
 *
 * @property scope The scope in which synchronization occurred.
 * @property created Commands newly created in the Discord API.
 * @property updated Commands updated in the Discord API via PATCH.
 * @property unchanged Commands that were already up-to-date and required no API calls.
 * @property deleted Commands deleted from the Discord API because they were not declared.
 */
public data class CommandSyncResult(
    public val scope: CommandScope,
    public val created: List<Command> = emptyList(),
    public val updated: List<CommandUpdatePair> = emptyList(),
    public val unchanged: List<Command> = emptyList(),
    public val deleted: List<Command> = emptyList()
) {
    /**
     * Total number of mutating operations performed (or simulated in dry-run mode).
     */
    public val totalChanges: Int get() = created.size + updated.size + deleted.size

    /**
     * True if no mutations were necessary because all commands were already up-to-date.
     */
    public val isUpToDate: Boolean get() = totalChanges == 0
}

/**
 * Aggregated synchronization results across multiple scopes (global and/or multiple guilds).
 *
 * @property results Individual scope results.
 */
public data class MultiScopeSyncResult(
    public val results: List<CommandSyncResult>
) {
    public val totalChanges: Int get() = results.sumOf { it.totalChanges }
    public val isUpToDate: Boolean get() = results.all { it.isUpToDate }

    public fun forScope(scope: CommandScope): CommandSyncResult? =
        results.firstOrNull { it.scope == scope }
}
