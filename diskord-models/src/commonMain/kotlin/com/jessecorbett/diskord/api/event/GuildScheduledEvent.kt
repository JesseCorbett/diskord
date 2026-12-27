package com.jessecorbett.diskord.api.event

import com.jessecorbett.diskord.api.common.GuildMember
import com.jessecorbett.diskord.api.common.User
import com.jessecorbett.diskord.internal.CodeEnum
import com.jessecorbett.diskord.internal.CodeEnumSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class GuildScheduledEvent(
    @SerialName("id") val id: String,
    @SerialName("guild_id") val guildId: String,
    @SerialName("channel_id") val channelId: String? = null,
    @SerialName("creator_id") val creatorId: String? = null,
    @SerialName("name") val name: String,
    @SerialName("description") val description: String? = null,
    @SerialName("scheduled_start_time") val scheduledStartTime: String,
    @SerialName("scheduled_end_time") val scheduledEndTime: String? = null,
    @SerialName("privacy_level") val privacyLevel: GuildScheduledEventPrivacyLevel,
    @SerialName("status") val status: GuildScheduledEventStatus,
    @SerialName("entity_type") val entityType: GuildScheduledEventEntityType,
    @SerialName("entity_id") val entityId: String? = null,
    @SerialName("entity_metadata") val entityMetadata: EntityMetadata? = null,
    @SerialName("creator") val creator: User? = null,
    @SerialName("user_count") val userCount: Int? = null,
    @SerialName("image") val imageHash: String? = null,
    @SerialName("recurrence_rule") val recurrenceRule: GuildScheduledEventRecurrenceRule? = null
)

@Serializable(with = GuildScheduledEventPrivacyLevelSerializer::class)
public enum class GuildScheduledEventPrivacyLevel(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    @Deprecated("Deprecated by Discord. Use GUILD_ONLY.")
    PUBLIC(1),
    GUILD_ONLY(2)
}

public class GuildScheduledEventPrivacyLevelSerializer : CodeEnumSerializer<GuildScheduledEventPrivacyLevel>(
    GuildScheduledEventPrivacyLevel.UNKNOWN,
    GuildScheduledEventPrivacyLevel.entries.toTypedArray()
)

@Serializable(with = GuildScheduledEventStatusSerializer::class)
public enum class GuildScheduledEventStatus(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    SCHEDULED(1),
    ACTIVE(2),
    COMPLETED(3),
    CANCELED(4)
}

public class GuildScheduledEventStatusSerializer : CodeEnumSerializer<GuildScheduledEventStatus>(
    GuildScheduledEventStatus.UNKNOWN,
    GuildScheduledEventStatus.entries.toTypedArray()
)

@Serializable(with = GuildScheduledEventEntityTypeSerializer::class)
public enum class GuildScheduledEventEntityType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    STAGE_INSTANCE(1),
    VOICE(2),
    EXTERNAL(3)
}

public class GuildScheduledEventEntityTypeSerializer : CodeEnumSerializer<GuildScheduledEventEntityType>(
    GuildScheduledEventEntityType.UNKNOWN,
    GuildScheduledEventEntityType.entries.toTypedArray()
)

@Serializable
public data class EntityMetadata(
    @SerialName("location") val location: String? = null
)

@Serializable
public data class GuildScheduledEventUser(
    @SerialName("guild_scheduled_event_id") val guildScheduledEventId: String,
    @SerialName("user") val user: User,
    @SerialName("member") val member: GuildMember? = null,
    @SerialName("guild_id") val guildId: String? = null
)

