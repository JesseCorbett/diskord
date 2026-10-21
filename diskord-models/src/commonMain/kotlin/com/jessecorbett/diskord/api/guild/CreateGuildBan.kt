package com.jessecorbett.diskord.api.guild

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class CreateGuildBan(
    @SerialName("delete_message_seconds") val deleteMessageSeconds: Int = 0
)

@Serializable
public data class BulkBan(
    @SerialName("user_ids") val userIds: List<String>,
    @SerialName("delete_message_seconds") val deleteMessageSeconds: Int = 0
)

@Serializable
public data class BulkBanResponse(
    @SerialName("banned_users") val bannedUsers: List<String>,
    @SerialName("failed_users") val failedUsers: List<String>
)
