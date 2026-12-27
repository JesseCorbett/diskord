package com.jessecorbett.diskord.api.channel

import com.jessecorbett.diskord.api.common.Color
import com.jessecorbett.diskord.api.common.MessageComponent
import com.jessecorbett.diskord.api.common.MessageReference
import com.jessecorbett.diskord.api.common.PollMedia
import com.jessecorbett.diskord.api.common.SharedClientTheme
import com.jessecorbett.diskord.api.common.User
import kotlinx.io.Source
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@Serializable
public data class AttachmentRequest(
    @SerialName("id") val id: String,
    @SerialName("filename") val filename: String? = null,
    @SerialName("description") val description: String? = null,
    @SerialName("title") val title: String? = null,
    @SerialName("duration_secs") val durationSecs: Double? = null,
    @SerialName("waveform") val waveform: String? = null,
    @SerialName("is_spoiler") val isSpoiler: Boolean? = null
)

@Serializable
public data class CreateMessage(
    @SerialName("content") val content: String = "",
    @SerialName("nonce") val nonce: String? = null,
    @SerialName("tts") val tts: Boolean = false,
    @Deprecated("Use ChannelClient.createMessage(message, attachment) multipart overload instead.")
    @SerialName("file") val fileContent: List<Byte>? = null,
    @SerialName("embeds") val embeds: List<Embed> = emptyList(),
    @Deprecated("Handled automatically by multipart upload overloads.")
    @SerialName("payload_json") val fileUploadEmbed: String? = null,
    @SerialName("allowed_mentions") val allowedMentions: AllowedMentions = AllowedMentions.ALL,
    @SerialName("message_reference") val messageReference: MessageReference? = null,
    @SerialName("components") val messageComponents: List<MessageComponent>? = null,
    @SerialName("sticker_ids") val stickerIds: List<String>? = null,
    @SerialName("flags") val flags: Int? = null,
    @SerialName("enforce_nonce") val enforceNonce: Boolean? = null,
    @SerialName("poll") val poll: CreatePoll? = null,
    @SerialName("attachments") val attachments: List<AttachmentRequest>? = null,
    @SerialName("shared_client_theme") val sharedClientTheme: SharedClientTheme? = null
)

@Serializable
public data class CreatePoll(
    @SerialName("question") val question: PollMedia,
    @SerialName("answers") val answers: List<PollAnswerRequest>,
    @SerialName("duration") val durationHours: Int = 24,
    @SerialName("allow_multiselect") val allowMultiselect: Boolean = false,
    @SerialName("layout_type") val layoutType: Int = 1
)

@Serializable
public data class PollAnswerRequest(
    @SerialName("poll_media") val pollMedia: PollMedia
)

@Serializable
public data class PollAnswerVoters(
    @SerialName("users") val users: List<User>
)

public enum class EmbedFlag(public val mask: Int) {
    CONTAINS_EXPLICIT_CONTENT(1 shl 4),
    IS_CONTENT_INVENTORY_ENTRY(1 shl 5),
    CONTAINS_GORE_CONTENT(1 shl 6),
    CONTAINS_SELF_HARM_CONTENT(1 shl 7)
}

@Serializable(with = EmbedFlagsSerializer::class)
public data class EmbedFlags(val value: Int) {
    public operator fun contains(flag: EmbedFlag): Boolean = (value and flag.mask) == flag.mask
    public operator fun contains(flags: EmbedFlags): Boolean = (value and flags.value) == flags.value
    public operator fun plus(flags: Int): EmbedFlags = EmbedFlags(value or flags)
    public operator fun plus(flags: EmbedFlags): EmbedFlags = plus(flags.value)
    public operator fun plus(flag: EmbedFlag): EmbedFlags = plus(flag.mask)
    public operator fun plus(flags: Collection<EmbedFlag>): EmbedFlags =
        EmbedFlags(flags.fold(value) { acc, flag -> acc or flag.mask })
    public operator fun minus(flags: Int): EmbedFlags = EmbedFlags(value and flags.inv())
    public operator fun minus(flags: EmbedFlags): EmbedFlags = minus(flags.value)
    public operator fun minus(flag: EmbedFlag): EmbedFlags = minus(flag.mask)
    public operator fun minus(flags: Collection<EmbedFlag>): EmbedFlags =
        EmbedFlags(flags.fold(value) { acc, flag -> acc and flag.mask.inv() })

    public companion object {
        public val NONE: EmbedFlags = EmbedFlags(0)
        public val ALL: EmbedFlags = of(*EmbedFlag.entries.toTypedArray())
        public fun of(vararg flags: EmbedFlag): EmbedFlags =
            EmbedFlags(flags.fold(0) { acc, flag -> acc or flag.mask })
    }
}

public object EmbedFlagsSerializer : KSerializer<EmbedFlags> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("EmbedFlags", PrimitiveKind.INT)
    override fun deserialize(decoder: Decoder): EmbedFlags = EmbedFlags(decoder.decodeInt())
    override fun serialize(encoder: Encoder, value: EmbedFlags): Unit = encoder.encodeInt(value.value)
}

