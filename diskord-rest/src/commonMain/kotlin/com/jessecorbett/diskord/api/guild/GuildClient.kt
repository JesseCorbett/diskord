package com.jessecorbett.diskord.api.guild

import com.jessecorbett.diskord.api.common.*
import com.jessecorbett.diskord.api.common.audit.AuditLog
import com.jessecorbett.diskord.api.common.audit.AuditLogActionType
import com.jessecorbett.diskord.internal.client.RestClient
import com.jessecorbett.diskord.internal.client.auditLogReason
import com.jessecorbett.diskord.util.DiskordInternals
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.client.request.forms.*
import io.ktor.http.*
import com.jessecorbett.diskord.api.automod.*
import com.jessecorbett.diskord.api.channel.ActiveThreads
import com.jessecorbett.diskord.api.event.*
import com.jessecorbett.diskord.api.onboarding.*

/*
 * Note: Emoji don't follow standard rate limit behavior, and the API responses may not accurately reflect rate limits.
 * Diskord should handle any rate limit blocking automatically, but developers should be aware of this limitation.
 *
 * https://discordapp.com/developers/docs/resources/emoji
 */

/**
 * A REST client for a specific guild and its content
 *
 * @param guildId The id of the guild
 * @param client The REST client implementation
 */
@OptIn(DiskordInternals::class)
public class GuildClient(public val guildId: String, client: RestClient) : RestClient by client {

