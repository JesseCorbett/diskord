package com.jessecorbett.diskord.api.gateway.events

import com.jessecorbett.diskord.api.common.AvatarDecorationData
import com.jessecorbett.diskord.api.common.User
import com.jessecorbett.diskord.api.common.UserCollectibles
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * [com.jessecorbett.diskord.api.common.GuildMember] plus guild_id
 */
@Serializable
public data class GuildMemberAdd(
    @SerialName("user") val user: User,
    @SerialName("nick") val nickname: String? = null,
    @SerialName("avatar") val avatar: String? = null,
    @SerialName("banner") val banner: String? = null,
    @SerialName("roles") val roleIds: List<String>,
    @SerialName("joined_at") val joinedAt: String? = null,
    @SerialName("deaf") val isDeaf: Boolean,
    @SerialName("mute") val isMute: Boolean,
    @SerialName("guild_id") val guildId: String,
    @SerialName("premium_since") val premiumSince: String? = null,
    @SerialName("flags") val flags: Int = 0,
    @SerialName("pending") val pending: Boolean? = null,
    @SerialName("permissions") val permissions: String? = null,
    @SerialName("communication_disabled_until") val communicationDisabledUntil: String? = null,
    @SerialName("avatar_decoration_data") val avatarDecorationData: AvatarDecorationData? = null,
    @SerialName("collectibles") val collectibles: UserCollectibles? = null
)
