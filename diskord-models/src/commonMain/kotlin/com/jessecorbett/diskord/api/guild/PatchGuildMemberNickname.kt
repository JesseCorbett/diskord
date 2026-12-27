package com.jessecorbett.diskord.api.guild

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class PatchGuildMemberNickname(
    @SerialName("nick") val nickname: String? = null,
    @SerialName("banner") val banner: String? = null,
    @SerialName("avatar") val avatar: String? = null,
    @SerialName("bio") val bio: String? = null
)

public typealias PatchCurrentMember = PatchGuildMemberNickname
