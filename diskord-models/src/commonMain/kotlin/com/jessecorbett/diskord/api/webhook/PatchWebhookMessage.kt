package com.jessecorbett.diskord.api.webhook

import com.jessecorbett.diskord.api.channel.AllowedMentions
import com.jessecorbett.diskord.api.channel.AttachmentRequest
import com.jessecorbett.diskord.api.channel.CreatePoll
import com.jessecorbett.diskord.api.channel.Embed
import com.jessecorbett.diskord.api.common.MessageComponent
import com.jessecorbett.diskord.api.interaction.callback.InteractionCommandCallbackDataFlags
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class PatchWebhookMessage(
    @SerialName("content") val content: String? = null,
    @SerialName("embeds") val embeds: List<Embed>? = null,
    @Deprecated("Use WebhookClient.updateWebhookMessage with FileData attachments instead.")
    @SerialName("file") val fileContent: List<Byte>? = null,
    @Deprecated("Use WebhookClient.updateWebhookMessage with FileData attachments instead.")
    @SerialName("payload_json") val fileUploadEmbed: String? = null,
    @SerialName("allowed_mentions") val allowedMentions: AllowedMentions? = null,
    @SerialName("attachments") val attachments: List<AttachmentRequest>? = null,
    @SerialName("components") val components: List<MessageComponent>? = null,
    @SerialName("flags") val flags: InteractionCommandCallbackDataFlags? = null,
    @SerialName("poll") val poll: CreatePoll? = null
)
