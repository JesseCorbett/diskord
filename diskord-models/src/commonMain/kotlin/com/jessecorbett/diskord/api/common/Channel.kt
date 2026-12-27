package com.jessecorbett.diskord.api.common

import com.jessecorbett.diskord.api.gateway.events.PresenceUpdate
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
public sealed class Channel {
    public abstract val id: String
}

public interface NamedChannel {
    public val name: String
}

public interface TextChannel {
    public val lastMessageId: String?
    public val lastPinTime: String?
}

public interface GuildChannel : NamedChannel {
    public val guildId: String?
    public val position: Int
    public val nsfw: Boolean?
    public val permissionOverwrites: List<Overwrite>
}

public interface GuildText : GuildChannel, TextChannel {
    public val topic: String?
    public val rateLimitPerUser: Int?
    public val parentId: String?
}

public interface Thread : NamedChannel, TextChannel {
    public val guildId: String?
    public val rateLimitPerUser: Int?
    public val ownerId: String?
    public val parentId: String?
    public val messageCount: Int
    public val memberCount: Int
    public val metadata: ThreadMetadata?
    public val member: ThreadMember?
    public val totalMessageSent: Int?
    public val appliedTags: List<String>
    public val flags: Int?
    public val newlyCreated: Boolean?
    public val message: Message?
}

@Serializable
public sealed class GuildThread : Channel(), Thread {
    abstract override val id: String
    abstract override val name: String
    abstract override val lastMessageId: String?
    abstract override val lastPinTime: String?
    abstract override val guildId: String?
    abstract override val rateLimitPerUser: Int?
    abstract override val ownerId: String?
    abstract override val parentId: String?
    abstract override val messageCount: Int
    abstract override val memberCount: Int
    abstract override val metadata: ThreadMetadata?
    abstract override val member: ThreadMember?
    abstract override val totalMessageSent: Int?
    abstract override val appliedTags: List<String>
    abstract override val flags: Int?
    abstract override val newlyCreated: Boolean?
    abstract override val message: Message?
}

public interface DM : TextChannel {
    public val recipients: List<User>
    public val ownerId: String?
}

@Serializable
@SerialName("0")
public data class GuildTextChannel(
    @SerialName("id") override val id: String,
    @SerialName("guild_id") override val guildId: String? = null,
    @SerialName("position") override val position: Int = 0,
    @SerialName("permission_overwrites") override val permissionOverwrites: List<Overwrite> = emptyList(),
    @SerialName("name") override val name: String,
    @SerialName("topic") override val topic: String? = null,
    @SerialName("nsfw") override val nsfw: Boolean? = null,
    @SerialName("last_message_id") override val lastMessageId: String? = null,
    @SerialName("rate_limit_per_user") override val rateLimitPerUser: Int? = null,
    @SerialName("parent_id") override val parentId: String? = null,
    @SerialName("last_pin_timestamp") override val lastPinTime: String? = null,
    @SerialName("default_auto_archive_duration") val defaultAutoArchiveDuration: Int? = null,
    @SerialName("default_thread_rate_limit_per_user") val defaultThreadRateLimitPerUser: Int? = null,
    @SerialName("flags") val flags: Int? = null,
    @SerialName("permissions") val permissions: String? = null,
    @SerialName("app_permissions") val appPermissions: String? = null
) : Channel(), GuildText

@Serializable
@SerialName("1")
public data class DMChannel(
    @SerialName("id") override val id: String,
    @SerialName("last_message_id") override val lastMessageId: String? = null,
    @SerialName("recipients") override val recipients: List<User> = emptyList(),
    @SerialName("owner_id") override val ownerId: String? = null,
    @SerialName("last_pin_timestamp") override val lastPinTime: String? = null,
    @SerialName("flags") val flags: Int? = null,
    @SerialName("permissions") val permissions: String? = null,
    @SerialName("app_permissions") val appPermissions: String? = null
) : Channel(), DM

