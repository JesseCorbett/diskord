package com.jessecorbett.diskord.api.common.audit

import com.jessecorbett.diskord.api.automod.AutoModerationRule
import com.jessecorbett.diskord.api.common.Channel
import com.jessecorbett.diskord.api.common.IntegrationAccount
import com.jessecorbett.diskord.api.common.User
import com.jessecorbett.diskord.api.common.Webhook
import com.jessecorbett.diskord.api.event.GuildScheduledEvent
import com.jessecorbett.diskord.api.interaction.command.Command
import com.jessecorbett.diskord.internal.CodeEnum
import com.jessecorbett.diskord.internal.CodeEnumSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class AuditLog(
    @SerialName("webhooks") val webhooks: List<Webhook> = emptyList(),
    @SerialName("users") val users: List<User> = emptyList(),
    @SerialName("audit_log_entries") val entries: List<AuditLogEntry> = emptyList(),
    @SerialName("integrations") val integrations: List<PartialGuildIntegration> = emptyList(),
    @SerialName("application_commands") val applicationCommands: List<Command> = emptyList(),
    @SerialName("auto_moderation_rules") val autoModerationRules: List<AutoModerationRule> = emptyList(),
    @SerialName("guild_scheduled_events") val guildScheduledEvents: List<GuildScheduledEvent> = emptyList(),
    @SerialName("threads") val threads: List<Channel> = emptyList()
)

@Serializable
public data class PartialGuildIntegration(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("type") val type: String,
    @SerialName("account") val account: IntegrationAccount,
    @SerialName("application_id") val applicationId: String? = null
)

@Serializable(with = OverwrittenEntityTypeSerializer::class)
public enum class OverwrittenEntityType(public override val code: Int): CodeEnum {
    UNKNOWN(-1),
    MEMBER(1),
    ROLE(0)
}

public class OverwrittenEntityTypeSerializer : CodeEnumSerializer<OverwrittenEntityType>(OverwrittenEntityType.UNKNOWN, OverwrittenEntityType.entries.toTypedArray())

@Serializable(with = AuditLogActionTypeSerializer::class)
public enum class AuditLogActionType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    GUILD_UPDATE(1),
    CHANNEL_CREATE(10),
    CHANNEL_UPDATE(11),
    CHANNEL_DELETE(12),
    CHANNEL_OVERWRITE_CREATE(13),
    CHANNEL_OVERWRITE_UPDATE(14),
    CHANNEL_OVERWRITE_DELETE(15),
    CHANNEL_POSITION_UPDATE(16),
    MEMBER_KICK(20),
    MEMBER_PRUNE(21),
    MEMBER_BAN_ADD(22),
    MEMBER_BAN_REMOVE(23),
    MEMBER_UPDATE(24),
    MEMBER_ROLE_UPDATE(25),
    MEMBER_MOVE(26),
    MEMBER_DISCONNECT(27),
    BOT_ADD(28),
    ROLE_CREATE(30),
    ROLE_UPDATE(31),
    ROLE_DELETE(32),
    ROLE_POSITION_UPDATE(33),
    INVITE_CREATE(40),
    INVITE_UPDATE(41),
    INVITE_DELETE(42),
    WEBHOOK_CREATE(50),
    WEBHOOK_UPDATE(51),
    WEBHOOK_DELETE(52),
    EMOJI_CREATE(60),
    EMOJI_UPDATE(61),
    EMOJI_DELETE(62),
    MESSAGE_DELETE(72),
    MESSAGE_BULK_DELETE(73),
    MESSAGE_PIN(74),
    MESSAGE_UNPIN(75),
    INTEGRATION_CREATE(80),
    INTEGRATION_UPDATE(81),
    INTEGRATION_DELETE(82),
    STAGE_INSTANCE_CREATE(83),
    STAGE_INSTANCE_UPDATE(84),
    STAGE_INSTANCE_DELETE(85),
    STICKER_CREATE(90),
    STICKER_UPDATE(91),
    STICKER_DELETE(92),
    GUILD_SCHEDULED_EVENT_CREATE(100),
    GUILD_SCHEDULED_EVENT_UPDATE(101),
    GUILD_SCHEDULED_EVENT_DELETE(102),
    THREAD_CREATE(110),
    THREAD_UPDATE(111),
    THREAD_DELETE(112),
    APPLICATION_COMMAND_PERMISSION_UPDATE(121),
    SOUNDBOARD_SOUND_CREATE(130),
    SOUNDBOARD_SOUND_UPDATE(131),
    SOUNDBOARD_SOUND_DELETE(132),
    AUTO_MODERATION_RULE_CREATE(140),
    AUTO_MODERATION_RULE_UPDATE(141),
    AUTO_MODERATION_RULE_DELETE(142),
    AUTO_MODERATION_BLOCK_MESSAGE(143),
    AUTO_MODERATION_FLAG_TO_CHANNEL(144),
    AUTO_MODERATION_USER_COMMUNICATION_DISABLED(145),
    AUTO_MODERATION_QUARANTINE_USER(146),
    CREATOR_MONETIZATION_REQUEST_CREATED(150),
    CREATOR_MONETIZATION_TERMS_ACCEPTED(151),
    ONBOARDING_PROMPT_CREATE(163),
    ONBOARDING_PROMPT_UPDATE(164),
    ONBOARDING_PROMPT_DELETE(165),
    ONBOARDING_CREATE(166),
    ONBOARDING_UPDATE(167),
    HOME_SETTINGS_CREATE(190),
    HOME_SETTINGS_UPDATE(191),
    VOICE_CHANNEL_STATUS_CREATE(192),
    VOICE_CHANNEL_STATUS_DELETE(193)
}

public class AuditLogActionTypeSerializer : CodeEnumSerializer<AuditLogActionType>(AuditLogActionType.UNKNOWN, AuditLogActionType.entries.toTypedArray())
