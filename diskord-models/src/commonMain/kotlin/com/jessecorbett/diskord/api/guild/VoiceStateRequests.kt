package com.jessecorbett.diskord.api.guild

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Request body for modifying the current user's voice state.
 */
@Serializable
public data class ModifyCurrentUserVoiceState(
    @SerialName("channel_id") val channelId: String? = null,
    @SerialName("suppress") val suppress: Boolean? = null,
    @SerialName("request_to_speak_timestamp") val requestToSpeakTimestamp: String? = null
)

/**
 * Request body for modifying another user's voice state.
 */
@Serializable
public data class ModifyUserVoiceState(
    @SerialName("channel_id") val channelId: String? = null,
    @SerialName("suppress") val suppress: Boolean? = null
)