@Serializable
@SerialName("2")
public data class GuildVoiceChannel(
    @SerialName("id") override val id: String,
    @SerialName("guild_id") override val guildId: String? = null,
    @SerialName("position") override val position: Int = 0,
    @SerialName("permission_overwrites") override val permissionOverwrites: List<Overwrite> = emptyList(),
    @SerialName("name") override val name: String,
    @SerialName("bitrate") val bitrate: Int = 0,
    @SerialName("user_limit") val userLimit: Int = 0,
    @SerialName("parent_id") val parentId: String? = null,
    @SerialName("nsfw") override val nsfw: Boolean? = null,
    @SerialName("rtc_region") val rtcRegion: String? = null,
    @SerialName("video_quality_mode") val videoQualityMode: VideoQualityMode? = null,
    @SerialName("rate_limit_per_user") val rateLimitPerUser: Int? = null,
    @SerialName("last_message_id") val lastMessageId: String? = null,
    @SerialName("last_pin_timestamp") val lastPinTime: String? = null,
    @SerialName("flags") val flags: Int? = null,
    @SerialName("permissions") val permissions: String? = null,
    @SerialName("app_permissions") val appPermissions: String? = null
) : Channel(), GuildChannel

@Serializable
@SerialName("3")
public data class GroupDMChannel(
    @SerialName("id") override val id: String,
    @SerialName("name") val name: String? = null,
    @SerialName("last_message_id") override val lastMessageId: String? = null,
    @SerialName("recipients") override val recipients: List<User> = emptyList(),
    @SerialName("icon") val iconHash: String? = null,
    @SerialName("owner_id") override val ownerId: String? = null,
    @SerialName("application_id") val applicationId: String? = null,
    @SerialName("managed") val managed: Boolean? = null,
    @SerialName("last_pin_timestamp") override val lastPinTime: String? = null,
    @SerialName("flags") val flags: Int? = null,
    @SerialName("permissions") val permissions: String? = null,
    @SerialName("app_permissions") val appPermissions: String? = null
) : Channel(), DM

@Serializable
@SerialName("4")
public data class GuildCategory(
    @SerialName("id") override val id: String,
    @SerialName("guild_id") override val guildId: String? = null,
    @SerialName("position") override val position: Int = 0,
    @SerialName("permission_overwrites") override val permissionOverwrites: List<Overwrite> = emptyList(),
    @SerialName("name") override val name: String,
    @SerialName("nsfw") override val nsfw: Boolean? = null,
    @SerialName("flags") val flags: Int? = null,
    @SerialName("permissions") val permissions: String? = null,
    @SerialName("app_permissions") val appPermissions: String? = null
) : Channel(), GuildChannel

@Serializable
@SerialName("5")
public data class GuildNewsChannel(
    @SerialName("id") override val id: String,
    @SerialName("guild_id") override val guildId: String? = null,
    @SerialName("position") override val position: Int = 0,
    @SerialName("permission_overwrites") override val permissionOverwrites: List<Overwrite> = emptyList(),
    @SerialName("name") override val name: String,
    @SerialName("topic") override val topic: String? = null,
    @SerialName("nsfw") override val nsfw: Boolean? = null,
    @SerialName("last_message_id") override val lastMessageId: String? = null,
    @SerialName("rate_limit_per_user") override val rateLimitPerUser: Int? = null,
    @SerialName("parent_id") override val parentId: String? = null,
    @SerialName("last_pin_timestamp") override val lastPinTime: String? = null,
    @SerialName("default_auto_archive_duration") val defaultAutoArchiveDuration: Int? = null,
    @SerialName("default_thread_rate_limit_per_user") val defaultThreadRateLimitPerUser: Int? = null,
    @SerialName("flags") val flags: Int? = null,
    @SerialName("permissions") val permissions: String? = null,
    @SerialName("app_permissions") val appPermissions: String? = null
) : Channel(), GuildText

@Serializable
@SerialName("6")
public data class GuildStoreChannel(
    @SerialName("id") override val id: String,
    @SerialName("guild_id") override val guildId: String? = null,
    @SerialName("position") override val position: Int = 0,
    @SerialName("permission_overwrites") override val permissionOverwrites: List<Overwrite> = emptyList(),
    @SerialName("name") override val name: String,
    @SerialName("nsfw") override val nsfw: Boolean? = null,
    @SerialName("parent_id") val parentId: String? = null,
    @SerialName("flags") val flags: Int? = null
) : Channel(), GuildChannel

