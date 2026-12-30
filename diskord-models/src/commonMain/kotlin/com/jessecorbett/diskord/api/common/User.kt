package com.jessecorbett.diskord.api.common

import com.jessecorbett.diskord.internal.CodeEnum
import com.jessecorbett.diskord.internal.CodeEnumSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class User(
    @SerialName("id") val id: String,
    @SerialName("username") val username: String,
    @SerialName("discriminator") val discriminator: String,
    @SerialName("global_name") val displayName: String? = null,
    @SerialName("avatar") val avatarHash: String? = null,
    @SerialName("bot") val isBot: Boolean? = null,
    @SerialName("system") val isSystem: Boolean? = null,
    @SerialName("mfa_enabled") val twoFactorAuthEnabled: Boolean? = null,
    @SerialName("banner") val bannerHash: String? = null,
    @SerialName("accent_color") val accentColor: Color? = null,
    @SerialName("locale") val locale: String? = null,
    @SerialName("verified") val isVerified: Boolean? = null,
    @SerialName("email") val email: String? = null,
    @SerialName("flags") val flags: UserFlags = UserFlags.NONE,
    @SerialName("premium_type") val premiumType: PremiumType? = null,
    @SerialName("public_flags") val publicFlags: UserFlags = UserFlags.NONE,
    @SerialName("avatar_decoration_data") val avatarDecorationData: AvatarDecorationData? = null,
    @SerialName("primary_guild") val primaryGuild: UserPrimaryGuild? = null,
    @SerialName("collectibles") val collectibles: UserCollectibles? = null
)

@Serializable
public data class UserPrimaryGuild(
    @SerialName("identity_guild_id") val identityGuildId: String? = null,
    @SerialName("identity_enabled") val identityEnabled: Boolean? = null,
    @SerialName("tag") val tag: String? = null,
    @SerialName("badge") val badge: String? = null
)

@Serializable
public data class UserCollectibles(
    @SerialName("nameplate") val nameplate: UserNameplate? = null
)

@Serializable
public data class UserNameplate(
    @SerialName("sku_id") val skuId: String? = null,
    @SerialName("asset") val asset: String? = null,
    @SerialName("label") val label: String? = null,
    @SerialName("palette") val palette: String? = null
)

@Serializable
public data class AvatarDecorationData(
    @SerialName("asset") val asset: String,
    @SerialName("sku_id") val skuId: String? = null
)

@Serializable(with = PremiumTypeSerializer::class)
public enum class PremiumType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    NONE(0),
    NITRO_CLASSIC(1),
    NITRO(2),
    NITRO_BASIC(3)
}

public class PremiumTypeSerializer : CodeEnumSerializer<PremiumType>(PremiumType.UNKNOWN, PremiumType.entries.toTypedArray())
