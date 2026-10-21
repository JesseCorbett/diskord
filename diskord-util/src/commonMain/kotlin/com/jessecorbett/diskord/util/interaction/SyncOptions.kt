package com.jessecorbett.diskord.util.interaction

/**
 * Options controlling command registration and synchronization behavior.
 *
 * @property deleteUnregistered Whether to delete commands in the Discord API that were not declared in this sync call.
 * @property dryRun If true, computes and reports the delta without performing any mutating API calls (POST/PATCH/DELETE).
 * @property withLocalizations Whether to request localized names and descriptions when fetching existing commands.
 */
public data class SyncOptions(
    public val deleteUnregistered: Boolean = true,
    public val dryRun: Boolean = false,
    public val withLocalizations: Boolean = true
) {
    public companion object {
        public val DEFAULT: SyncOptions = SyncOptions()
    }
}
