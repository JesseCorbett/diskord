package com.jessecorbett.diskord.api.gateway.commands

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class RequestSoundboardSounds(
    @SerialName("guild_ids") val guildIds: List<String>
)