    /**
     * Get this guild's emoji.
     *
     * @return A list of the guild's custom emoji
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getEmoji(): List<Emoji> = GET("/guilds/$guildId/emojis").body()

    /**
     * Get a custom emoji.
     *
     * @param emojiId The emoji's id.
     *
     * @return The custom emoji.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getEmoji(emojiId: String): Emoji = GET("/guilds/$guildId/emojis", "/$emojiId").body()

    /**
     * Create a custom emoji.
     *
     * @param createEmoji The emoji to create.
     *
     * @return The created emoji.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun createEmoji(createEmoji: CreateEmoji, reason: String? = null): Emoji {
        return POST("/guilds/$guildId/emojis") {
            auditLogReason(reason)
            setBody(createEmoji)
        }.body()
    }

    /**
     * Update an emoji
     *
     * @param emojiId The emoji to update.
     * @param emoji The updated emoji.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The updated emoji.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateEmoji(emojiId: String, emoji: PatchEmoji, reason: String? = null): Emoji {
        return PATCH("/guilds/$guildId/emojis", "/$emojiId", omitNulls = true) {
            auditLogReason(reason)
            setBody(emoji)
        }.body()
    }

    /**
     * Delete an emoji.
     *
     * @param emojiId The emoji to delete.
     * @param reason The 1-512 character audit log reason.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun deleteEmoji(emojiId: String, reason: String? = null) {
        DELETE("/guilds/$guildId/emojis", "/$emojiId") {
            auditLogReason(reason)
        }.body<Unit>()
    }

    /**
     * Get this guild.
     *
     * @return This guild.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getGuild(withCounts: Boolean = false): Guild {
        return GET("/guilds/$guildId", "?with_counts=$withCounts").body()
    }

    /**
     * Get this guild preview.
     *
     * @return This guild preview.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getPreview(): GuildPreview {
        return GET("/guilds/$guildId/preview").body()
    }


    /**
     * Update this guild.
     *
     * @param guild The updates to the guild.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The updated guild.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateGuild(guild: PatchGuild, reason: String? = null): Guild {
        return PATCH("/guilds/$guildId", omitNulls = true) {
            auditLogReason(reason)
            setBody(guild)
        }.body()
    }

    /**
     * Delete this guild. Use with caution, cannot be undone.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    @Deprecated("Guild deletion by bot accounts has been removed by Discord.")
    public suspend fun deleteGuild(): Unit = DELETE("/guilds/$guildId").body()

    /**
     * Get this guild's channels.
     *
     * @return The guild's channels.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getChannels(): List<Channel> = GET("/guilds/$guildId/channels").body()

    /**
     * Create a channel.
     *
     * @param channel The channel to create.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The created channel.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun createChannel(channel: CreateChannel, reason: String? = null): Channel {
        return POST("/guilds/$guildId/channels", omitNulls = true) {
            auditLogReason(reason)
            setBody(channel)
        }.body()
    }

    /**
     * Modify the order of channels.
     *
     * @param positions List of channel position descriptors.
     * @param reason The 1-512 character audit log reason.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun modifyChannelPositions(positions: List<GuildPosition>, reason: String? = null) {
        PATCH("/guilds/$guildId/channels", omitNulls = true) {
            auditLogReason(reason)
            setBody(positions)
        }.body<Unit>()
    }

    /**
     * Get a member's computed guild permissions, combining their roles with `@everyone`.
     *
     * @param userId The ID of the member.
     *
     * @return [PermissionsResponse] containing the computed permissions bitfield.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getMemberPermissions(userId: String): PermissionsResponse {
        return GET("/guilds/$guildId/permissions/member", "/$userId").body()
    }

    /**
     * Get a member of this guild.
     *
     * @param userId The id of the member.
     *
     * @return The guild member.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getMember(userId: String): GuildMember {
        return GET("/guilds/$guildId/members", "/$userId").body()
    }

    /**
     * Get the current member of this guild.
     *
     * @return The guild member for the current user.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getCurrentMember(): GuildMember {
        return GET("/guilds/$guildId/members/@me").body()
    }

    /**
     * Search members in this guild whose username or nickname starts with the provided string.
     *
     * @param query Query string to match usernames or nicknames against.
     * @param limit Max number of guild members to return (1-1000).
     *
     * @return List of matching guild members.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun searchMembers(query: String, limit: Int = 1): List<GuildMember> {
        return GET("/guilds/$guildId/members/search", "?query=${query.encodeURLParameter()}&limit=$limit").body()
    }

    /**
     * Get a list of guild members.
     *
     * @param limit Max number of guild members to return.
     * @param afterMember Member id to start querying after.
     *
     * @return List of guild members.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getMembers(limit: Int = 1, afterMember: String = "0"): List<GuildMember> {
        return GET("/guilds/$guildId/members", "?limit=$limit&after=$afterMember").body()
    }

    /**
     * Add a member to this guild.
     *
     * Requires an OAuth access token.
     *
     * @param userId The user to add.
     * @param addGuildMember Options around adding the user.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun addMember(userId: String, addGuildMember: AddGuildMember): GuildMember? {
        val response = PUT("/guilds/$guildId/members", "/$userId", omitNulls = true) { setBody(addGuildMember) }
        return if (response.status == HttpStatusCode.NoContent) null else response.body()
    }

    /**
     * Update a guild member.
     *
     * @param userId The user to update.
     * @param guildMember The updates to the user.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The updated [GuildMember].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateMember(userId: String, guildMember: PatchGuildMember, reason: String? = null): GuildMember {
        return PATCH("/guilds/$guildId/members", "/$userId", omitNulls = true) {
            auditLogReason(reason)
            setBody(guildMember)
        }.body()
    }

    /**
     * Disconnects a guild member from the voice channel they are currently connected to.
     *
     * @param userId The user to disconnect.
     * @param reason The 1-512 character audit log reason.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun disconnectMemberVoiceChannel(userId: String, reason: String? = null) {
        PATCH("/guilds/$guildId/members", "/$userId") {
            auditLogReason(reason)
            setBody(PatchGuildMemberMoveVoiceChannel(null))
        }.body<Unit>()
    }

    /**
     * Change the current user's nickname (or guild banner/avatar/bio) in this guild.
     *
     * @param guildMember The member update.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The updated [GuildMember].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun changeMemberNickname(guildMember: PatchGuildMemberNickname, reason: String? = null): GuildMember {
        return PATCH("/guilds/$guildId/members/@me", omitNulls = true) {
            auditLogReason(reason)
            setBody(guildMember)
        }.body()
    }

    /**
     * Modify the current member in this guild (nickname, banner, avatar, bio).
     *
     * @param member The current member updates.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The updated [GuildMember].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun modifyCurrentMember(member: PatchCurrentMember, reason: String? = null): GuildMember =
        changeMemberNickname(member, reason)

    /**
     * Add a role to a user.
     *
     * @param userId The user to add the role to.
     * @param roleId The role to add.
     * @param reason The 1-512 character audit log reason.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun addMemberRole(userId: String, roleId: String, reason: String? = null) {
        PUT("/guilds/$guildId/members", "/$userId/roles/$roleId") {
            auditLogReason(reason)
        }.body<Unit>()
    }

    /**
     * Remove a role from a user.
     *
     * @param userId The user to remove the role from.
     * @param roleId The role to remove.
     * @param reason The 1-512 character audit log reason.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun removeMemberRole(userId: String, roleId: String, reason: String? = null) {
        DELETE("/guilds/$guildId/members", "/$userId/roles/$roleId") {
            auditLogReason(reason)
        }.body<Unit>()
    }

    /**
     * Kick a user from the server.
     *
     * @param userId The user to kick.
     * @param reason The 1-512 character audit log reason.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun removeMember(userId: String, reason: String? = null) {
        DELETE("/guilds/$guildId/members", "/$userId") {
            auditLogReason(reason)
        }.body<Unit>()
    }

    /**
     * Get user bans.
     *
     * @param limit Number of users to return (up to maximum 1000).
     * @param before Consider only users before given user ID.
     * @param after Consider only users after given user ID.
     *
     * @return The list of bans.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getBans(limit: Int? = null, before: String? = null, after: String? = null): List<Ban> {
        val params = mutableListOf<String>()
        if (limit != null) params += "limit=$limit"
        if (before != null) params += "before=$before"
        if (after != null) params += "after=$after"
        val query = if (params.isNotEmpty()) "?" + params.joinToString("&") else ""
        return GET("/guilds/$guildId/bans", query).body()
    }

    /**
     * Get a user's ban.
     *
     * @return The ban for a specific user.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getBan(userId: String): Ban = GET("/guilds/$guildId/bans", "/$userId").body()

    /**
     * Ban a user.
     *
     * @param userId The user to ban.
     * @param deleteMessageSeconds How many seconds worth of messages to delete (0 to 604800).
     * @param reason Why the user is being banned.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun createBan(userId: String, deleteMessageSeconds: Int = 0, reason: String? = null) {
        createBan(userId, CreateGuildBan(deleteMessageSeconds), reason)
    }

    /**
     * Ban a user.
     *
     * @param userId The user to ban.
     * @param createGuildBan The guild ban parameters.
     * @param reason Why the user is being banned.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun createBan(userId: String, createGuildBan: CreateGuildBan, reason: String? = null) {
        PUT("/guilds/$guildId/bans", "/$userId") {
            auditLogReason(reason)
            setBody(createGuildBan)
        }.body<Unit>()
    }

    /**
     * Ban multiple users in a guild.
     *
     * @param userIds List of user IDs to ban (up to 200).
     * @param deleteMessageSeconds How many seconds of messages to delete (0 to 604800).
     * @param reason The 1-512 character audit log reason.
     *
     * @return The [BulkBanResponse] with succeeded and failed user IDs.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun bulkBan(
        userIds: List<String>,
        deleteMessageSeconds: Int = 0,
        reason: String? = null
    ): BulkBanResponse {
        return POST("/guilds/$guildId/bulk-ban") {
            auditLogReason(reason)
            setBody(BulkBan(userIds, deleteMessageSeconds))
        }.body()
    }

    /**
     * Unban a user.
     *
     * @param userId The user to unban.
     * @param reason The 1-512 character audit log reason.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun removeBan(userId: String, reason: String? = null) {
        DELETE("/guilds/$guildId/bans", "/$userId") {
            auditLogReason(reason)
        }.body<Unit>()
    }

    /**
     * Get all roles for this guild.
     *
     * @return The list of all roles.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getRoles(): List<Role> = GET("/guilds/$guildId/roles").body()

    /**
     * Create a role.
     *
     * @param guildRole The role to create.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The created role.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun createRole(guildRole: CreateGuildRole, reason: String? = null): Role {
        return POST("/guilds/$guildId/roles", omitNulls = true) {
            auditLogReason(reason)
            setBody(guildRole)
        }.body()
    }

    /**
     * Change role ordering.
     *
     * @param positions List of role position descriptors.
     * @param reason The 1-512 character audit log reason.
     *
     * @return List of all of the guild's [Role]s.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun modifyRolePositions(positions: List<GuildPosition>, reason: String? = null): List<Role> {
        return PATCH("/guilds/$guildId/roles", omitNulls = true) {
            auditLogReason(reason)
            setBody(positions)
        }.body()
    }

    /**
     * Update a role.
     *
     * @param roleId The role to update.
     * @param role The role updates.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The updated role.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateRole(roleId: String, role: PatchRole, reason: String? = null): Role {
        return PATCH("/guilds/$guildId/roles", "/$roleId", omitNulls = true) {
            auditLogReason(reason)
            setBody(role)
        }.body()
    }

    /**
     * Delete a role.
     *
     * @param roleId The role to delete.
     * @param reason The 1-512 character audit log reason.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun deleteRole(roleId: String, reason: String? = null) {
        DELETE("/guilds/$guildId/roles", "/$roleId") {
            auditLogReason(reason)
        }.body<Unit>()
    }

    /**
     * Get a specific guild role.
     *
     * @param roleId The ID of the role.
     * @return The [Role].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getRole(roleId: String): Role = GET("/guilds/$guildId/roles", "/$roleId").body()

    /**
     * Get the combined guild permissions of the specified role and `@everyone`.
     *
     * @param roleId The ID of the role.
     *
     * @return [PermissionsResponse] containing the computed permissions bitfield.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getRolePermissions(roleId: String): PermissionsResponse {
        return GET("/guilds/$guildId/permissions/role", "/$roleId").body()
    }

    /**
     * Get a map of role IDs to the number of members with the role.
     *
     * Does not include the @everyone role.
     *
     * @return Map of role IDs to member counts.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getRoleMemberCounts(): Map<String, Int> = GET("/guilds/$guildId/roles/member-counts").body()

    /**
     * Get the member prune potential.
     *
     * @param days How many days of pruning to check (1-30).
     * @param includeRoles The roles to also prune.
     *
     * @return The potential results.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getPrunePotential(days: Int = 7, includeRoles: List<String>? = null): Pruned {
        val params = mutableListOf<String>()
        params += "days=$days"
        if (includeRoles != null) {
            params += "include_roles=${includeRoles.joinToString(",")}"
        }
        return GET("/guilds/$guildId/prune", "?${params.joinToString("&")}").body()
    }

    /**
     * Prune members from this guild.
     *
     * @param days How many days to prune (1-30).
     * @param computePruneCount Whether the prune count should be returned. Discouraged for large guilds.
     * @param includeRoles The roles to also prune.
     * @param reason The audit log reason.
     *
     * @return The pruning results.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun prune(
        days: Int = 7,
        computePruneCount: Boolean = true,
        includeRoles: List<String>? = null,
        reason: String? = null
    ): Pruned {
        return POST("/guilds/$guildId/prune", omitNulls = true) {
            auditLogReason(reason)
            setBody(GuildPruneRequest(days, computePruneCount, includeRoles))
        }.body()
    }

    /**
     * Prune members from this guild with a custom request.
     *
     * @param request The prune request.
     * @param reason The audit log reason.
     *
     * @return The pruning results.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun prune(request: GuildPruneRequest, reason: String? = null): Pruned {
        return POST("/guilds/$guildId/prune", omitNulls = true) {
            auditLogReason(reason)
            setBody(request)
        }.body()
    }

    /**
     * Prune members without returning count.
     *
     * @param days How many days to prune.
     * @param includeRoles The roles to also prune.
     * @param reason The audit log reason.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun pruneWithResult(days: Int = 7, includeRoles: List<String>? = null, reason: String? = null) {
        prune(days, computePruneCount = false, includeRoles = includeRoles, reason = reason)
    }

    /**
     * Get the guild's voice regions.
     *
     * @return The voice regions.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getVoiceRegions(): List<VoiceRegion> = GET("/guilds/$guildId/regions").body()

    /**
     * Get the guild invites.
     *
     * @return All guild invites.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getInvites(): List<Invite> = GET("/guilds/$guildId/invites").body()

    /**
     * Get the list of integrations for the guild.
     *
     * @return The list fo guild integrations.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getIntegrations(): List<GuildIntegration> {
        return GET("/guilds/$guildId/integrations").body()
    }

    /**
     * Create a guild integration.
     *
     * @param guildIntegration The guild integration to create.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    @Deprecated("Removed from Discord API v10.")
    public suspend fun createIntegration(guildIntegration: CreateGuildIntegration) {
        POST("/guilds/$guildId/integrations") { setBody(guildIntegration) }.body<Unit>()
    }

    /**
     * Update a guild integration.
     *
     * @param guildIntegrationId The integration to update.
     * @param guildIntegration The guild integration update.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    @Deprecated("Removed from Discord API v10.")
    public suspend fun updateIntegration(guildIntegrationId: String, guildIntegration: PatchGuildIntegration) {
        PATCH("/guilds/$guildId/integrations", "/$guildIntegrationId") { setBody(guildIntegration) }.body<Unit>()
    }

    /**
     * Delete a guild integration.
     *
     * @param guildIntegrationId The integration to delete.
     * @param reason The 1-512 character audit log reason.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun deleteIntegration(guildIntegrationId: String, reason: String? = null) {
        DELETE("/guilds/$guildId/integrations", "/$guildIntegrationId") {
            auditLogReason(reason)
        }.body<Unit>()
    }

    /**
     * Sync an integration.
     *
     * @param guildIntegrationId The integration to sync.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    @Deprecated("Removed from Discord API v10.")
    public suspend fun syncIntegration(guildIntegrationId: String) {
        POST("/guilds/$guildId/integrations", "/$guildIntegrationId/sync").body<Unit>()
    }

    /**
     * Get the guild widget settings.
     *
     * @return The guild widget settings.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getWidget(): GuildWidget = GET("/guilds/$guildId/widget").body()

    /**
     * Update the guild widget settings.
     *
     * @param guildWidget The updates to make.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The updated guild widget settings.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateWidget(guildWidget: GuildWidget, reason: String? = null): GuildWidget {
        return PATCH("/guilds/$guildId/widget") {
            auditLogReason(reason)
            setBody(guildWidget)
        }.body()
    }

    /**
     * Get the guild widget JSON object (`GET /guilds/{guild.id}/widget.json`).
     *
     * @return The [GuildWidgetData].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getWidgetData(): GuildWidgetData = GET("/guilds/$guildId/widget.json").body()

    /**
     * Get the guild widget PNG image bytes (`GET /guilds/{guild.id}/widget.png`).
     *
     * @param style Style of the widget image returned. Defaults to [GuildWidgetStyle.SHIELD].
     *
     * @return Raw PNG image bytes.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getWidgetImage(style: GuildWidgetStyle = GuildWidgetStyle.SHIELD): ByteArray =
        GET("/guilds/$guildId/widget.png", "?style=${style.queryValue}").body()

    /**
     * Get the guild's vanity url.
     *
     * @return The [VanityUrl] (`code` is null if no vanity url is set).
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getVanityUrl(): VanityUrl = GET("/guilds/$guildId/vanity-url").body()

    /**
     * Get the guild's welcome screen.
     *
     * @return The [WelcomeScreen].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getWelcomeScreen(): WelcomeScreen = GET("/guilds/$guildId/welcome-screen").body()

    /**
     * Modify the guild's welcome screen.
     *
     * @param welcomeScreen The welcome screen updates.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The updated [WelcomeScreen].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun modifyWelcomeScreen(
        welcomeScreen: PatchWelcomeScreen,
        reason: String? = null
    ): WelcomeScreen =
        PATCH("/guilds/$guildId/welcome-screen", omitNulls = true) {
            auditLogReason(reason)
            setBody(welcomeScreen)
        }.body()

    /**
     * Get the guild's webhooks.
     *
     * @return All the guild's webhooks.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getWebhooks(): List<Webhook> = GET("/guilds/$guildId/webhooks").body()

    /**
     * Leave the server.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun leave() {
        DELETE("/users/@me/guilds", "/$guildId").body<Unit>()
    }

    /**
     * Get the audit log.
     *
     * @return The audit log.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getAuditLog(
        userId: String? = null,
        actionType: AuditLogActionType? = null,
        before: String? = null,
        after: String? = null,
        limit: Int = 50
    ): AuditLog {
        var query = "?limit=$limit"
        if (userId != null) {
            query += "&user_id=$userId"
        }
        if (actionType != null) {
            query += "&action_type=${actionType.code}"
        }
        if (before != null) {
            query += "&before=$before"
        }
        if (after != null) {
            query += "&after=$after"
        }

        return GET("/guilds/$guildId/audit-logs", query).body()
    }

    /**
     * Get the templates for this guild
     *
     * @return The list of guild templates
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getTemplates(): List<Template> {
        return GET("/guilds/$guildId/templates").body()
    }

    /**
     * Create a template based on the current state of the guild
     *
     * @param createTemplate The parameters to create the template with
     *
     * @return The created template
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun createTemplate(createTemplate: CreateTemplate): Template {
        return POST("/guilds/$guildId/templates") { setBody(createTemplate) }.body()
    }

    /**
     * Synchronize a template with the current state of the guild
     *
     * @param templateCode The code for the template to synchronize
     *
     * @return The updated template
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun syncTemplate(templateCode: String): Template {
        return PUT("/guilds/$guildId/templates", "/$templateCode").body()
    }

    /**
     * Updates a template
     *
     * @param templateCode The code for the template to synchronize
     * @param updateTemplate The updated info for the template
     *
     * @return The updated template
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateTemplate(templateCode: String, updateTemplate: UpdateTemplate): Template {
        return PATCH("/guilds/$guildId/templates", "/$templateCode", omitNulls = true) { setBody(updateTemplate) }.body()
    }

    /**
     * Deletes a template
     *
     * @param templateCode The code for the template to delete
     *
     * @return The deleted [Template]
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun deleteTemplate(templateCode: String): Template {
        return DELETE("/guilds/$guildId/templates", "/$templateCode").body()
    }

    /**
     * Get a list of all stickers for this guild.
     *
     * @return The list of stickers.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getStickers(): List<Sticker> = GET("/guilds/$guildId/stickers").body()

    /**
     * Get a specific sticker from this guild by sticker ID.
     *
     * @param stickerId the sticker ID
     * @return The sticker.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getSticker(stickerId: String): Sticker = GET("/guilds/$guildId/stickers", "/$stickerId").body()

    /**
     * Create a new sticker.
     *
     * Note: [CreateSticker.file] must have a `contentType` specified. Recommended values:
     * - PNG -> `image/png`
     * - Animated PNG -> `image/apng`
     * - GIF -> `image/gif`
     * - Lottie -> `application/json`
     *
     * @param sticker the sticker to create
     * @param reason The 1-512 character audit log reason.
     * @return the created sticker
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun createSticker(sticker: CreateSticker, reason: String? = null): Sticker {
        requireNotNull(sticker.file.contentType) { "sticker.file.contentType must not be null" }

        return POST("/guilds/$guildId/stickers") {
            auditLogReason(reason)
            setBody(MultiPartFormDataContent(formData {
                append("name", sticker.name)
                append("description", sticker.description)
                append("tags", sticker.tags)
                append("file", sticker.file.packet, Headers.build {
                    val contentType = sticker.file.contentType
                    if (contentType != null) {
                        append(HttpHeaders.ContentType, contentType)
                    }
                    append(
                        HttpHeaders.ContentDisposition,
                        """form-data; name="file"; filename="${sticker.file.filename}""""
                    )
                })
            }))
        }.body()
    }

    /**
     * Update an existing sticker.
     *
     * @param stickerId the sticker to update
     * @param sticker the updates to make
     * @param reason The 1-512 character audit log reason.
     * @return the updated sticker
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateSticker(stickerId: String, sticker: PatchSticker, reason: String? = null): Sticker =
        PATCH("/guilds/$guildId/stickers", "/$stickerId", omitNulls = true) {
            auditLogReason(reason)
            setBody(sticker)
        }.body()

    /**
     * Delete a sticker
     *
     * @param stickerId the sticker to delete
     * @param reason The 1-512 character audit log reason.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun deleteSticker(stickerId: String, reason: String? = null): Unit =
        DELETE("/guilds/$guildId/stickers", "/$stickerId") {
            auditLogReason(reason)
        }.body<Unit>()

    /**
     * An [AutoModerationClient] instance for managing auto moderation rules in this guild.
     */
    public val autoModeration: AutoModerationClient get() = AutoModerationClient(guildId, this)

