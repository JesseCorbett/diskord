package com.jessecorbett.diskord.api.guild

import com.jessecorbett.diskord.api.common.ChannelType
import com.jessecorbett.diskord.api.common.DefaultReaction
import com.jessecorbett.diskord.api.common.ForumTag
import com.jessecorbett.diskord.api.common.Overwrite
import com.jessecorbett.diskord.api.common.VideoQualityMode
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class CreateChannel(
    @SerialName("name") val name: String,
    @SerialName("type") val type: ChannelType? = null,
    @SerialName("topic") val topic: String? = null,
    @SerialName("bitrate") val bitrate: Int? = null,
    @SerialName("user_limit") val voiceChannelUserLimit: Int? = null, // Only set if a voice channel
    @SerialName("rate_limit_per_user") val timeBetweenUserMessages: Int? = null, // Does not apply to bots/users with manage permissions,
    @SerialName("position") val position: Int? = null,
    @SerialName("permission_overwrites") val overwrites: List<Overwrite>? = null,
    @SerialName("parent_id") val categoryId: String? = null,
    @SerialName("nsfw") val nsfw: Boolean? = null,
    @SerialName("rtc_region") val rtcRegion: String? = null,
    @SerialName("video_quality_mode") val videoQualityMode: VideoQualityMode? = null,
    @SerialName("default_auto_archive_duration") val defaultAutoArchiveDuration: Int? = null,
    @SerialName("default_reaction_emoji") val defaultReactionEmoji: DefaultReaction? = null,
    @SerialName("available_tags") val availableTags: List<ForumTag>? = null,
    @SerialName("default_sort_order") val defaultSortOrder: Int? = null,
    @SerialName("default_forum_layout") val defaultForumLayout: Int? = null,
    @SerialName("default_thread_rate_limit_per_user") val defaultThreadRateLimitPerUser: Int? = null,
    @SerialName("flags") val flags: Int? = null
)
