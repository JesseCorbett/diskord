package com.jessecorbett.diskord.api.common

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class Template(
    @SerialName("code") val code: String,
    @SerialName("name") val name: String,
    @SerialName("description") val description: String? = null,
    @SerialName("usage_count") val timesUsed: Int,
    @SerialName("creator_id") val creatorId: String,
    @SerialName("creator") val creator: User,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String,
    @SerialName("source_guild_id") val sourceGuildId: String,
    @SerialName("serialized_source_guild") val guildSnapshot: TemplateGuildSnapshot,
    @SerialName("is_dirty") val isNotSynchronized: Boolean? = null
)

@Serializable
public data class TemplateGuildSnapshot(
    @SerialName("name") val name: String,
    @SerialName("description") val description: String? = null,
    @SerialName("region") val region: String? = null,
    @SerialName("verification_level") val verificationLevel: VerificationLevel? = null,
    @SerialName("default_message_notifications") val defaultMessageNotifications: NotificationsLevel? = null,
    @SerialName("explicit_content_filter") val explicitContentFilter: ExplicitContentFilterLevel? = null,
    @SerialName("preferred_locale") val preferredLocale: String? = null,
    @SerialName("afk_timeout") val afkTimeout: Int? = null,
    @SerialName("roles") val roles: List<TemplateRoleSnapshot> = emptyList(),
    @SerialName("channels") val channels: List<TemplateChannelSnapshot> = emptyList(),
    @SerialName("afk_channel_id") val afkChannelId: String? = null,
    @SerialName("system_channel_id") val systemChannelId: String? = null,
    @SerialName("system_channel_flags") val systemChannelFlags: SystemChannelFlags? = null,
    @SerialName("icon_hash") val iconHash: String? = null
)

@Serializable
public data class TemplateRoleSnapshot(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("permissions") val permissions: Permissions,
    @SerialName("color") val color: Color = 0,
    @SerialName("hoist") val hoist: Boolean = false,
    @SerialName("mentionable") val mentionable: Boolean = false,
    @SerialName("icon") val icon: String? = null,
    @SerialName("unicode_emoji") val unicodeEmoji: String? = null
)

@Serializable
public data class TemplateChannelSnapshot(
    @SerialName("id") val id: String,
    @SerialName("type") val type: ChannelType,
    @SerialName("name") val name: String,
    @SerialName("position") val position: Int? = null,
    @SerialName("topic") val topic: String? = null,
    @SerialName("bitrate") val bitrate: Int? = null,
    @SerialName("user_limit") val userLimit: Int? = null,
    @SerialName("nsfw") val nsfw: Boolean? = null,
    @SerialName("rate_limit_per_user") val rateLimitPerUser: Int? = null,
    @SerialName("parent_id") val parentId: String? = null,
    @SerialName("permission_overwrites") val permissionOverwrites: List<Overwrite> = emptyList(),
    @SerialName("default_auto_archive_duration") val defaultAutoArchiveDuration: Int? = null,
    @SerialName("default_thread_rate_limit_per_user") val defaultThreadRateLimitPerUser: Int? = null,
    @SerialName("available_tags") val availableTags: List<ForumTag> = emptyList(),
    @SerialName("default_reaction_emoji") val defaultReactionEmoji: DefaultReaction? = null,
    @SerialName("default_sort_order") val defaultSortOrder: Int? = null,
    @SerialName("default_forum_layout") val defaultForumLayout: Int? = null
)
