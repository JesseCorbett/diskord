package com.jessecorbett.diskord.api.common

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class VoiceState(
    @SerialName("guild_id") val guildId: String? = null,
    @SerialName("channel_id") val channelId: String?,
    @SerialName("user_id") val userId: String,
    @SerialName("member") val guildMember: GuildMember? = null,
    @SerialName("session_id") val sessionId: String,
    @SerialName("deaf") val userIsServerDeafened: Boolean,
    @SerialName("mute") val userIsServerMuted: Boolean,
    @SerialName("self_mute") val userSelfIsMuted: Boolean,
    @SerialName("self_deaf") val userIsSelfDeafened: Boolean,
    @SerialName("self_stream") val userIsStreaming: Boolean? = null,
    @SerialName("self_video") val userHasCameraActive: Boolean = false,
    @SerialName("suppress") val userIsMutedByCurrentUser: Boolean,
    @SerialName("request_to_speak_timestamp") val requestToSpeakTimestamp: String? = null
)
