package com.jessecorbett.diskord.api.global

import com.jessecorbett.diskord.api.common.GuildFeatures
import com.jessecorbett.diskord.api.common.GuildNSFWLevel
import com.jessecorbett.diskord.api.common.Permissions
import com.jessecorbett.diskord.api.common.VerificationLevel
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class PartialGuild(
    @SerialName("owner") val userIsOwner: Boolean? = null,
    @SerialName("permissions") val permissions: Permissions? = null,
    @SerialName("icon") val iconHash: String? = null,
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("banner") val bannerHash: String? = null,
    @SerialName("splash") val splashHash: String? = null,
    @SerialName("description") val description: String? = null,
    @SerialName("features") val features: List<GuildFeatures> = emptyList(),
    @SerialName("verification_level") val verificationLevel: VerificationLevel? = null,
    @SerialName("vanity_url_code") val vanityUrlCode: String? = null,
    @SerialName("nsfw_level") val nsfwLevel: GuildNSFWLevel? = null,
    @SerialName("premium_subscription_count") val premiumSubscriptionCount: Int? = null,
    @SerialName("approximate_member_count") val approximateMemberCount: Int? = null,
    @SerialName("approximate_presence_count") val approximatePresenceCount: Int? = null
)
