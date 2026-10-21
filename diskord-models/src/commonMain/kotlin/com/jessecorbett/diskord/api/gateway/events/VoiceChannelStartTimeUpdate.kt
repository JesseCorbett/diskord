package com.jessecorbett.diskord.api.gateway.events

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class VoiceChannelStartTimeUpdate(
    @SerialName("id") val id: String,
    @SerialName("guild_id") val guildId: String,
    @SerialName("voice_start_time") val voiceStartTime: Long? = null
)
