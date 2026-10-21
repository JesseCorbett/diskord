package com.jessecorbett.diskord.api.stage

import com.jessecorbett.diskord.internal.CodeEnum
import com.jessecorbett.diskord.internal.CodeEnumSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class StageInstance(
    @SerialName("id") val id: String,
    @SerialName("guild_id") val guildId: String,
    @SerialName("channel_id") val channelId: String,
    @SerialName("topic") val topic: String,
    @SerialName("privacy_level") val privacyLevel: StagePrivacyLevel,
    @Deprecated("Stage discovery has been deprecated by Discord.")
    @SerialName("discoverable_disabled") val discoverableDisabled: Boolean = false,
    @SerialName("guild_scheduled_event_id") val guildScheduledEventId: String? = null
)

@Serializable(with = StagePrivacyLevelSerializer::class)
public enum class StagePrivacyLevel(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    @Deprecated("Public stage instances have been deprecated by Discord.")
    PUBLIC(1),
    GUILD_ONLY(2)
}

public class StagePrivacyLevelSerializer : CodeEnumSerializer<StagePrivacyLevel>(
    StagePrivacyLevel.UNKNOWN,
    StagePrivacyLevel.entries.toTypedArray()
)

@Serializable
public data class CreateStageInstance(
    @SerialName("channel_id") val channelId: String,
    @SerialName("topic") val topic: String,
    @SerialName("privacy_level") val privacyLevel: StagePrivacyLevel = StagePrivacyLevel.GUILD_ONLY,
    @SerialName("send_start_notification") val sendStartNotification: Boolean = false,
    @SerialName("guild_scheduled_event_id") val guildScheduledEventId: String? = null
)

@Serializable
public data class PatchStageInstance(
    @SerialName("topic") val topic: String? = null,
    @SerialName("privacy_level") val privacyLevel: StagePrivacyLevel? = null
)
