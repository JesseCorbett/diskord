package com.jessecorbett.diskord.api.channel

import com.jessecorbett.diskord.api.common.ChannelType
import com.jessecorbett.diskord.api.common.MessageComponent
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class CreateThread(
    @SerialName("name") val name: String,
    @SerialName("auto_archive_duration") val autoArchiveDuration: Int? = null,
    @SerialName("rate_limit_per_user") val rateLimitPerUser: Int? = null
)

@Serializable
public data class CreateThreadWithType(
    @SerialName("name") val name: String,
    @SerialName("type") val type: ChannelType,
    @SerialName("auto_archive_duration") val autoArchiveDuration: Int? = null,
    @SerialName("invitable") val invitable: Boolean? = null,
    @SerialName("rate_limit_per_user") val rateLimitPerUser: Int? = null
)

@Serializable
public data class CreateForumMediaThread(
    @SerialName("name") val name: String,
    @SerialName("auto_archive_duration") val autoArchiveDuration: Int? = null,
    @SerialName("rate_limit_per_user") val rateLimitPerUser: Int? = null,
    @SerialName("message") val message: CreateForumThreadMessage,
    @SerialName("applied_tags") val appliedTags: List<String>? = null
)

@Serializable
public data class CreateForumThreadMessage(
    @SerialName("content") val content: String? = null,
    @SerialName("embeds") val embeds: List<Embed>? = null,
    @SerialName("allowed_mentions") val allowedMentions: AllowedMentions? = null,
    @SerialName("components") val components: List<MessageComponent>? = null,
    @SerialName("sticker_ids") val stickerIds: List<String>? = null,
    @SerialName("attachments") val attachments: List<AttachmentRequest>? = null,
    @SerialName("flags") val flags: Int? = null
)
