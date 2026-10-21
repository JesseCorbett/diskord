package com.jessecorbett.diskord.util.interaction

/**
 * Represents the scope of an Application Command (Global or specific Guild).
 */
public sealed interface CommandScope {
    /**
     * Globally scoped commands, available in all guilds and/or direct messages.
     */
    public data object Global : CommandScope {
        override fun toString(): String = "Global"
    }

    /**
     * Guild-scoped commands, available only in the specified guild.
     *
     * @property guildId The ID of the guild.
     */
    public data class Guild(public val guildId: String) : CommandScope {
        override fun toString(): String = "Guild($guildId)"
    }
}
