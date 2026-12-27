package com.jessecorbett.diskord.api.common

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@Serializable
public data class Attachment(
    @SerialName("id") val id: String,
    @SerialName("filename") val fileName: String,
    @SerialName("title") val title: String? = null,
    @SerialName("description") val description: String? = null,
    @SerialName("content_type") val contentType: String? = null,
    @SerialName("size") val sizeInBytes: Int,
    @SerialName("url") val url: String,
    @SerialName("proxy_url") val proxiedUrl: String,
    @SerialName("height") val imageHeight: Int? = null,
    @SerialName("width") val imageWidth: Int? = null,
    @SerialName("placeholder") val placeholder: String? = null,
    @SerialName("placeholder_version") val placeholderVersion: Int? = null,
    @SerialName("ephemeral") val ephemeral: Boolean? = null,
    @SerialName("duration_secs") val durationSecs: Double? = null,
    @SerialName("waveform") val waveform: String? = null,
    @SerialName("flags") val flags: Int? = null,
    @SerialName("clip_participants") val clipParticipants: List<User>? = null,
    @SerialName("clip_created_at") val clipCreatedAt: String? = null,
    @SerialName("application") val application: Application? = null
) {
    public val attachmentFlags: AttachmentFlags
        get() = AttachmentFlags(flags ?: 0)
}

public enum class AttachmentFlag(public val mask: Int) {
    IS_CLIP(1 shl 0),
    IS_THUMBNAIL(1 shl 1),
    @Deprecated("Deprecated by Discord.")
    IS_REMIX(1 shl 2),
    IS_SPOILER(1 shl 3),
    CONTAINS_EXPLICIT_CONTENT(1 shl 4),
    IS_ANIMATED(1 shl 5),
    CONTAINS_GORE_CONTENT(1 shl 6),
    CONTAINS_SELF_HARM_CONTENT(1 shl 7)
}

@Serializable(with = AttachmentFlagsSerializer::class)
public data class AttachmentFlags(val value: Int) {
    public operator fun contains(flag: AttachmentFlag): Boolean = (value and flag.mask) == flag.mask
    public operator fun contains(flags: AttachmentFlags): Boolean = (value and flags.value) == flags.value
    public operator fun plus(flags: Int): AttachmentFlags = AttachmentFlags(value or flags)
    public operator fun plus(flags: AttachmentFlags): AttachmentFlags = plus(flags.value)
    public operator fun plus(flag: AttachmentFlag): AttachmentFlags = plus(flag.mask)
    public operator fun plus(flags: Collection<AttachmentFlag>): AttachmentFlags =
        AttachmentFlags(flags.fold(value) { acc, flag -> acc or flag.mask })
    public operator fun minus(flags: Int): AttachmentFlags = AttachmentFlags(value and flags.inv())
    public operator fun minus(flags: AttachmentFlags): AttachmentFlags = minus(flags.value)
    public operator fun minus(flag: AttachmentFlag): AttachmentFlags = minus(flag.mask)
    public operator fun minus(flags: Collection<AttachmentFlag>): AttachmentFlags =
        AttachmentFlags(flags.fold(value) { acc, flag -> acc and flag.mask.inv() })

    public companion object {
        public val NONE: AttachmentFlags = AttachmentFlags(0)
        public val ALL: AttachmentFlags = of(*AttachmentFlag.entries.toTypedArray())
        public fun of(vararg flags: AttachmentFlag): AttachmentFlags =
            AttachmentFlags(flags.fold(0) { acc, flag -> acc or flag.mask })
    }
}

public object AttachmentFlagsSerializer : KSerializer<AttachmentFlags> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("AttachmentFlags", PrimitiveKind.INT)
    override fun deserialize(decoder: Decoder): AttachmentFlags = AttachmentFlags(decoder.decodeInt())
    override fun serialize(encoder: Encoder, value: AttachmentFlags): Unit = encoder.encodeInt(value.value)
}
