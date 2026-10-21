package com.jessecorbett.diskord.api.common

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class UserConnection(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("type") val type: String,
    @SerialName("revoked") val revoked: Boolean? = null,
    @SerialName("integrations") val integrations: List<GuildIntegration> = emptyList(),
    @SerialName("verified") val verified: Boolean = false,
    @SerialName("friend_sync") val friendSync: Boolean = false,
    @SerialName("show_activity") val showActivity: Boolean = false,
    @SerialName("two_way_link") val twoWayLink: Boolean = false,
    @SerialName("visibility") val visibility: Int = 0
)