public enum class EmbedMediaFlag(public val mask: Int) {
    IS_ANIMATED(1 shl 5)
}

@Serializable
public data class Embed(
    @SerialName("title") var title: String? = null,
    @SerialName("description") var description: String? = null,
    @SerialName("url") var url: String? = null,
    @SerialName("timestamp") var timestamp: String? = null,
    @SerialName("color") var color: Color? = null,
    @SerialName("footer") var footer: EmbedFooter? = null,
    @SerialName("image") var image: EmbedImage? = null,
    @SerialName("thumbnail") var thumbnail: EmbedImage? = null,
    @SerialName("video") var video: EmbedVideo? = null,
    @SerialName("audio") var audio: EmbedAudio? = null,
    @SerialName("provider") var provider: EmbedProvider? = null,
    @SerialName("author") var author: EmbedAuthor? = null,
    @SerialName("fields") var fields: MutableList<EmbedField> = ArrayList(),
    @SerialName("type") var type: String = "rich",
    @SerialName("components") var components: List<MessageComponent>? = null,
    @SerialName("flags") var flags: Int? = null
) {
    public val embedFlags: EmbedFlags
        get() = EmbedFlags(flags ?: 0)
}

@Serializable
public data class EmbedImage(
    @SerialName("url") val url: String,
    @SerialName("proxy_url") var proxyUrl: String? = null,
    @SerialName("height") var imageHeight: Int? = null,
    @SerialName("width") var imageWidth: Int? = null,
    @SerialName("content_type") var contentType: String? = null,
    @SerialName("placeholder") var placeholder: String? = null,
    @SerialName("placeholder_version") var placeholderVersion: Int? = null,
    @SerialName("description") var description: String? = null,
    @SerialName("flags") var flags: Int? = null
)

@Serializable
public data class EmbedVideo(
    @SerialName("url") val url: String? = null,
    @SerialName("proxy_url") var proxyUrl: String? = null,
    @SerialName("height") var videoHeight: Int? = null,
    @SerialName("width") var videoWidth: Int? = null,
    @SerialName("content_type") var contentType: String? = null,
    @SerialName("placeholder") var placeholder: String? = null,
    @SerialName("placeholder_version") var placeholderVersion: Int? = null,
    @SerialName("description") var description: String? = null,
    @SerialName("flags") var flags: Int? = null
)

@Serializable
public data class EmbedAudio(
    @SerialName("url") val url: String? = null,
    @SerialName("proxy_url") val proxyUrl: String? = null,
    @SerialName("content_type") val contentType: String? = null,
    @SerialName("description") val description: String? = null
)

@Serializable
public data class EmbedProvider(
    @SerialName("name") val name: String? = null,
    @SerialName("url") val url: String? = null
)

@Serializable
public data class EmbedAuthor(
    @SerialName("name") val name: String,
    @SerialName("url") var authorUrl: String? = null,
    @SerialName("icon_url") var authorImageUrl: String? = null,
    @SerialName("proxy_icon_url") var authorImageProxyUrl: String? = null
)

@Serializable
public data class EmbedFooter(
    @SerialName("text") val text: String,
    @SerialName("icon_url") var iconUrl: String? = null,
    @SerialName("proxy_icon_url") var iconProxyUrl: String? = null
)

@Serializable
public data class EmbedField(
    @SerialName("name") val name: String,
    @SerialName("value") val value: String,
    @SerialName("inline") val inline: Boolean = false
)

// TODO: This should be moved to the common package on the next breaking pass.
public data class FileData(
    val packet: Source,
    val filename: String,
    val contentType: String? = null
)

@Serializable
public data class AllowedMentions(
    @SerialName("parse") val allowedMentionTypes: List<MentionTypes> = emptyList(),
    @SerialName("roles") val allowedMentionRoles: List<String> = emptyList(),
    @SerialName("users") val allowedMentionUsers: List<String> = emptyList(),
    @SerialName("replied_user") val mentionRepliedUsers: Boolean = false
) {
    public companion object {
        public val ALL: AllowedMentions = AllowedMentions(MentionTypes.entries)
        public val ONLY_USERS: AllowedMentions = AllowedMentions(listOf(MentionTypes.users))
        public val ONLY_ROLES: AllowedMentions = AllowedMentions(listOf(MentionTypes.roles))
        public val USERS_AND_ROLES: AllowedMentions = AllowedMentions(listOf(MentionTypes.roles, MentionTypes.users))
        public val NONE: AllowedMentions = AllowedMentions(emptyList())

        public fun forUsers(vararg userIds: String): AllowedMentions {
            return AllowedMentions(allowedMentionUsers = userIds.toList())
        }

        public fun forRoles(vararg roleIds: String): AllowedMentions {
            return AllowedMentions(allowedMentionRoles = roleIds.toList())
        }
    }
}

public enum class MentionTypes {
    roles,
    users,
    everyone
}
