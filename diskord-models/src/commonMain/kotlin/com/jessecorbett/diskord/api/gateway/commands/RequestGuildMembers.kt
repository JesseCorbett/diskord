package com.jessecorbett.diskord.api.gateway.commands

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class RequestGuildMembers(
    @SerialName("guild_id") val snowflakeId: String,
    @SerialName("query") val namePrefix: String? = null,
    @SerialName("limit") val maxResults: Int? = null,
    @SerialName("presences") val includePresences: Boolean = false,
    @SerialName("user_ids") val userIds: List<String>? = null,
    @SerialName("nonce") val nonce: String? = null
)
