package com.jessecorbett.diskord.api.guild

import com.jessecorbett.diskord.api.common.WelcomeScreenChannel
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class PatchWelcomeScreen(
    @SerialName("enabled") val enabled: Boolean? = null,
    @SerialName("welcome_channels") val welcomeChannels: List<WelcomeScreenChannel>? = null,
    @SerialName("description") val description: String? = null
)
