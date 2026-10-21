package com.jessecorbett.diskord.api.lobby

import com.jessecorbett.diskord.api.common.Channel
import com.jessecorbett.diskord.api.common.User
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Represents a Discord matchmaking lobby.
 */
@Serializable
public data class Lobby(
    @SerialName("id") val id: String,
    @SerialName("application_id") val applicationId: String,
    @SerialName("metadata") val metadata: Map<String, String>? = null,
    @SerialName("members") val members: List<LobbyMember> = emptyList(),
    @SerialName("linked_channel") val linkedChannel: Channel? = null
)

/**
 * Represents a member within a Discord lobby.
 */
@Serializable
public data class LobbyMember(
    @SerialName("id") val id: String,
    @SerialName("metadata") val metadata: Map<String, String>? = null,
    @SerialName("flags") val flags: Int = 0,
    @SerialName("additional_name") val additionalName: String? = null
)

/**
 * Lobby member flags combined as a bitfield.
 */
public enum class LobbyMemberFlag(public val value: Int) {
    CAN_LINK_LOBBY(1 shl 0)
}

/**
 * Request body for creating a lobby.
 */
@Serializable
public data class CreateLobby(
    @SerialName("metadata") val metadata: Map<String, String>? = null,
    @SerialName("members") val members: List<LobbyMember>? = null,
    @SerialName("idle_timeout_seconds") val idleTimeoutSeconds: Int? = null
)

/**
 * Request body for creating or joining a lobby by secret.
 */
@Serializable
public data class CreateOrJoinLobby(
    @SerialName("secret") val secret: String,
    @SerialName("idle_timeout_seconds") val idleTimeoutSeconds: Int? = null,
    @SerialName("lobby_metadata") val lobbyMetadata: Map<String, String>? = null,
    @SerialName("member_metadata") val memberMetadata: Map<String, String>? = null
)

/**
 * Request body for modifying a lobby.
 */
@Serializable
public data class ModifyLobby(
    @SerialName("metadata") val metadata: Map<String, String>? = null,
    @SerialName("members") val members: List<LobbyMember>? = null,
    @SerialName("idle_timeout_seconds") val idleTimeoutSeconds: Int? = null
)

/**
 * Request body for updating a lobby member.
 */
@Serializable
public data class LobbyMemberUpdate(
    @SerialName("metadata") val metadata: Map<String, String>? = null,
    @SerialName("flags") val flags: Int? = null,
    @SerialName("additional_name") val additionalName: String? = null
)

/**
 * Request body item for bulk updating lobby members.
 */
@Serializable
public data class BulkUpdateLobbyMember(
    @SerialName("id") val id: String,
    @SerialName("metadata") val metadata: Map<String, String>? = null,
    @SerialName("flags") val flags: Int? = null,
    @SerialName("additional_name") val additionalName: String? = null,
    @SerialName("remove_member") val removeMember: Boolean = false
)

/**
 * Request body for linking or unlinking a channel to a lobby.
 */
@Serializable
public data class LinkChannelToLobby(
    @SerialName("channel_id") val channelId: String? = null
)

/**
 * Request body for sending a message in a lobby.
 */
@Serializable
public data class SendLobbyMessage(
    @SerialName("content") val content: String,
    @SerialName("metadata") val metadata: Map<String, String>? = null,
    @SerialName("flags") val flags: Int? = null
)

/**
 * Member details in a lobby message.
 */
@Serializable
public data class LobbyMessageMember(
    @SerialName("additional_name") val additionalName: String? = null
)

/**
 * Represents a message sent to a lobby.
 */
@Serializable
public data class LobbyMessage(
    @SerialName("id") val id: String,
    @SerialName("type") val type: Int,
    @SerialName("content") val content: String,
    @SerialName("lobby_id") val lobbyId: String,
    @SerialName("channel_id") val channelId: String,
    @SerialName("author") val author: User,
    @SerialName("lobby_member") val lobbyMember: LobbyMessageMember? = null,
    @SerialName("metadata") val metadata: Map<String, String>? = null,
    @SerialName("moderation_metadata") val moderationMetadata: Map<String, String>? = null,
    @SerialName("flags") val flags: Int = 0,
    @SerialName("application_id") val applicationId: String
)

/**
 * Represents a lobby invite to a linked channel.
 */
@Serializable
public data class LobbyInvite(
    @SerialName("code") val code: String
)
