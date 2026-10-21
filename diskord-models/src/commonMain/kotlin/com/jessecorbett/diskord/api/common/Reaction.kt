package com.jessecorbett.diskord.api.common

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class ReactionCountDetails(
    @SerialName("burst") val burst: Int = 0,
    @SerialName("normal") val normal: Int = 0
)

@Serializable
public data class Reaction(
    @SerialName("count") val count: Int,
    @SerialName("count_details") val countDetails: ReactionCountDetails? = null,
    @SerialName("me") val userHasReacted: Boolean,
    @SerialName("me_burst") val meBurst: Boolean = false,
    @SerialName("emoji") val emoji: Emoji,
    @SerialName("burst_colors") val burstColors: List<String> = emptyList()
)
