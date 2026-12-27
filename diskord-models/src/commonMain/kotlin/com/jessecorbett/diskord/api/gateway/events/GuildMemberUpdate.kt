package com.jessecorbett.diskord.api.gateway.events

import com.jessecorbett.diskord.api.common.AvatarDecorationData
import com.jessecorbett.diskord.api.common.User
import com.jessecorbett.diskord.api.common.UserCollectibles
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class GuildMemberUpdate(
    @SerialName("guild_id") val guildId: String,
    @SerialName("roles") val roles: List<String>,
    @SerialName("user") val user: User,
    @SerialName("nick") val nickname: String? = null,
    @SerialName("avatar") val avatar: String? = null,
    @SerialName("banner") val banner: String? = null,
    @SerialName("joined_at") val joinedAt: String? = null,
    @SerialName("premium_since") val boostedGuildSince: String? = null,
    @SerialName("deaf") val isDeaf: Boolean? = null,
    @SerialName("mute") val isMute: Boolean? = null,
    @SerialName("pending") val pendingMembershipScreening: Boolean? = null,
    @SerialName("communication_disabled_until") val communicationDisabledUntil: String? = null,
    @SerialName("avatar_decoration_data") val avatarDecorationData: AvatarDecorationData? = null,
    @SerialName("collectibles") val collectibles: UserCollectibles? = null
)
