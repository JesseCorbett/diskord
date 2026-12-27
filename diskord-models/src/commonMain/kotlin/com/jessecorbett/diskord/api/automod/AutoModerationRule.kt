package com.jessecorbett.diskord.api.automod

import com.jessecorbett.diskord.internal.CodeEnum
import com.jessecorbett.diskord.internal.CodeEnumSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class AutoModerationRule(
    @SerialName("id") val id: String,
    @SerialName("guild_id") val guildId: String,
    @SerialName("name") val name: String,
    @SerialName("creator_id") val creatorId: String,
    @SerialName("event_type") val eventType: AutoModerationEventType,
    @SerialName("trigger_type") val triggerType: AutoModerationTriggerType,
    @SerialName("trigger_metadata") val triggerMetadata: TriggerMetadata? = null,
    @SerialName("actions") val actions: List<AutoModerationAction>,
    @SerialName("enabled") val enabled: Boolean,
    @SerialName("exempt_roles") val exemptRoles: List<String> = emptyList(),
    @SerialName("exempt_channels") val exemptChannels: List<String> = emptyList()
)

@Serializable(with = AutoModerationEventTypeSerializer::class)
public enum class AutoModerationEventType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    MESSAGE_SEND(1),
    MEMBER_UPDATE(2)
}

public class AutoModerationEventTypeSerializer : CodeEnumSerializer<AutoModerationEventType>(
    AutoModerationEventType.UNKNOWN,
    AutoModerationEventType.entries.toTypedArray()
)

@Serializable(with = AutoModerationTriggerTypeSerializer::class)
public enum class AutoModerationTriggerType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    KEYWORD(1),
    SPAM(3),
    KEYWORD_PRESET(4),
    MENTION_SPAM(5),
    MEMBER_PROFILE(6)
}

public class AutoModerationTriggerTypeSerializer : CodeEnumSerializer<AutoModerationTriggerType>(
    AutoModerationTriggerType.UNKNOWN,
    AutoModerationTriggerType.entries.toTypedArray()
)

@Serializable(with = KeywordPresetTypeSerializer::class)
public enum class KeywordPresetType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    PROFANITY(1),
    SEXUAL_CONTENT(2),
    SLURS(3)
}

public class KeywordPresetTypeSerializer : CodeEnumSerializer<KeywordPresetType>(
    KeywordPresetType.UNKNOWN,
    KeywordPresetType.entries.toTypedArray()
)

@Serializable
public data class TriggerMetadata(
    @SerialName("keyword_filter") val keywordFilter: List<String>? = null,
    @SerialName("regex_patterns") val regexPatterns: List<String>? = null,
    @SerialName("presets") val presets: List<KeywordPresetType>? = null,
    @SerialName("allow_list") val allowList: List<String>? = null,
    @SerialName("mention_total_limit") val mentionTotalLimit: Int? = null,
    @SerialName("mention_raid_protection_enabled") val mentionRaidProtectionEnabled: Boolean? = null
)

@Serializable
public data class AutoModerationAction(
    @SerialName("type") val type: AutoModerationActionType,
    @SerialName("metadata") val metadata: ActionMetadata? = null
)

@Serializable(with = AutoModerationActionTypeSerializer::class)
public enum class AutoModerationActionType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    BLOCK_MESSAGE(1),
    SEND_ALERT_MESSAGE(2),
    TIMEOUT(3),
    BLOCK_MEMBER_INTERACTION(4)
}

public class AutoModerationActionTypeSerializer : CodeEnumSerializer<AutoModerationActionType>(
    AutoModerationActionType.UNKNOWN,
    AutoModerationActionType.entries.toTypedArray()
)

@Serializable
public data class ActionMetadata(
    @SerialName("channel_id") val channelId: String? = null,
    @SerialName("duration_seconds") val durationSeconds: Int? = null,
    @SerialName("custom_message") val customMessage: String? = null
)

@Serializable
public data class CreateAutoModerationRule(
    @SerialName("name") val name: String,
    @SerialName("event_type") val eventType: AutoModerationEventType,
    @SerialName("trigger_type") val triggerType: AutoModerationTriggerType,
    @SerialName("trigger_metadata") val triggerMetadata: TriggerMetadata? = null,
    @SerialName("actions") val actions: List<AutoModerationAction>,
    @SerialName("enabled") val enabled: Boolean = false,
    @SerialName("exempt_roles") val exemptRoles: List<String>? = null,
    @SerialName("exempt_channels") val exemptChannels: List<String>? = null
)

@Serializable
public data class PatchAutoModerationRule(
    @SerialName("name") val name: String? = null,
    @SerialName("event_type") val eventType: AutoModerationEventType? = null,
    @SerialName("trigger_metadata") val triggerMetadata: TriggerMetadata? = null,
    @SerialName("actions") val actions: List<AutoModerationAction>? = null,
    @SerialName("enabled") val enabled: Boolean? = null,
    @SerialName("exempt_roles") val exemptRoles: List<String>? = null,
    @SerialName("exempt_channels") val exemptChannels: List<String>? = null
)
