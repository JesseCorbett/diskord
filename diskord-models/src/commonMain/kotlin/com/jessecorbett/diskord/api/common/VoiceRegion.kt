package com.jessecorbett.diskord.api.common

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class VoiceRegion(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @Deprecated("Removed from Discord Voice Region object.")
    @SerialName("vip") val vipOnly: Boolean = false,
    @SerialName("optimal") val optimalForCurrentUser: Boolean,
    @SerialName("deprecated") val deprecated: Boolean,
    @SerialName("custom") val customRegion: Boolean
)
