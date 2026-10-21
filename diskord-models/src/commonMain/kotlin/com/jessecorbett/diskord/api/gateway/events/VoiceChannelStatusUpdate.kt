package com.jessecorbett.diskord.api.gateway.events

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class VoiceChannelStatusUpdate(
    @SerialName("id") val id: String,
    @SerialName("guild_id") val guildId: String,
    @SerialName("status") val status: String? = null
)
