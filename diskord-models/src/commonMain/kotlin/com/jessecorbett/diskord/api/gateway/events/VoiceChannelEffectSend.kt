package com.jessecorbett.diskord.api.gateway.events

import com.jessecorbett.diskord.api.common.Emoji
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class VoiceChannelEffectSend(
    @SerialName("channel_id") val channelId: String,
    @SerialName("guild_id") val guildId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("emoji") val emoji: Emoji? = null,
    @SerialName("animation_type") val animationType: Int? = null,
    @SerialName("animation_id") val animationId: Int? = null,
    @SerialName("sound_id") val soundId: String? = null,
    @SerialName("sound_volume") val soundVolume: Double? = null
)

public enum class VoiceChannelEffectAnimationType(public val code: Int) {
    PREMIUM(0),
    BASIC(1)
}