@Serializable
@SerialName("7")
public data class PartialChannel(
    @SerialName("id") override val id: String,
    @SerialName("name") val name: String? = null,
    @SerialName("type") val type: Int,
    @SerialName("permission_overwrites") val permissionOverwrites: List<Overwrite> = emptyList(),
    @SerialName("permissions") val permissions: String? = null,
    @SerialName("app_permissions") val appPermissions: String? = null,
    @SerialName("last_message_id") val lastMessageId: String? = null,
    @SerialName("last_pin_timestamp") val lastPinTime: String? = null,
    @SerialName("nsfw") val nsfw: Boolean? = null,
    @SerialName("parent_id") val parentId: String? = null,
    @SerialName("guild_id") val guildId: String? = null,
    @SerialName("flags") val flags: Int? = null,
    @SerialName("rate_limit_per_user") val rateLimitPerUser: Int? = null,
    @SerialName("topic") val topic: String? = null,
    @SerialName("position") val position: Int? = null,
    @SerialName("thread_metadata") val threadMetadata: ThreadMetadata? = null
) : Channel()

@Serializable
@SerialName("10")
public data class GuildNewsThread(
    @SerialName("id") override val id: String,
    @SerialName("name") override val name: String,
    @SerialName("last_message_id") override val lastMessageId: String? = null,
    @SerialName("last_pin_timestamp") override val lastPinTime: String? = null,
    @SerialName("guild_id") override val guildId: String? = null,
    @SerialName("rate_limit_per_user") override val rateLimitPerUser: Int? = null,
    @SerialName("owner_id") override val ownerId: String? = null,
    @SerialName("parent_id") override val parentId: String? = null,
    @SerialName("message_count") override val messageCount: Int = 0,
    @SerialName("member_count") override val memberCount: Int = 0,
    @SerialName("thread_metadata") override val metadata: ThreadMetadata? = null,
    @SerialName("member") override val member: ThreadMember? = null,
    @SerialName("total_message_sent") override val totalMessageSent: Int? = null,
    @SerialName("applied_tags") override val appliedTags: List<String> = emptyList(),
    @SerialName("flags") override val flags: Int? = null,
    @SerialName("newly_created") override val newlyCreated: Boolean? = null,
    @SerialName("message") override val message: Message? = null,
    @SerialName("permissions") val permissions: String? = null,
    @SerialName("app_permissions") val appPermissions: String? = null
) : GuildThread()

@Serializable
@SerialName("11")
public data class GuildPublicThread(
    @SerialName("id") override val id: String,
    @SerialName("name") override val name: String,
    @SerialName("last_message_id") override val lastMessageId: String? = null,
    @SerialName("last_pin_timestamp") override val lastPinTime: String? = null,
    @SerialName("guild_id") override val guildId: String? = null,
    @SerialName("rate_limit_per_user") override val rateLimitPerUser: Int? = null,
    @SerialName("owner_id") override val ownerId: String? = null,
    @SerialName("parent_id") override val parentId: String? = null,
    @SerialName("message_count") override val messageCount: Int = 0,
    @SerialName("member_count") override val memberCount: Int = 0,
    @SerialName("thread_metadata") override val metadata: ThreadMetadata? = null,
    @SerialName("member") override val member: ThreadMember? = null,
    @SerialName("total_message_sent") override val totalMessageSent: Int? = null,
    @SerialName("applied_tags") override val appliedTags: List<String> = emptyList(),
    @SerialName("flags") override val flags: Int? = null,
    @SerialName("newly_created") override val newlyCreated: Boolean? = null,
    @SerialName("message") override val message: Message? = null,
    @SerialName("permissions") val permissions: String? = null,
    @SerialName("app_permissions") val appPermissions: String? = null
) : GuildThread()

@Serializable
@SerialName("12")
public data class GuildPrivateThread(
    @SerialName("id") override val id: String,
    @SerialName("name") override val name: String,
    @SerialName("last_message_id") override val lastMessageId: String? = null,
    @SerialName("last_pin_timestamp") override val lastPinTime: String? = null,
    @SerialName("guild_id") override val guildId: String? = null,
    @SerialName("rate_limit_per_user") override val rateLimitPerUser: Int? = null,
    @SerialName("owner_id") override val ownerId: String? = null,
    @SerialName("parent_id") override val parentId: String? = null,
    @SerialName("message_count") override val messageCount: Int = 0,
    @SerialName("member_count") override val memberCount: Int = 0,
    @SerialName("thread_metadata") override val metadata: ThreadMetadata? = null,
    @SerialName("member") override val member: ThreadMember? = null,
    @SerialName("total_message_sent") override val totalMessageSent: Int? = null,
    @SerialName("applied_tags") override val appliedTags: List<String> = emptyList(),
    @SerialName("flags") override val flags: Int? = null,
    @SerialName("newly_created") override val newlyCreated: Boolean? = null,
    @SerialName("message") override val message: Message? = null,
    @SerialName("permissions") val permissions: String? = null,
    @SerialName("app_permissions") val appPermissions: String? = null
) : GuildThread()

