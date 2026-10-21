package com.jessecorbett.diskord.api.gateway.commands

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class RequestChannelInfo(
    @SerialName("guild_id") val guildId: String,
    @SerialName("fields") val fields: List<String>
)
