package com.jessecorbett.diskord.api.common

import com.jessecorbett.diskord.internal.CodeEnum
import com.jessecorbett.diskord.internal.CodeEnumSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable(with = ReactionTypeSerializer::class)
public enum class ReactionType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    NORMAL(0),
    BURST(1)
}

public class ReactionTypeSerializer : CodeEnumSerializer<ReactionType>(ReactionType.UNKNOWN, ReactionType.entries.toTypedArray())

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
