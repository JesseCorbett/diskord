package com.jessecorbett.diskord.api.lobby

import com.jessecorbett.diskord.internal.client.RestClient
import com.jessecorbett.diskord.util.DiskordInternals
import io.ktor.client.call.body
import io.ktor.client.request.setBody

/**
 * A REST client for managing Discord matchmaking lobbies.
 *
 * @param client The REST client implementation.
 */
@OptIn(DiskordInternals::class)
public class LobbyClient(client: RestClient) : RestClient by client {

    /**
     * Creates a new lobby.
     *
     * @param request The lobby creation parameters.
     * @return The created [Lobby].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun createLobby(request: CreateLobby): Lobby =
        POST("/lobbies", omitNulls = true) { setBody(request) }.body()

    /**
     * Creates a new lobby or joins the calling user to an existing one by secret.
     *
     * @param request The create-or-join parameters.
     * @return The [Lobby].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun createOrJoinLobby(request: CreateOrJoinLobby): Lobby =
        PUT("/lobbies", omitNulls = true) { setBody(request) }.body()

    /**
     * Returns a lobby by its ID.
     *
     * @param lobbyId The lobby ID.
     * @return The [Lobby].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getLobby(lobbyId: String): Lobby =
        GET("/lobbies/$lobbyId").body()

    /**
     * Modifies the specified lobby.
     *
     * @param lobbyId The lobby ID.
     * @param request The modify parameters.
     * @return The updated [Lobby].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun modifyLobby(lobbyId: String, request: ModifyLobby): Lobby =
        PATCH("/lobbies/$lobbyId", omitNulls = true) { setBody(request) }.body()

    /**
     * Deletes the specified lobby.
     *
     * @param lobbyId The lobby ID.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun deleteLobby(lobbyId: String) {
        DELETE("/lobbies/$lobbyId").body<Unit>()
    }

    /**
     * Adds a user to a lobby, or updates metadata if already a member.
     *
     * @param lobbyId The lobby ID.
     * @param userId The user ID to add or update.
     * @param request The member update parameters.
     * @return The [LobbyMember].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun addMember(lobbyId: String, userId: String, request: LobbyMemberUpdate): LobbyMember =
        PUT("/lobbies/$lobbyId/members/$userId", omitNulls = true) { setBody(request) }.body()

    /**
     * Bulk updates, adds, or removes up to 25 members in a lobby.
     *
     * @param lobbyId The lobby ID.
     * @param members The list of member updates.
     * @return The upserted [LobbyMember] objects.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun bulkUpdateMembers(lobbyId: String, members: List<BulkUpdateLobbyMember>): List<LobbyMember> =
        POST("/lobbies/$lobbyId/members/bulk", omitNulls = true) { setBody(members) }.body()

    /**
     * Removes a user from a lobby.
     *
     * @param lobbyId The lobby ID.
     * @param userId The user ID to remove.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun removeMember(lobbyId: String, userId: String) {
        DELETE("/lobbies/$lobbyId/members/$userId").body<Unit>()
    }

    /**
     * Removes the current user from a lobby.
     *
     * @param lobbyId The lobby ID.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun leaveLobby(lobbyId: String) {
        DELETE("/lobbies/$lobbyId/members/@me").body<Unit>()
    }

    /**
     * Links a channel to a lobby, or unlinks if [channelId] is null.
     *
     * @param lobbyId The lobby ID.
     * @param channelId The channel ID to link, or null to unlink.
     * @return The updated [Lobby].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun linkChannel(lobbyId: String, channelId: String? = null): Lobby =
        PATCH("/lobbies/$lobbyId/channel-linking", omitNulls = true) { setBody(LinkChannelToLobby(channelId)) }.body()

    /**
     * Unlinks any currently linked channel from a lobby.
     *
     * @param lobbyId The lobby ID.
     * @return The updated [Lobby].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun unlinkChannel(lobbyId: String): Lobby = linkChannel(lobbyId, null)

    /**
     * Sends a message to a lobby.
     *
     * @param lobbyId The lobby ID.
     * @param message The message parameters.
     * @return The created [LobbyMessage].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun sendMessage(lobbyId: String, message: SendLobbyMessage): LobbyMessage =
        POST("/lobbies/$lobbyId/messages", omitNulls = true) { setBody(message) }.body()

    /**
     * Returns the most recent messages in a lobby.
     *
     * @param lobbyId The lobby ID.
     * @param limit Max number of messages to return (1-200). Defaults to 50.
     * @return List of [LobbyMessage] objects.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getMessages(lobbyId: String, limit: Int? = null): List<LobbyMessage> {
        val query = if (limit != null) "?limit=$limit" else ""
        return GET("/lobbies/$lobbyId/messages", query).body()
    }

    /**
     * Sets the moderation metadata for a lobby message.
     *
     * @param lobbyId The lobby ID.
     * @param messageId The message ID.
     * @param metadata Free-form key-value pairs describing the moderation decision.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateMessageModerationMetadata(
        lobbyId: String,
        messageId: String,
        metadata: Map<String, String>
    ) {
        PUT("/lobbies/$lobbyId/messages/$messageId/moderation-metadata") { setBody(metadata) }.body<Unit>()
    }

    /**
     * Creates a single-use guild invite to the lobby's linked channel for the current user.
     *
     * @param lobbyId The lobby ID.
     * @return The [LobbyInvite].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun createInviteForSelf(lobbyId: String): LobbyInvite =
        POST("/lobbies/$lobbyId/members/@me/invites").body()

    /**
     * Creates a single-use guild invite to the lobby's linked channel for a specific user.
     *
     * @param lobbyId The lobby ID.
     * @param userId The user ID.
     * @return The [LobbyInvite].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun createInviteForUser(lobbyId: String, userId: String): LobbyInvite =
        POST("/lobbies/$lobbyId/members/$userId/invites").body()
}
