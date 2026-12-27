package com.jessecorbett.diskord.api.common

import com.jessecorbett.diskord.internal.CodeEnum
import com.jessecorbett.diskord.internal.CodeEnumSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class GuildIntegration(
    @SerialName("id") val id: String,
    @SerialName("guild_id") val guildId: String? = null,
    @SerialName("name") val name: String,
    @SerialName("type") val type: String,
    @SerialName("enabled") val enabled: Boolean,
    @SerialName("syncing") val syncing: Boolean? = null,
    @SerialName("role_id") val roleId: String? = null,
    @SerialName("enable_emoticons") val twitchEmojiSync: Boolean? = null,
    @SerialName("expire_behavior") val expireBehavior: IntegrationExpireBehavior? = null,
    @SerialName("expire_grace_period") val expirationGracePeriod: Int? = null,
    @SerialName("user") val user: User? = null,
    @SerialName("account") val account: IntegrationAccount,
    @SerialName("synced_at") val syncedAt: String? = null,
    @SerialName("subscriber_count") val subscriberCount: Int? = null,
    @SerialName("revoked") val revoked: Boolean? = null,
    @SerialName("application") val application: IntegrationApplication? = null,
    @SerialName("scopes") val scopes: List<String>? = null
)

@Serializable
public data class IntegrationAccount(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String
)

@Serializable(with = IntegrationExpireBehaviorSerializer::class)
public enum class IntegrationExpireBehavior(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    REMOVE_ROLE(0),
    KICK(1)
}

public class IntegrationExpireBehaviorSerializer : CodeEnumSerializer<IntegrationExpireBehavior>(IntegrationExpireBehavior.UNKNOWN, IntegrationExpireBehavior.entries.toTypedArray())

@Serializable
public data class IntegrationApplication(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("icon") val iconHash: String? = null,
    @SerialName("description") val description: String,
    @Deprecated("Removed from Discord API.")
    @SerialName("summary") val summary: String? = null,
    @SerialName("bot") val botUser: User? = null
)
