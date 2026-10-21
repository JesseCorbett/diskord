package com.jessecorbett.diskord.api.guild

import com.jessecorbett.diskord.api.common.ExplicitContentFilterLevel
import com.jessecorbett.diskord.api.common.GuildFeatures
import com.jessecorbett.diskord.api.common.NotificationsLevel
import com.jessecorbett.diskord.api.common.SystemChannelFlags
import com.jessecorbett.diskord.api.common.VerificationLevel
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class PatchGuild(
    @SerialName("name") val name: String? = null,
    @SerialName("region") val voiceRegionId: String? = null,
    @SerialName("verification_level") val verificationLevel: VerificationLevel? = null,
    @SerialName("default_message_notifications") val defaultNotificationsLevel: NotificationsLevel? = null,
    @SerialName("explicit_content_filter") val explicitContentFilterLevel: ExplicitContentFilterLevel? = null,
    @SerialName("afk_channel_id") val afkChannelId: String? = null,
    @SerialName("afk_timeout") val afkTimeoutSeconds: Int? = null,
    @SerialName("icon") val base64IconData: String? = null,
    @SerialName("owner_id") val ownerId: String? = null,
    @SerialName("splash") val base64SplashData: String? = null,
    @SerialName("banner") val base64BannerData: String? = null,
    @SerialName("system_channel_id") val systemChannelId: String? = null,
    @SerialName("rules_channel_id") val rulesChannelId: String? = null,
    @SerialName("public_updates_channel_id") val publicUpdatesChannelId: String? = null,
    @SerialName("preferred_locale") val preferredLocale: String? = null,
    @SerialName("description") val description: String? = null,
    @SerialName("features") val features: List<GuildFeatures>? = null,
    @SerialName("discovery_splash") val discoverySplash: String? = null,
    @SerialName("system_channel_flags") val systemChannelFlags: SystemChannelFlags? = null,
    @SerialName("premium_progress_bar_enabled") val premiumProgressBarEnabled: Boolean? = null,
    @SerialName("safety_alerts_channel_id") val safetyAlertsChannelId: String? = null
)
