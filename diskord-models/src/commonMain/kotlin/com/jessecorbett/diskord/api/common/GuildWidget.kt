package com.jessecorbett.diskord.api.common

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Guild Widget Settings object (`GET /guilds/{guild.id}/widget`, `PATCH /guilds/{guild.id}/widget`).
 */
@Serializable
public data class GuildWidget(
    @SerialName("enabled") val enabled: Boolean,
    @SerialName("channel_id") val channelId: String? = null
)

/**
 * Guild Widget object (`GET /guilds/{guild.id}/widget.json`).
 */
@Serializable
public data class GuildWidgetData(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("instant_invite") val instantInvite: String? = null,
    @SerialName("channels") val channels: List<GuildWidgetChannel> = emptyList(),
    @SerialName("members") val members: List<GuildWidgetMember> = emptyList(),
    @SerialName("presence_count") val presenceCount: Int = 0
)

@Serializable
public data class GuildWidgetChannel(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("position") val position: Int
)

@Serializable
public data class GuildWidgetMember(
    @SerialName("id") val id: String,
    @SerialName("username") val username: String,
    @SerialName("discriminator") val discriminator: String,
    @SerialName("avatar") val avatar: String? = null,
    @SerialName("status") val status: String,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("nick") val nick: String? = null,
    @SerialName("channel_id") val channelId: String? = null,
    @SerialName("deaf") val deaf: Boolean? = null,
    @SerialName("mute") val mute: Boolean? = null,
    @SerialName("self_deaf") val selfDeaf: Boolean? = null,
    @SerialName("self_mute") val selfMute: Boolean? = null,
    @SerialName("suppress") val suppress: Boolean? = null
)

public enum class GuildWidgetStyle(public val queryValue: String) {
    SHIELD("shield"),
    BANNER1("banner1"),
    BANNER2("banner2"),
    BANNER3("banner3"),
    BANNER4("banner4")
}

/**
 * Partial invite returned by `GET /guilds/{guild.id}/vanity-url`.
 */
@Serializable
public data class VanityUrl(
    @SerialName("code") val code: String? = null,
    @SerialName("uses") val uses: Int = 0
)
