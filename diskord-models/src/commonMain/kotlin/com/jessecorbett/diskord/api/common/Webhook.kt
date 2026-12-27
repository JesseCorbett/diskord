package com.jessecorbett.diskord.api.common

import com.jessecorbett.diskord.api.global.PartialGuild
import com.jessecorbett.diskord.internal.CodeEnum
import com.jessecorbett.diskord.internal.CodeEnumSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class Webhook(
    @SerialName("id") val id: String,
    @SerialName("type") val type: WebhookType,
    @SerialName("guild_id") val guildId: String? = null,
    @SerialName("channel_id") val channelId: String? = null,
    @SerialName("user") val user: User? = null,
    @SerialName("name") val defaultName: String? = null,
    @SerialName("avatar") val defaultAvatarHash: String? = null,
    @SerialName("token") val token: String? = null,
    @SerialName("application_id") val applicationId: String? = null,
    @SerialName("source_guild") val sourceGuild: PartialGuild? = null,
    @SerialName("source_channel") val sourceChannel: WebhookSourceChannel? = null,
    @SerialName("url") val url: String? = null
)

@Serializable
public data class WebhookSourceChannel(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String
)

@Serializable(with = WebhookTypeSerializer::class)
public enum class WebhookType(public override val code: Int): CodeEnum {
    UNKNOWN(-1),
    /**
     * Incoming Webhooks can post messages to channels with a generated token
     */
    INCOMING(1),

    /**
     * Channel Follower Webhooks are internal webhooks used with Channel Following to post new messages into channels
     */
    CHANNEL_FOLLOWER(2),

    /**
     * Application webhooks are webhooks used with Interactions
     */
    APPLICATION(3)
}

public class WebhookTypeSerializer : CodeEnumSerializer<WebhookType>(WebhookType.UNKNOWN, WebhookType.entries.toTypedArray())
