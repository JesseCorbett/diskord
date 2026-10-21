package com.jessecorbett.diskord.api.gateway.commands

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class UpdateVoiceState(
    @SerialName("guild_id") val guildId: String,
    @SerialName("channel_id") val channelId: String?,
    @SerialName("self_mute") val userIsMuted: Boolean,
    @SerialName("self_deaf") val userIsDeafened: Boolean
)
