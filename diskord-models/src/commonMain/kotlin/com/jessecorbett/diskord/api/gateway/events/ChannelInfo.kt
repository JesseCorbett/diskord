package com.jessecorbett.diskord.api.gateway.events

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class ChannelInfo(
    @SerialName("guild_id") val guildId: String,
    @SerialName("channels") val channels: List<ChannelInfoEntry>
)

@Serializable
public data class ChannelInfoEntry(
    @SerialName("id") val id: String,
    @SerialName("status") val status: String? = null,
    @SerialName("voice_start_time") val voiceStartTime: Long? = null
)
