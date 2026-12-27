package com.jessecorbett.diskord.api.common

import com.jessecorbett.diskord.api.global.PartialGuild
import com.jessecorbett.diskord.internal.CodeEnum
import com.jessecorbett.diskord.internal.CodeEnumSerializer
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@Serializable
public data class PartialApplication(
    @SerialName("id") val id: String,
    @SerialName("flags") val flags: Int? = null,
    @SerialName("flags_new") val flagsNew: String? = null,
    @SerialName("name") val name: String? = null,
    @SerialName("icon") val icon: String? = null,
    @SerialName("description") val description: String? = null
)

@Serializable
public data class Application(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("icon") val icon: String? = null,
    @SerialName("description") val description: String = "",
    @SerialName("rpc_origins") val rpcOrigins: List<String> = emptyList(),
    @SerialName("bot_public") val botPublic: Boolean = false,
    @SerialName("bot_require_code_grant") val botRequireCodeGrant: Boolean = false,
    @SerialName("bot") val bot: User? = null,
    @SerialName("terms_of_service_url") val termsOfServiceUrl: String? = null,
    @SerialName("privacy_policy_url") val privacyPolicyUrl: String? = null,
    @SerialName("owner") val owner: User? = null,
    @Deprecated("Removed from Discord Application object.")
    @SerialName("summary") val summary: String = "",
    @SerialName("verify_key") val verifyKey: String = "",
    @SerialName("team") val team: Team? = null,
    @SerialName("guild_id") val guildId: String? = null,
    @SerialName("guild") val guild: PartialGuild? = null,
    @SerialName("primary_sku_id") val primarySkuId: String? = null,
    @SerialName("slug") val slug: String? = null,
    @SerialName("cover_image") val coverImage: String? = null,
    @SerialName("flags") val flags: Int? = null,
    @SerialName("flags_new") val flagsNew: String? = null,
    @SerialName("approximate_guild_count") val approximateGuildCount: Int? = null,
    @SerialName("approximate_user_install_count") val approximateUserInstallCount: Int? = null,
    @SerialName("approximate_user_authorization_count") val approximateUserAuthorizationCount: Int? = null,
    @SerialName("redirect_uris") val redirectUris: List<String> = emptyList(),
    @SerialName("interactions_endpoint_url") val interactionsEndpointUrl: String? = null,
    @SerialName("role_connections_verification_url") val roleConnectionsVerificationUrl: String? = null,
    @SerialName("event_webhooks_url") val eventWebhooksUrl: String? = null,
    @SerialName("event_webhooks_status") val eventWebhooksStatus: ApplicationEventWebhookStatus? = null,
    @SerialName("event_webhooks_types") val eventWebhooksTypes: List<String>? = null,
    @SerialName("tags") val tags: List<String> = emptyList(),
    @SerialName("install_params") val installParams: InstallParams? = null,
    @SerialName("integration_types_config") val integrationTypesConfig: Map<String, ApplicationIntegrationTypeConfiguration>? = null,
    @SerialName("custom_install_url") val customInstallUrl: String? = null
)

@Serializable(with = ApplicationIntegrationTypeSerializer::class)
public enum class ApplicationIntegrationType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    GUILD_INSTALL(0),
    USER_INSTALL(1)
}

public class ApplicationIntegrationTypeSerializer : CodeEnumSerializer<ApplicationIntegrationType>(
    ApplicationIntegrationType.UNKNOWN,
    ApplicationIntegrationType.entries.toTypedArray()
)

@Serializable
public data class ApplicationIntegrationTypeConfiguration(
    @SerialName("oauth2_install_params") val oauth2InstallParams: InstallParams? = null
)

@Serializable(with = ApplicationEventWebhookStatusSerializer::class)
public enum class ApplicationEventWebhookStatus(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    DISABLED(1),
    ENABLED(2),
    DISABLED_BY_DISCORD(3)
}

public class ApplicationEventWebhookStatusSerializer : CodeEnumSerializer<ApplicationEventWebhookStatus>(
    ApplicationEventWebhookStatus.UNKNOWN,
    ApplicationEventWebhookStatus.entries.toTypedArray()
)

