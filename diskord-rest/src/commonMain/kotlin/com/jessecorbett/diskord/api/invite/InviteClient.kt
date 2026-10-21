package com.jessecorbett.diskord.api.invite

import com.jessecorbett.diskord.api.common.Invite
import com.jessecorbett.diskord.internal.client.RestClient
import com.jessecorbett.diskord.util.DiskordInternals
import io.ktor.client.call.*
import io.ktor.client.request.header
import io.ktor.client.request.setBody

/**
 * A REST client for a specific invite
 *
 * @param inviteCode The code of the invite
 * @param client The REST client implementation
 */
@OptIn(DiskordInternals::class)
public class InviteClient(public val inviteCode: String, client: RestClient) : RestClient by client {

    /**
     * Get this invite.
     *
     * @param withCounts Whether to include approximate member counts.
     * @param withExpiration Whether to include expiration timestamp.
     * @param guildScheduledEventId The scheduled event to include with the invite.
     * @return This invite.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getInvite(
        withCounts: Boolean = false,
        withExpiration: Boolean = false,
        guildScheduledEventId: String? = null
    ): Invite {
        val params = mutableListOf<String>()
        if (withCounts) params += "with_counts=true"
        if (withExpiration) params += "with_expiration=true"
        if (guildScheduledEventId != null) params += "guild_scheduled_event_id=$guildScheduledEventId"
        val query = if (params.isNotEmpty()) "?" + params.joinToString("&") else ""
        return GET("/invites/$inviteCode$query").body()
    }

    /**
     * Delete this invite.
     *
     * @param reason The 1-512 character audit log reason.
     * @return The deleted [Invite].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun deleteInvite(reason: String? = null): Invite {
        return DELETE("/invites/$inviteCode") {
            if (reason != null) header("X-Audit-Log-Reason", reason)
        }.body()
    }

    /**
     * Gets the users allowed to see and accept this invite (returns CSV content).
     *
     * @return CSV string with user_id header.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getTargetUsers(): String {
        return GET("/invites/$inviteCode/target-users").body()
    }

    /**
     * Adds a target user to this invite.
     *
     * @param userId The ID of the user to add.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun addTargetUser(userId: String) {
        PUT("/invites/$inviteCode/target-users/$userId").body<Unit>()
    }

    /**
     * Removes a target user from this invite.
     *
     * @param userId The ID of the user to remove.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun removeTargetUser(userId: String) {
        DELETE("/invites/$inviteCode/target-users/$userId").body<Unit>()
    }

    /**
     * Adds multiple target users to an existing invite.
     *
     * @param userIds The IDs of users to add (max 1000).
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun bulkAddTargetUsers(userIds: List<String>) {
        POST("/invites/$inviteCode/target-users/bulk-add") {
            setBody(TargetUsersBulkRequest(userIds))
        }.body<Unit>()
    }

    /**
     * Removes multiple target users from an existing invite.
     *
     * @param userIds The IDs of users to remove (max 1000).
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun bulkDeleteTargetUsers(userIds: List<String>) {
        POST("/invites/$inviteCode/target-users/bulk-delete") {
            setBody(TargetUsersBulkRequest(userIds))
        }.body<Unit>()
    }

    /**
     * Get the status of an asynchronous target users CSV processing job.
     *
     * @return The [TargetUsersJobStatus].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getTargetUsersJobStatus(): TargetUsersJobStatus {
        return GET("/invites/$inviteCode/target-users/job-status").body()
    }
}
