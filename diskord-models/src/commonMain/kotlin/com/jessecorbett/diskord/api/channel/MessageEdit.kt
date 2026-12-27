package com.jessecorbett.diskord.api.channel

import com.jessecorbett.diskord.api.common.MessageComponent
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class MessageEdit(
    @SerialName("content") val content: String? = null,
    @SerialName("embeds") val embeds: List<Embed>? = null,
    @SerialName("flags") val flags: Int? = null,
    @SerialName("allowed_mentions") val allowedMentions: AllowedMentions? = null,
    @SerialName("components") val components: List<MessageComponent>? = null,
    @SerialName("attachments") val attachments: List<AttachmentRequest>? = null
)
