package com.jessecorbett.diskord.api.interaction

import com.jessecorbett.diskord.api.interaction.command.Command
import com.jessecorbett.diskord.api.interaction.command.CommandPermissions
import com.jessecorbett.diskord.api.interaction.command.EditCommandPermissionsRequest
import com.jessecorbett.diskord.api.interaction.command.GuildCommandPermissions
import com.jessecorbett.diskord.api.interaction.command.PartialGuildCommandPermissions
import com.jessecorbett.diskord.internal.client.RestClient
import com.jessecorbett.diskord.util.DiskordInternals
import io.ktor.client.call.*
import io.ktor.client.request.setBody
import kotlin.jvm.JvmName

@OptIn(DiskordInternals::class)
public class CommandClient(public val applicationId: String, client: RestClient) : RestClient by client {
    /**
     * Fetch all global application commands for this application.
     *
     * @param withLocalizations Whether to include full localization dictionaries.
     * @return The list of global [Command]s.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getGlobalCommands(withLocalizations: Boolean = false): List<Command> {
        val query = if (withLocalizations) "?with_localizations=true" else ""
        return GET("/applications/$applicationId/commands", query).body()
    }

    /**
     * Create or upsert a global application command.
     *
     * @param command The command definition.
     * @return The created or updated [Command].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun createGlobalCommand(command: CreateCommand): Command {
        return POST("/applications/$applicationId/commands", omitNulls = true) { setBody(command) }.body()
    }

    /**
     * Fetch a specific global application command.
     *
     * @param commandId The ID of the command.
     * @param withLocalizations Whether to include full localization dictionaries.
     * @return The [Command].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getGlobalCommand(commandId: String, withLocalizations: Boolean = false): Command {
        val query = if (withLocalizations) "?with_localizations=true" else ""
        return GET("/applications/$applicationId/commands", "/$commandId$query").body()
    }

    /**
     * Edit an existing global application command.
     *
     * @param commandId The ID of the command.
     * @param command The fields to update.
     * @return The updated [Command].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateGlobalCommand(commandId: String, command: PatchCommand): Command {
        return PATCH("/applications/$applicationId/commands", "/$commandId", omitNulls = true) {
            setBody(command)
        }.body()
    }

    /**
     * Delete a global application command.
     *
     * @param commandId The ID of the command.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun deleteGlobalCommand(commandId: String) {
        DELETE("/applications/$applicationId/commands", "/$commandId").body<Unit>()
    }

    /**
     * Overwrites all global commands with the provided [Command] objects.
     *
     * @param commands The commands to register.
     * @return The resulting list of registered [Command]s.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun bulkOverwriteGlobalCommands(commands: List<Command>): List<Command> {
        return PUT("/applications/$applicationId/commands", omitNulls = true) { setBody(commands) }.body()
    }

    /**
     * Overwrites all global commands with the provided definitions.
     *
     * @param commands The command definitions to register.
     * @return The resulting list of registered [Command]s.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    @JvmName("bulkOverwriteGlobalCreateCommands")
    public suspend fun bulkOverwriteGlobalCommands(commands: List<CreateCommand>): List<Command> {
        return PUT("/applications/$applicationId/commands", omitNulls = true) { setBody(commands) }.body()
    }

    /**
     * Fetch all guild application commands for this application in a specific guild.
     *
     * @param guildId The ID of the guild.
     * @param withLocalizations Whether to include full localization dictionaries.
     * @return The list of guild [Command]s.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getGuildCommands(guildId: String, withLocalizations: Boolean = false): List<Command> {
        val query = if (withLocalizations) "?with_localizations=true" else ""
        return GET("/applications/$applicationId/guilds/$guildId/commands", query).body()
    }

    /**
     * Create or upsert a guild application command.
     *
     * @param guildId The ID of the guild.
     * @param command The command definition.
     * @return The created or updated [Command].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun createGuildCommand(guildId: String, command: CreateCommand): Command {
        return POST("/applications/$applicationId/guilds/$guildId/commands", omitNulls = true) { setBody(command) }.body()
    }

    /**
     * Fetch a specific guild application command.
     *
     * @param guildId The ID of the guild.
     * @param commandId The ID of the command.
     * @param withLocalizations Whether to include full localization dictionaries.
     * @return The [Command].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getGuildCommand(guildId: String, commandId: String, withLocalizations: Boolean = false): Command {
        val query = if (withLocalizations) "?with_localizations=true" else ""
        return GET("/applications/$applicationId/guilds/$guildId/commands", "/$commandId$query").body()
    }

    /**
     * Edit an existing guild application command.
     *
     * @param guildId The ID of the guild.
     * @param commandId The ID of the command.
     * @param command The fields to update.
     * @return The updated [Command].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateGuildCommand(guildId: String, commandId: String, command: PatchCommand): Command {
        return PATCH("/applications/$applicationId/guilds/$guildId/commands", "/$commandId", omitNulls = true) {
            setBody(command)
        }.body()
    }

    /**
     * Delete a guild application command.
     *
     * @param guildId The ID of the guild.
     * @param commandId The ID of the command.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun deleteGuildCommand(guildId: String, commandId: String) {
        DELETE("/applications/$applicationId/guilds/$guildId/commands", "/$commandId").body<Unit>()
    }

    /**
     * Overwrites all guild commands with the provided [Command] objects.
     *
     * @param guildId The ID of the guild.
     * @param commands The commands to register.
     * @return The resulting list of registered [Command]s.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun bulkOverwriteGuildCommands(guildId: String, commands: List<Command>): List<Command> {
        return PUT("/applications/$applicationId/guilds/$guildId/commands", omitNulls = true) { setBody(commands) }.body()
    }

    /**
     * Overwrites all guild commands with the provided definitions.
     *
     * @param guildId The ID of the guild.
     * @param commands The command definitions to register.
     * @return The resulting list of registered [Command]s.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    @JvmName("bulkOverwriteGuildCreateCommands")
    public suspend fun bulkOverwriteGuildCommands(guildId: String, commands: List<CreateCommand>): List<Command> {
        return PUT("/applications/$applicationId/guilds/$guildId/commands", omitNulls = true) { setBody(commands) }.body()
    }

    /**
     * Fetch permissions for all commands for this application in a guild.
     *
     * @param guildId The ID of the guild.
     * @return The list of [GuildCommandPermissions].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getGuildCommandsPermissions(guildId: String): List<GuildCommandPermissions> {
        return GET("/applications/$applicationId/guilds/$guildId/commands/permissions").body()
    }

    /**
     * Fetch permissions for a specific command for this application in a guild.
     *
     * @param guildId The ID of the guild.
     * @param commandId The ID of the command (or application ID for default permissions).
     * @return The [GuildCommandPermissions].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getGuildCommandPermissions(guildId: String, commandId: String): GuildCommandPermissions {
        return GET("/applications/$applicationId/guilds/$guildId/commands", "/$commandId/permissions").body()
    }

    /**
     * Edit command permissions for a specific command in a guild.
     *
     * Note: Requires authentication with a Bearer token having the `applications.commands.permissions.update` scope.
     *
     * @param guildId The ID of the guild.
     * @param commandId The ID of the command.
     * @param permissions The permissions to set (max 100).
     * @return The updated [GuildCommandPermissions].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateGuildCommandPermissions(
        guildId: String,
        commandId: String,
        permissions: List<CommandPermissions>
    ): GuildCommandPermissions {
        return PUT("/applications/$applicationId/guilds/$guildId/commands", "/$commandId/permissions", omitNulls = true) {
            setBody(EditCommandPermissionsRequest(permissions))
        }.body()
    }

    /**
     * Batch edit application command permissions.
     *
     * Disabled by Discord with Permissions v2. Use [updateGuildCommandPermissions] instead.
     */
    @Deprecated("This endpoint has been disabled by Discord (Permissions v2). Use updateGuildCommandPermissions instead.")
    public suspend fun bulkUpdateGuildCommandPermissions(
        guildId: String,
        permissions: List<PartialGuildCommandPermissions>
    ) {
        PUT("/applications/$applicationId/guilds/$guildId/commands/permissions", omitNulls = true) {
            setBody(permissions)
        }.body<Unit>()
    }
}
