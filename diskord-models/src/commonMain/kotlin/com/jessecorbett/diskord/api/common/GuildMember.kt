package com.jessecorbett.diskord.api.common

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class GuildMember(
    @SerialName("user") val user: User? = null,
    @SerialName("nick") val nickname: String? = null,
    @SerialName("avatar") val avatar: String? = null,
    @SerialName("banner") val banner: String? = null,
    @SerialName("roles") val roleIds: List<String>,
    @SerialName("joined_at") val joinedAt: String,
    @SerialName("premium_since") val premiumSince: String? = null,
    @SerialName("deaf") val isDeaf: Boolean = false,
    @SerialName("mute") val isMute: Boolean = false,
    @SerialName("flags") val flags: Int = 0,
    @SerialName("pending") val pending: Boolean? = null,
    @SerialName("permissions") val permissions: Permissions? = null,
    @SerialName("communication_disabled_until") val communicationDisabledUntil: String? = null,
    @SerialName("avatar_decoration_data") val avatarDecorationData: AvatarDecorationData? = null
)

@Serializable
public data class PartialMember(
    @SerialName("nick") val nickname: String? = null,
    @SerialName("avatar") val avatar: String? = null,
    @SerialName("roles") val roleIds: List<String>,
    @SerialName("joined_at") val joinedAt: String,
    @SerialName("flags") val flags: Int = 0,
    @SerialName("permissions") val permissions: Permissions? = null,
)
