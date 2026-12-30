package com.jessecorbett.diskord.api.invite

import com.jessecorbett.diskord.api.common.FileData
import com.jessecorbett.diskord.api.common.Invite
import com.jessecorbett.diskord.internal.client.RestClient
import com.jessecorbett.diskord.util.DiskordInternals
import io.ktor.client.call.*
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.header
import io.ktor.client.request.setBody
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.encodeURLParameter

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
     * @param withExpiration Legacy parameter (no longer required by Discord API v10).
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
        return GET("/invites/$inviteCode", query).body()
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
            if (reason != null) header("X-Audit-Log-Reason", reason.encodeURLParameter(spaceToPlus = false))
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
     * Updates the users allowed to see and accept this invite by uploading a CSV file.
     *
     * @param targetUsersFile CSV file with a single column of user IDs.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateTargetUsers(targetUsersFile: FileData) {
        PUT("/invites/$inviteCode/target-users") {
            setBody(MultiPartFormDataContent(formData {
                append("target_users_file", targetUsersFile.readBytesReplayable(), Headers.build {
                    append(HttpHeaders.ContentType, targetUsersFile.contentType ?: "text/csv")
                    append(
                        HttpHeaders.ContentDisposition,
                        """form-data; name="target_users_file"; filename="${targetUsersFile.filename}""""
                    )
                })
            }))
        }.body<Unit>()
    }

    /**
     * Updates the users allowed to see and accept this invite from a CSV string.
     *
     * @param csvContent CSV text with a `user_id` column of user IDs.
     * @param filename Filename to send in the multipart form upload.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateTargetUsers(csvContent: String, filename: String = "target_users.csv") {
        PUT("/invites/$inviteCode/target-users") {
            setBody(MultiPartFormDataContent(formData {
                append("target_users_file", csvContent.encodeToByteArray(), Headers.build {
                    append(HttpHeaders.ContentType, "text/csv")
                    append(
                        HttpHeaders.ContentDisposition,
                        """form-data; name="target_users_file"; filename="$filename""""
                    )
                })
            }))
        }.body<Unit>()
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