    /**
     * A [GuildScheduledEventClient] instance for managing scheduled events in this guild.
     */
    public val scheduledEvents: GuildScheduledEventClient get() = GuildScheduledEventClient(guildId, this)

    /**
     * Get the onboarding configuration for this guild.
     *
     * @return The [GuildOnboarding] configuration.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getOnboarding(): GuildOnboarding = GET("/guilds/$guildId/onboarding").body()

    /**
     * Modify the onboarding configuration for this guild.
     *
     * @param onboarding The onboarding configuration to update.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The updated [GuildOnboarding] configuration.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateOnboarding(
        onboarding: PatchGuildOnboarding,
        reason: String? = null
    ): GuildOnboarding =
        PUT("/guilds/$guildId/onboarding", omitNulls = true) {
            auditLogReason(reason)
            setBody(onboarding)
        }.body()

    /**
     * Alias for [updateOnboarding] matching Discord API terminology.
     */
    public suspend fun modifyOnboarding(
        onboarding: ModifyGuildOnboarding,
        reason: String? = null
    ): GuildOnboarding = updateOnboarding(onboarding, reason)

    /**
     * Get all active threads in the guild, including public and private threads.
     *
     * @return [ActiveThreads] object containing active threads and their member objects.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getActiveThreads(): ActiveThreads = GET("/guilds/$guildId/threads/active").body()

    /**
     * Search messages in this guild.
     *
     * @param content Filter messages by content (max 1024 characters).
     * @param channelIds Filter messages by these channels (max 500).
     * @param authorIds Filter messages by these authors (max 100).
     * @param limit Max number of messages to return (1-25).
     * @param offset Number to offset returned messages by (max 9975).
     * @param maxId Get messages before this message ID.
     * @param minId Get messages after this message ID.
     * @param slop Max number of words to skip between matching tokens (max 100, default 2).
     * @param authorTypes Filter by author types (`user`, `bot`, `webhook`, optionally negated with `-`).
     * @param mentions Filter messages that mention these users (max 100).
     * @param mentionsRoleIds Filter messages that mention these roles (max 100).
     * @param mentionEveryone Filter messages that do or do not mention `@everyone`.
     * @param repliedToUserIds Filter messages that reply to these users (max 100).
     * @param repliedToMessageIds Filter messages that reply to these messages (max 100).
     * @param pinned Filter messages by whether they are pinned.
     * @param has Filter messages by content type (`image`, `sound`, `video`, `file`, `sticker`, `embed`, `link`, `poll`, `snapshot`, optionally negated with `-`).
     * @param embedTypes Filter by embed types (`image`, `video`, `gif`, `sound`, `article`).
     * @param embedProviders Filter by embed provider (case-sensitive, max 100).
     * @param linkHostnames Filter by link hostname (max 100).
     * @param attachmentFilenames Filter by attachment filename (max 100).
     * @param attachmentExtensions Filter by attachment extension (max 100).
     * @param sortBy Sorting algorithm (`timestamp` or `relevance`).
     * @param sortOrder Sort direction (`asc` or `desc`).
     * @param includeNsfw Whether to include results from age-restricted channels.
     *
     * @return [GuildMessagesSearchResponse]
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun searchMessages(
        content: String? = null,
        channelIds: List<String>? = null,
        authorIds: List<String>? = null,
        limit: Int? = null,
        offset: Int? = null,
        maxId: String? = null,
        minId: String? = null,
        slop: Int? = null,
        authorTypes: List<String>? = null,
        mentions: List<String>? = null,
        mentionsRoleIds: List<String>? = null,
        mentionEveryone: Boolean? = null,
        repliedToUserIds: List<String>? = null,
        repliedToMessageIds: List<String>? = null,
        pinned: Boolean? = null,
        has: List<String>? = null,
        embedTypes: List<String>? = null,
        embedProviders: List<String>? = null,
        linkHostnames: List<String>? = null,
        attachmentFilenames: List<String>? = null,
        attachmentExtensions: List<String>? = null,
        sortBy: String? = null,
        sortOrder: String? = null,
        includeNsfw: Boolean? = null
    ): GuildMessagesSearchResponse {
        val params = mutableListOf<String>()
        if (content != null) params += "content=${content.encodeURLQueryComponent()}"
        channelIds?.forEach { params += "channel_id=$it" }
        authorIds?.forEach { params += "author_id=$it" }
        if (limit != null) params += "limit=$limit"
        if (offset != null) params += "offset=$offset"
        if (maxId != null) params += "max_id=$maxId"
        if (minId != null) params += "min_id=$minId"
        if (slop != null) params += "slop=$slop"
        authorTypes?.forEach { params += "author_type=${it.encodeURLQueryComponent()}" }
        mentions?.forEach { params += "mentions=$it" }
        mentionsRoleIds?.forEach { params += "mentions_role_id=$it" }
        if (mentionEveryone != null) params += "mention_everyone=$mentionEveryone"
        repliedToUserIds?.forEach { params += "replied_to_user_id=$it" }
        repliedToMessageIds?.forEach { params += "replied_to_message_id=$it" }
        if (pinned != null) params += "pinned=$pinned"
        has?.forEach { params += "has=${it.encodeURLQueryComponent()}" }
        embedTypes?.forEach { params += "embed_type=${it.encodeURLQueryComponent()}" }
        embedProviders?.forEach { params += "embed_provider=${it.encodeURLQueryComponent()}" }
        linkHostnames?.forEach { params += "link_hostname=${it.encodeURLQueryComponent()}" }
        attachmentFilenames?.forEach { params += "attachment_filename=${it.encodeURLQueryComponent()}" }
        attachmentExtensions?.forEach { params += "attachment_extension=${it.encodeURLQueryComponent()}" }
        if (sortBy != null) params += "sort_by=${sortBy.encodeURLQueryComponent()}"
        if (sortOrder != null) params += "sort_order=${sortOrder.encodeURLQueryComponent()}"
        if (includeNsfw != null) params += "include_nsfw=$includeNsfw"
        val query = if (params.isNotEmpty()) "?" + params.joinToString("&") else ""
        return GET("/guilds/$guildId/messages/search", query).body()
    }

    /**
     * Modifies the incident actions of the guild.
     *
     * @param incidents The incident actions to apply.
     * @return The updated [IncidentsData] object for the guild.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun modifyIncidents(incidents: ModifyGuildIncidents): IncidentsData =
        PUT("/guilds/$guildId/incident-actions") { setBody(incidents) }.body()

    /**
     * Returns the current user's voice state in the guild.
     *
     * @return The current user's [VoiceState].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getCurrentUserVoiceState(): VoiceState =
        GET("/guilds/$guildId/voice-states/@me").body()

    /**
     * Returns the specified user's voice state in the guild.
     *
     * @param userId The user ID.
     * @return The user's [VoiceState].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getUserVoiceState(userId: String): VoiceState =
        GET("/guilds/$guildId/voice-states", "/$userId").body()

    /**
     * Updates the current user's voice state.
     *
     * @param request Voice state modification parameters.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun modifyCurrentUserVoiceState(request: ModifyCurrentUserVoiceState) {
        PATCH("/guilds/$guildId/voice-states/@me", omitNulls = true) { setBody(request) }.body<Unit>()
    }

    /**
     * Updates another user's voice state.
     *
     * @param userId The user ID.
     * @param request Voice state modification parameters.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun modifyUserVoiceState(userId: String, request: ModifyUserVoiceState) {
        PATCH("/guilds/$guildId/voice-states", "/$userId", omitNulls = true) { setBody(request) }.body<Unit>()
    }
}