@Serializable
@SerialName("13")
public data class GuildStageVoice(
    @SerialName("id") override val id: String,
    @SerialName("name") override val name: String,
    @SerialName("guild_id") override val guildId: String? = null,
    @SerialName("position") override val position: Int = 0,
    @SerialName("nsfw") override val nsfw: Boolean? = null,
    @SerialName("permission_overwrites") override val permissionOverwrites: List<Overwrite> = emptyList(),
    @SerialName("bitrate") val bitrate: Int? = null,
    @SerialName("user_limit") val userLimit: Int? = null,
    @SerialName("rate_limit_per_user") val rateLimitPerUser: Int? = null,
    @SerialName("last_message_id") val lastMessageId: String? = null,
    @SerialName("topic") val topic: String? = null,
    @SerialName("parent_id") val parentId: String? = null,
    @SerialName("rtc_region") val rtcRegion: String? = null,
    @SerialName("video_quality_mode") val videoQualityMode: VideoQualityMode? = null,
    @SerialName("flags") val flags: Int? = null,
    @SerialName("permissions") val permissions: String? = null,
    @SerialName("app_permissions") val appPermissions: String? = null
) : Channel(), GuildChannel

@Serializable
@SerialName("14")
public data class GuildDirectory(
    @SerialName("id") override val id: String,
    @SerialName("name") override val name: String,
    @SerialName("guild_id") override val guildId: String? = null,
    @SerialName("position") override val position: Int = 0,
    @SerialName("nsfw") override val nsfw: Boolean? = null,
    @SerialName("permission_overwrites") override val permissionOverwrites: List<Overwrite> = emptyList(),
    @SerialName("flags") val flags: Int? = null,
    @SerialName("permissions") val permissions: String? = null,
    @SerialName("app_permissions") val appPermissions: String? = null
) : Channel(), GuildChannel

@Serializable
public data class DefaultReaction(
    @SerialName("emoji_id") val emojiId: String? = null,
    @SerialName("emoji_name") val emojiName: String? = null
)

@Serializable
public data class ForumTag(
    @SerialName("id") val id: String? = null,
    @SerialName("name") val name: String,
    @SerialName("moderated") val moderated: Boolean = false,
    @SerialName("emoji_id") val emojiId: String? = null,
    @SerialName("emoji_name") val emojiName: String? = null
)

@Serializable
@SerialName("15")
public data class GuildForum(
    @SerialName("id") override val id: String,
    @SerialName("guild_id") override val guildId: String? = null,
    @SerialName("position") override val position: Int = 0,
    @SerialName("permission_overwrites") override val permissionOverwrites: List<Overwrite> = emptyList(),
    @SerialName("name") override val name: String,
    @SerialName("topic") override val topic: String? = null,
    @SerialName("nsfw") override val nsfw: Boolean? = null,
    @SerialName("last_message_id") override val lastMessageId: String? = null,
    @SerialName("rate_limit_per_user") override val rateLimitPerUser: Int? = null,
    @SerialName("parent_id") override val parentId: String? = null,
    @SerialName("last_pin_timestamp") override val lastPinTime: String? = null,
    @SerialName("available_tags") val availableTags: List<ForumTag> = emptyList(),
    @SerialName("default_reaction_emoji") val defaultReactionEmoji: DefaultReaction? = null,
    @SerialName("default_thread_rate_limit_per_user") val defaultThreadRateLimitPerUser: Int? = null,
    @SerialName("default_sort_order") val defaultSortOrder: Int? = null,
    @SerialName("default_forum_layout") val defaultForumLayout: Int? = null,
    @SerialName("default_auto_archive_duration") val defaultAutoArchiveDuration: Int? = null,
    @SerialName("flags") val flags: Int? = null,
    @SerialName("permissions") val permissions: String? = null,
    @SerialName("app_permissions") val appPermissions: String? = null
) : Channel(), GuildText

