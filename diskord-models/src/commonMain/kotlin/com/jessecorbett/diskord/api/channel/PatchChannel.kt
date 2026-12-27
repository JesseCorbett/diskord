package com.jessecorbett.diskord.api.channel

import com.jessecorbett.diskord.api.common.ChannelType
import com.jessecorbett.diskord.api.common.DefaultReaction
import com.jessecorbett.diskord.api.common.ForumTag
import com.jessecorbett.diskord.api.common.Overwrite
import com.jessecorbett.diskord.api.common.VideoQualityMode
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Unified channel/thread/group-DM patch payload (`PATCH /channels/{channel.id}`).
 * Serialized with `omitNulls = true` so only explicitly provided fields are sent.
 */
@Serializable
public data class PatchChannel(
    @SerialName("name") val name: String? = null,
    @SerialName("icon") val icon: String? = null,
    @SerialName("type") val type: ChannelType? = null,
    @SerialName("position") val position: Int? = null,
    @SerialName("topic") val topic: String? = null,
    @SerialName("nsfw") val nsfw: Boolean? = null,
    @SerialName("rate_limit_per_user") val rateLimitPerUser: Int? = null,
    @SerialName("bitrate") val bitrate: Int? = null,
    @SerialName("user_limit") val userLimit: Int? = null,
    @SerialName("permission_overwrites") val permissionOverwrites: List<Overwrite>? = null,
    @SerialName("parent_id") val parentId: String? = null,
    @SerialName("rtc_region") val rtcRegion: String? = null,
    @SerialName("video_quality_mode") val videoQualityMode: VideoQualityMode? = null,
    @SerialName("default_auto_archive_duration") val defaultAutoArchiveDuration: Int? = null,
    @SerialName("flags") val flags: Int? = null,
    @SerialName("available_tags") val availableTags: List<ForumTag>? = null,
    @SerialName("default_reaction_emoji") val defaultReactionEmoji: DefaultReaction? = null,
    @SerialName("default_thread_rate_limit_per_user") val defaultThreadRateLimitPerUser: Int? = null,
    @SerialName("default_sort_order") val defaultSortOrder: Int? = null,
    @SerialName("default_forum_layout") val defaultForumLayout: Int? = null,
    @SerialName("archived") val archived: Boolean? = null,
    @SerialName("auto_archive_duration") val autoArchiveDuration: Int? = null,
    @SerialName("locked") val locked: Boolean? = null,
    @SerialName("invitable") val invitable: Boolean? = null,
    @SerialName("applied_tags") val appliedTags: List<String>? = null
)

@Serializable
public data class PatchChannelName(@SerialName("name") val name: String)

@Serializable
public data class PatchChannelType(@SerialName("type") val type: ChannelType)

@Serializable
public data class PatchChannelPosition(@SerialName("position") val position: Int?)

@Serializable
public data class PatchChannelTopic(@SerialName("topic") val topic: String?)

@Serializable
public data class PatchChannelNSFW(@SerialName("nsfw") val isNSFW: Boolean?)

@Serializable
public data class PatchChannelUserRateLimit(@SerialName("rate_limit_per_user") val rateLimit: Int?)

@Serializable
public data class PatchChannelBitrate(@SerialName("bitrate") val bitrate: Int?)

@Serializable
public data class PatchChannelUserLimit(@SerialName("user_limit") val userLimit: Int?)

@Serializable
public data class PatchChannelOverwrites(@SerialName("permission_overwrites") val overwrites: List<Overwrite>?)

@Serializable
public data class PatchChannelParent(@SerialName("parent_id") val parentId: String?)

@Serializable
public data class PatchRtcRegion(@SerialName("rtc_region") val regionId: String?)

@Serializable
public data class PatchVideoQualityMode(@SerialName("video_quality_mode") val videoQualityMode: VideoQualityMode?)

@Serializable
public data class PatchDefaultAutoArchiveDuration(@SerialName("default_auto_archive_duration") val defaultAutoArchiveDuration: Int?)
