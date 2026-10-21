package com.jessecorbett.diskord.api.gateway.events

import com.jessecorbett.diskord.api.common.Channel
import com.jessecorbett.diskord.api.common.PartialApplication
import com.jessecorbett.diskord.api.common.User
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class Ready(
    @SerialName("v") val gatewayProtocolVersion: Int,
    @SerialName("user") val user: User,
    @SerialName("guilds") val guilds: List<UnavailableGuild>,
    @SerialName("session_id") val sessionId: String,
    @SerialName("resume_gateway_url") val resumeGatewayUrl: String = "",
    @SerialName("shard") val shardIdAndNumber: List<Int>? = null,
    @SerialName("application") val application: PartialApplication? = null,
    @SerialName("private_channels") val directMessageChannels: List<Channel> = emptyList(),
    @SerialName("_trace") val debug: List<String> = emptyList()
)