@Serializable
@SerialName("16")
public data class GuildMediaChannel(
    @SerialName("id") override val id: String,
    @SerialName("guild_id") override val guildId: String? = null,
    @SerialName("position") override val position: Int = 0,
    @SerialName("permission_overwrites") override val permissionOverwrites: List<Overwrite> = emptyList(),
    @SerialName("name") override val name: String,
    @SerialName("topic") override val topic: String? = null,
    @SerialName("nsfw") override val nsfw: Boolean? = null,
    @SerialName("last_message_id") override val lastMessageId: String? = null,
    @SerialName("rate_limit_per_user") override val rateLimitPerUser: Int? = null,
    @SerialName("parent_id") override val parentId: String? = null,
    @SerialName("last_pin_timestamp") override val lastPinTime: String? = null,
    @SerialName("available_tags") val availableTags: List<ForumTag> = emptyList(),
    @SerialName("default_reaction_emoji") val defaultReactionEmoji: DefaultReaction? = null,
    @SerialName("default_thread_rate_limit_per_user") val defaultThreadRateLimitPerUser: Int? = null,
    @SerialName("default_sort_order") val defaultSortOrder: Int? = null,
    @SerialName("default_auto_archive_duration") val defaultAutoArchiveDuration: Int? = null,
    @SerialName("flags") val flags: Int? = null,
    @SerialName("permissions") val permissions: String? = null,
    @SerialName("app_permissions") val appPermissions: String? = null
) : Channel(), GuildText

@Serializable
@SerialName("unknown")
public data class UnknownChannel(
    @SerialName("id") override val id: String = "",
    @SerialName("name") val name: String? = null,
    @SerialName("guild_id") val guildId: String? = null,
    @SerialName("flags") val flags: Int? = null
) : Channel()

@Serializable(with = ChannelTypeSerializer::class)
public enum class ChannelType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    GUILD_TEXT(0),
    DM(1),
    GUILD_VOICE(2),
    GROUP_DM(3),
    GUILD_CATEGORY(4),
    GUILD_NEWS(5),
    GUILD_STORE(6),
    GUILD_NEWS_THREAD(10),
    GUILD_PUBLIC_THREAD(11),
    GUILD_PRIVATE_THREAD(12),
    GUILD_STAGE_VOICE(13),
    GUILD_DIRECTORY(14),
    GUILD_FORUM(15),
    GUILD_MEDIA(16)
}

public class ChannelTypeSerializer : CodeEnumSerializer<ChannelType>(ChannelType.UNKNOWN, ChannelType.entries.toTypedArray())

/**
 * Determine if the channel type represents a thread.
 *
 * @return if the channel is a thread
 */
public val ChannelType.isThread: Boolean
    get() = this == ChannelType.GUILD_PUBLIC_THREAD
            || this == ChannelType.GUILD_PRIVATE_THREAD
            || this == ChannelType.GUILD_NEWS_THREAD

public enum class ChannelFlag(public val mask: Int) {
    PINNED(1 shl 1),
    REQUIRE_TAG(1 shl 4),
    HIDE_MEDIA_DOWNLOAD_OPTIONS(1 shl 15),
    CHANNEL_OBFUSCATED(1 shl 17),
    IS_SPOILER_CHANNEL(1 shl 21)
}

@Serializable(with = ChannelFlagsSerializer::class)
public data class ChannelFlags(val value: Int) {
    public operator fun contains(flag: ChannelFlag): Boolean = (value and flag.mask) == flag.mask
    public operator fun contains(flags: ChannelFlags): Boolean = (value and flags.value) == flags.value
    public operator fun plus(flags: Int): ChannelFlags = ChannelFlags(value or flags)
    public operator fun plus(flags: ChannelFlags): ChannelFlags = plus(flags.value)
    public operator fun plus(flag: ChannelFlag): ChannelFlags = plus(flag.mask)
    public operator fun plus(flags: Collection<ChannelFlag>): ChannelFlags =
        ChannelFlags(flags.fold(value) { acc, flag -> acc or flag.mask })
    public operator fun minus(flags: Int): ChannelFlags = ChannelFlags(value and flags.inv())
    public operator fun minus(flags: ChannelFlags): ChannelFlags = minus(flags.value)
    public operator fun minus(flag: ChannelFlag): ChannelFlags = minus(flag.mask)
    public operator fun minus(flags: Collection<ChannelFlag>): ChannelFlags =
        ChannelFlags(flags.fold(value) { acc, flag -> acc and flag.mask.inv() })