@Serializable
public data class CreateGuildScheduledEvent(
    @SerialName("channel_id") val channelId: String? = null,
    @SerialName("entity_metadata") val entityMetadata: EntityMetadata? = null,
    @SerialName("name") val name: String,
    @SerialName("privacy_level") val privacyLevel: GuildScheduledEventPrivacyLevel = GuildScheduledEventPrivacyLevel.GUILD_ONLY,
    @SerialName("scheduled_start_time") val scheduledStartTime: String,
    @SerialName("scheduled_end_time") val scheduledEndTime: String? = null,
    @SerialName("description") val description: String? = null,
    @SerialName("entity_type") val entityType: GuildScheduledEventEntityType,
    @SerialName("image") val image: String? = null,
    @SerialName("recurrence_rule") val recurrenceRule: GuildScheduledEventRecurrenceRule? = null
)

@Serializable
public data class PatchGuildScheduledEvent(
    @SerialName("channel_id") val channelId: String? = null,
    @SerialName("entity_metadata") val entityMetadata: EntityMetadata? = null,
    @SerialName("name") val name: String? = null,
    @SerialName("privacy_level") val privacyLevel: GuildScheduledEventPrivacyLevel? = null,
    @SerialName("scheduled_start_time") val scheduledStartTime: String? = null,
    @SerialName("scheduled_end_time") val scheduledEndTime: String? = null,
    @SerialName("description") val description: String? = null,
    @SerialName("entity_type") val entityType: GuildScheduledEventEntityType? = null,
    @SerialName("status") val status: GuildScheduledEventStatus? = null,
    @SerialName("image") val image: String? = null,
    @SerialName("recurrence_rule") val recurrenceRule: GuildScheduledEventRecurrenceRule? = null
)

@Serializable
public data class GuildScheduledEventRecurrenceRule(
    @SerialName("start") val start: String,
    @SerialName("end") val end: String? = null,
    @SerialName("frequency") val frequency: Int,
    @SerialName("interval") val interval: Int,
    @SerialName("by_weekday") val byWeekday: List<Int>? = null,
    @SerialName("by_n_weekday") val byNWeekday: List<GuildScheduledEventRecurrenceRuleNWeekday>? = null,
    @SerialName("by_month") val byMonth: List<Int>? = null,
    @SerialName("by_month_day") val byMonthDay: List<Int>? = null,
    @SerialName("by_year_day") val byYearDay: List<Int>? = null,
    @SerialName("count") val count: Int? = null
)

@Serializable
public data class GuildScheduledEventRecurrenceRuleNWeekday(
    @SerialName("n") val n: Int,
    @SerialName("day") val day: Int
)

@Serializable(with = RecurrenceRuleFrequencySerializer::class)
public enum class RecurrenceRuleFrequency(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    YEARLY(0),
    MONTHLY(1),
    WEEKLY(2),
    DAILY(3)
}

public class RecurrenceRuleFrequencySerializer : CodeEnumSerializer<RecurrenceRuleFrequency>(
    RecurrenceRuleFrequency.UNKNOWN,
    RecurrenceRuleFrequency.entries.toTypedArray()
)

@Serializable(with = RecurrenceRuleWeekdaySerializer::class)
public enum class RecurrenceRuleWeekday(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    MONDAY(0),
    TUESDAY(1),
    WEDNESDAY(2),
    THURSDAY(3),
    FRIDAY(4),
    SATURDAY(5),
    SUNDAY(6)
}

public class RecurrenceRuleWeekdaySerializer : CodeEnumSerializer<RecurrenceRuleWeekday>(
    RecurrenceRuleWeekday.UNKNOWN,
    RecurrenceRuleWeekday.entries.toTypedArray()
)

@Serializable(with = RecurrenceRuleMonthSerializer::class)
public enum class RecurrenceRuleMonth(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    JANUARY(1),
    FEBRUARY(2),
    MARCH(3),
    APRIL(4),
    MAY(5),
    JUNE(6),
    JULY(7),
    AUGUST(8),
    SEPTEMBER(9),
    OCTOBER(10),
    NOVEMBER(11),
    DECEMBER(12)
}

public class RecurrenceRuleMonthSerializer : CodeEnumSerializer<RecurrenceRuleMonth>(
    RecurrenceRuleMonth.UNKNOWN,
    RecurrenceRuleMonth.entries.toTypedArray()
)
