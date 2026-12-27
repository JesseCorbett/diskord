package com.jessecorbett.diskord.api.user

import com.jessecorbett.diskord.api.common.ApplicationRoleConnection
import com.jessecorbett.diskord.api.common.Channel
import com.jessecorbett.diskord.api.common.GuildMember
import com.jessecorbett.diskord.api.common.User
import com.jessecorbett.diskord.api.common.UserConnection
import com.jessecorbett.diskord.api.global.CreateDM
import com.jessecorbett.diskord.api.global.CreateGroupDM
import com.jessecorbett.diskord.api.global.ModifyUser
import com.jessecorbett.diskord.api.global.PartialGuild
import com.jessecorbett.diskord.internal.client.RestClient
import com.jessecorbett.diskord.util.DiskordInternals
import io.ktor.client.call.*
import io.ktor.client.request.*

/**
 * A REST client for user endpoints.
 *
 * @param userId The ID of the user (defaults to "@me").
 * @param client The underlying REST client implementation.
 */
@OptIn(DiskordInternals::class)
public class UserClient(public val userId: String = "@me", client: RestClient) : RestClient by client {

    /**
     * Get the user for this client context.
     *
     * @return The [User].
     */
    public suspend fun getUser(): User = GET("/users/$userId").body()

    /**
     * Get the current user.
     *
     * @return The [User].
     */
    public suspend fun getCurrentUser(): User = GET("/users/@me").body()

    /**
     * Get a specific user by ID.
     *
     * @param targetUserId The target user ID.
     * @return The [User].
     */
    public suspend fun getUser(targetUserId: String): User = GET("/users/$targetUserId").body()

    /**
     * Modify the current user's profile.
     *
     * @param user The profile update.
     * @return The updated [User].
     */
    public suspend fun modifyCurrentUser(user: ModifyUser): User =
        PATCH("/users/@me", omitNulls = true) { setBody(user) }.body()

    /**
     * Get the current user's guilds.
     *
     * @param before Get guilds before this guild ID.
     * @param after Get guilds after this guild ID.
     * @param limit Max number of guilds to return (1-200).
     * @param withCounts Whether to include approximate member counts.
     * @param shard Only return guilds in this shard (0 to max_concurrency - 1; required for large bot sharding).
     * @return List of [PartialGuild] objects.
     */
    public suspend fun getCurrentUserGuilds(
        before: String? = null,
        after: String? = null,
        limit: Int? = null,
        withCounts: Boolean = false,
        shard: Int? = null
    ): List<PartialGuild> {
        val params = mutableListOf<String>()
        if (before != null) params += "before=$before"
        if (after != null) params += "after=$after"
        if (limit != null) params += "limit=$limit"
        if (shard != null) params += "shard=$shard"
        if (withCounts) params += "with_counts=true"
        val query = if (params.isNotEmpty()) "?" + params.joinToString("&") else ""
        return GET("/users/@me/guilds", query).body()
    }

    /**
     * Get the current user's member object for a guild.
     *
     * @param guildId The ID of the guild.
     * @return The [GuildMember].
     */
    public suspend fun getCurrentUserGuildMember(guildId: String): GuildMember =
        GET("/users/@me/guilds/$guildId/member").body()

    /**
     * Leave a guild.
     *
     * @param guildId The ID of the guild to leave.
     */
    public suspend fun leaveGuild(guildId: String) {
        DELETE("/users/@me/guilds/$guildId").body<Unit>()
    }

    /**
     * Create a DM channel with a user.
     *
     * @param recipientId The user ID to create the DM with.
     * @return The created [Channel].
     */
    public suspend fun createDM(recipientId: String): Channel =
        POST("/users/@me/channels") { setBody(CreateDM(recipientId)) }.body()

    /**
     * Create a group DM channel with multiple users.
     *
     * @param request The group DM creation parameters.
     * @return The created [Channel].
     */
    @Deprecated("Intended for the deprecated GameBridge SDK.")
    public suspend fun createGroupDM(request: CreateGroupDM): Channel =
        POST("/users/@me/channels") { setBody(request) }.body()

    /**
     * Get the current user's connections.
     *
     * @return List of [UserConnection] objects.
     */
    public suspend fun getUserConnections(): List<UserConnection> = GET("/users/@me/connections").body()

    /**
     * Get the current user's application role connection for an application.
     *
     * @param applicationId The application ID.
     * @return The [ApplicationRoleConnection].
     */
    public suspend fun getApplicationRoleConnection(applicationId: String): ApplicationRoleConnection =
        GET("/users/@me/applications/$applicationId/role-connection").body()

    /**
     * Update the current user's application role connection for an application.
     *
     * @param applicationId The application ID.
     * @param roleConnection The updated role connection.
     * @return The updated [ApplicationRoleConnection].
     */
    public suspend fun updateApplicationRoleConnection(
        applicationId: String,
        roleConnection: ApplicationRoleConnection
    ): ApplicationRoleConnection =
        PUT("/users/@me/applications/$applicationId/role-connection", omitNulls = true) { setBody(roleConnection) }.body()

    /**
     * Delete the current user's application role connection for an application.
     *
     * @param applicationId The application ID.
     */
    public suspend fun deleteApplicationRoleConnection(applicationId: String) {
        DELETE("/users/@me/applications/$applicationId/role-connection").body<Unit>()
    }
}
