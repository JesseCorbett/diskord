package com.jessecorbett.diskord.api.common

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class PartialApplication(
    @SerialName("id") val id: String,
    @SerialName("flags") val flags: Int? = null,
    @SerialName("flags_new") val flagsNew: String? = null
)

@Serializable
public data class Application(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("icon") val icon: String?,
    @SerialName("description") val description: String,
    @SerialName("rpc_origins") val rpcOrigins: List<String> = emptyList(),
    @SerialName("bot_public") val botPublic: Boolean,
    @SerialName("bot_require_code_grant") val botRequireCodeGrant: Boolean,
    @SerialName("bot") val bot: User? = null,
    @SerialName("terms_of_service_url") val termsOfServiceUrl: String? = null,
    @SerialName("privacy_policy_url") val privacyPolicyUrl: String? = null,
    @SerialName("owner") val owner: User? = null,
    @SerialName("summary") val summary: String = "",
    @SerialName("verify_key") val verifyKey: String,
    @SerialName("team") val team: Team? = null,
    @SerialName("guild_id") val guildId: String? = null,
    @SerialName("primary_sku_id") val primarySkuId: String? = null,
    @SerialName("slug") val slug: String? = null,
    @SerialName("cover_image") val coverImage: String? = null,
    @SerialName("flags") val flags: Int? = null,
    @SerialName("approximate_guild_count") val approximateGuildCount: Int? = null,
    @SerialName("approximate_user_install_count") val approximateUserInstallCount: Int? = null,
    @SerialName("redirect_uris") val redirectUris: List<String> = emptyList(),
    @SerialName("interactions_endpoint_url") val interactionsEndpointUrl: String? = null,
    @SerialName("role_connections_verification_url") val roleConnectionsVerificationUrl: String? = null,
    @SerialName("tags") val tags: List<String> = emptyList(),
    @SerialName("install_params") val installParams: InstallParams? = null,
    @SerialName("custom_install_url") val customInstallUrl: String? = null
)

@Serializable
public data class InstallParams(
    @SerialName("scopes") val scopes: List<String>,
    @SerialName("permissions") val permissions: Permissions
)

@Serializable
public data class Team(
    @SerialName("icon") val icon: String?,
    @SerialName("id") val id: String,
    @SerialName("members") val members: List<TeamMember>,
    @SerialName("name") val name: String,
    @SerialName("owner_user_id") val ownerUserId: String
)

@Serializable
public data class TeamMember(
    @SerialName("membership_state") val membershipState: Int,
    @SerialName("team_id") val teamId: String,
    @SerialName("user") val user: User,
    @SerialName("role") val role: String
)

@Serializable
public data class PatchApplication(
    @SerialName("custom_install_url") val customInstallUrl: String? = null,
    @SerialName("description") val description: String? = null,
    @SerialName("role_connections_verification_url") val roleConnectionsVerificationUrl: String? = null,
    @SerialName("install_params") val installParams: InstallParams? = null,
    @SerialName("flags") val flags: Int? = null,
    @SerialName("icon") val icon: String? = null,
    @SerialName("cover_image") val coverImage: String? = null,
    @SerialName("interactions_endpoint_url") val interactionsEndpointUrl: String? = null,
    @SerialName("tags") val tags: List<String>? = null,
    @SerialName("event_webhooks_url") val eventWebhooksUrl: String? = null
)

@Serializable
public data class ActivityInstance(
    @SerialName("application_id") val applicationId: String,
    @SerialName("instance_id") val instanceId: String,
    @SerialName("launch_id") val launchId: String,
    @SerialName("location") val location: ActivityLocation,
    @SerialName("users") val users: List<String>
)

@Serializable
public data class ActivityLocation(
    @SerialName("id") val id: String,
    @SerialName("kind") val kind: String,
    @SerialName("channel_id") val channelId: String? = null,
    @SerialName("guild_id") val guildId: String? = null
)

@Serializable
public data class ApplicationEmojis(
    @SerialName("items") val items: List<Emoji>
)