public enum class ApplicationFlag(public val mask: Int) {
    APPLICATION_AUTO_MODERATION_RULE_CREATE_BADGE(1 shl 6),
    GATEWAY_PRESENCE(1 shl 12),
    GATEWAY_PRESENCE_LIMITED(1 shl 13),
    GATEWAY_GUILD_MEMBERS(1 shl 14),
    GATEWAY_GUILD_MEMBERS_LIMITED(1 shl 15),
    VERIFICATION_PENDING_GUILD_LIMIT(1 shl 16),
    EMBEDDED(1 shl 17),
    GATEWAY_MESSAGE_CONTENT(1 shl 18),
    GATEWAY_MESSAGE_CONTENT_LIMITED(1 shl 19),
    APPLICATION_COMMAND_BADGE(1 shl 23)
}

@Serializable(with = ApplicationFlagsSerializer::class)
public data class ApplicationFlags(val value: Int) {
    public operator fun contains(flag: ApplicationFlag): Boolean = value and flag.mask == flag.mask

    public operator fun contains(flags: ApplicationFlags): Boolean = value and flags.value == flags.value

    public operator fun plus(flag: ApplicationFlag): ApplicationFlags = ApplicationFlags(value or flag.mask)

    public operator fun plus(flags: ApplicationFlags): ApplicationFlags = ApplicationFlags(value or flags.value)

    public operator fun minus(flag: ApplicationFlag): ApplicationFlags = ApplicationFlags(value and flag.mask.inv())

    public operator fun minus(flags: ApplicationFlags): ApplicationFlags = ApplicationFlags(value and flags.value.inv())

    public companion object {
        public val NONE: ApplicationFlags = ApplicationFlags(0)

        public fun of(vararg flags: ApplicationFlag): ApplicationFlags =
            ApplicationFlags(flags.fold(0) { acc, flag -> acc or flag.mask })
    }
}

public object ApplicationFlagsSerializer : KSerializer<ApplicationFlags> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("ApplicationFlags", PrimitiveKind.INT)

    override fun deserialize(decoder: Decoder): ApplicationFlags = ApplicationFlags(decoder.decodeInt())

    override fun serialize(encoder: Encoder, value: ApplicationFlags): Unit = encoder.encodeInt(value.value)
}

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

@Serializable(with = TeamMembershipStateSerializer::class)
public enum class TeamMembershipState(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    INVITED(1),
    ACCEPTED(2)
}

public class TeamMembershipStateSerializer : CodeEnumSerializer<TeamMembershipState>(
    TeamMembershipState.UNKNOWN,
    TeamMembershipState.entries.toTypedArray()
)

public object TeamMemberRole {
    public const val ADMIN: String = "admin"
    public const val DEVELOPER: String = "developer"
    public const val READ_ONLY: String = "read_only"
}

@Serializable
public data class TeamMember(
    @SerialName("membership_state") val membershipState: Int,
    @SerialName("team_id") val teamId: String,
    @SerialName("user") val user: User,
    @SerialName("role") val role: String? = null
) {
    public val membershipStateEnum: TeamMembershipState
        get() = TeamMembershipState.entries.find { it.code == membershipState } ?: TeamMembershipState.UNKNOWN
}

@Serializable
public data class PatchApplication(
    @SerialName("custom_install_url") val customInstallUrl: String? = null,
    @SerialName("description") val description: String? = null,
    @SerialName("role_connections_verification_url") val roleConnectionsVerificationUrl: String? = null,
    @SerialName("install_params") val installParams: InstallParams? = null,
    @SerialName("integration_types_config") val integrationTypesConfig: Map<String, ApplicationIntegrationTypeConfiguration>? = null,
    @SerialName("flags") val flags: Int? = null,
    @SerialName("icon") val icon: String? = null,
    @SerialName("cover_image") val coverImage: String? = null,
    @SerialName("interactions_endpoint_url") val interactionsEndpointUrl: String? = null,
    @SerialName("tags") val tags: List<String>? = null,
    @SerialName("event_webhooks_url") val eventWebhooksUrl: String? = null,
    @SerialName("event_webhooks_status") val eventWebhooksStatus: ApplicationEventWebhookStatus? = null,
    @SerialName("event_webhooks_types") val eventWebhooksTypes: List<String>? = null
)

@Serializable
public data class ActivityInstance(
    @SerialName("application_id") val applicationId: String,
    @SerialName("instance_id") val instanceId: String,
    @SerialName("launch_id") val launchId: String,
    @SerialName("location") val location: ActivityLocation,
    @SerialName("users") val users: List<String>
)

public object ActivityLocationKind {
    public const val GUILD_CHANNEL: String = "gc"
    public const val PRIVATE_CHANNEL: String = "pc"
}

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
