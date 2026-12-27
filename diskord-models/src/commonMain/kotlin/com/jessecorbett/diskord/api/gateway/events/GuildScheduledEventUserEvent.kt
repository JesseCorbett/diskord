package com.jessecorbett.diskord.api.gateway.events

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class GuildScheduledEventUserEvent(
    @SerialName("guild_scheduled_event_id") val guildScheduledEventId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("guild_id") val guildId: String
)