    public companion object {
        public val NONE: ChannelFlags = ChannelFlags(0)
        public val ALL: ChannelFlags = of(*ChannelFlag.entries.toTypedArray())
        public fun of(vararg flags: ChannelFlag): ChannelFlags =
            ChannelFlags(flags.fold(0) { acc, flag -> acc or flag.mask })
    }
}

public object ChannelFlagsSerializer : KSerializer<ChannelFlags> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("ChannelFlags", PrimitiveKind.INT)
    override fun deserialize(decoder: Decoder): ChannelFlags = ChannelFlags(decoder.decodeInt())
    override fun serialize(encoder: Encoder, value: ChannelFlags): Unit = encoder.encodeInt(value.value)
}

@Serializable(with = SortOrderTypeSerializer::class)
public enum class SortOrderType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    LATEST_ACTIVITY(0),
    CREATION_DATE(1)
}

public class SortOrderTypeSerializer : CodeEnumSerializer<SortOrderType>(SortOrderType.UNKNOWN, SortOrderType.entries.toTypedArray())

@Serializable(with = ForumLayoutTypeSerializer::class)
public enum class ForumLayoutType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    NOT_SET(0),
    LIST_VIEW(1),
    GALLERY_VIEW(2)
}

public class ForumLayoutTypeSerializer : CodeEnumSerializer<ForumLayoutType>(ForumLayoutType.UNKNOWN, ForumLayoutType.entries.toTypedArray())

@Serializable(with = VideoQualityModeSerializer::class)
public enum class VideoQualityMode(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    AUTO(1),
    FULL(2)
}

public class VideoQualityModeSerializer : CodeEnumSerializer<VideoQualityMode>(VideoQualityMode.UNKNOWN, VideoQualityMode.entries.toTypedArray())

@Serializable
public data class Overwrite(
    @SerialName("id") val id: String,
    @SerialName("type") val type: OverwriteType,
    @SerialName("allow") val allowed: Permissions = Permissions.NONE,
    @SerialName("deny") val denied: Permissions = Permissions.NONE
)

@Serializable(with = OverwriteTypeSerializer::class)
public enum class OverwriteType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    ROLE(0),
    MEMBER(1)
}

public class OverwriteTypeSerializer : KSerializer<OverwriteType> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor(OverwriteType::class.simpleName!!, PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): OverwriteType {
        val value = decoder.decodeString()
        return if (value == "role") {
            OverwriteType.ROLE
        } else if (value == "member") {
            OverwriteType.MEMBER
        } else {
            OverwriteType.entries.find { it.code.toString() == value }
        } ?: OverwriteType.UNKNOWN
    }

    override fun serialize(encoder: Encoder, value: OverwriteType) {
        encoder.encodeInt(value.code)
    }
}

@Serializable
public data class ThreadMetadata(
    @SerialName("archived") val archived: Boolean,
    @SerialName("auto_archive_duration") val autoArchiveDuration: Int,
    @SerialName("archive_timestamp") val archiveTimestamp: String,
    @SerialName("locked") val locked: Boolean? = null,
    @SerialName("invitable") val invitable: Boolean? = null,
    @SerialName("create_timestamp") val createTimestamp: String? = null
)

@Serializable
public data class ThreadMember(
    @SerialName("id") val id: String? = null,
    @SerialName("user_id") val userId: String? = null,
    @SerialName("join_timestamp") val joinTimestamp: String? = null,
    @SerialName("flags") val flags: Int = 0,
    @SerialName("member") val member: GuildMember? = null,
    @SerialName("guild_id") val guildId: String? = null,
    @SerialName("presence") val presence: PresenceUpdate? = null
)

@Serializable
public data class FollowedChannel(
    @SerialName("channel_id") val channelId: String,
    @SerialName("webhook_id") val webhookId: String
)

@Serializable
public data class FollowChannel(
    @SerialName("webhook_channel_id") val webhookChannelId: String
)

@Serializable
public data class VoiceChannelStatus(
    @SerialName("status") val status: String?
)
