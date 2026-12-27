package com.jessecorbett.diskord.api.interaction.callback

import com.jessecorbett.diskord.api.channel.AllowedMentions
import com.jessecorbett.diskord.api.channel.AttachmentRequest
import com.jessecorbett.diskord.api.channel.CreatePoll
import com.jessecorbett.diskord.api.channel.Embed
import com.jessecorbett.diskord.api.common.Message
import com.jessecorbett.diskord.api.common.MessageComponent
import com.jessecorbett.diskord.api.interaction.command.CommandOption
import com.jessecorbett.diskord.internal.CodeEnum
import com.jessecorbett.diskord.internal.CodeEnumSerializer
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@Serializable(with = InteractionCallbackTypeSerializer::class)
public enum class InteractionCallbackType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    PONG(1),
    CHANNEL_MESSAGE_WITH_SOURCE(4),
    DEFERRED_CHANNEL_MESSAGE_WITH_SOURCE(5),
    DEFERRED_UPDATE_MESSAGE(6),
    UPDATE_MESSAGE(7),
    APPLICATION_COMMAND_AUTOCOMPLETE_RESULT(8),
    MODAL(9),
    @Deprecated("Deprecated by Discord in favor of ButtonStyle.Premium buttons.")
    PREMIUM_REQUIRED(10),
    LAUNCH_ACTIVITY(12)
}

public class InteractionCallbackTypeSerializer : CodeEnumSerializer<InteractionCallbackType>(
    InteractionCallbackType.UNKNOWN,
    InteractionCallbackType.entries.toTypedArray()
)

@Serializable(with = InteractionResponseSerializer::class)
public sealed class InteractionResponse {
    public abstract val type: Int
}

public object InteractionResponseSerializer : KSerializer<InteractionResponse> {
    override val descriptor: SerialDescriptor = buildClassSerialDescriptor("InteractionResponse")

    override fun serialize(encoder: Encoder, value: InteractionResponse) {
        @Suppress("DEPRECATION")
        when (value) {
            is PingResponse -> encoder.encodeSerializableValue(PingResponse.serializer(), value)
            is ChannelMessageWithSource -> encoder.encodeSerializableValue(ChannelMessageWithSource.serializer(), value)
            is DeferredChannelMessageWithSource -> encoder.encodeSerializableValue(DeferredChannelMessageWithSource.serializer(), value)
            is DeferredUpdateMessage -> encoder.encodeSerializableValue(DeferredUpdateMessage.serializer(), value)
            is UpdateMessage -> encoder.encodeSerializableValue(UpdateMessage.serializer(), value)
            is ApplicationCommandAutocompleteResult -> encoder.encodeSerializableValue(ApplicationCommandAutocompleteResult.serializer(), value)
            is CreateModalResult -> encoder.encodeSerializableValue(CreateModalResult.serializer(), value)
            is PremiumRequired -> encoder.encodeSerializableValue(PremiumRequired.serializer(), value)
            is LaunchActivity -> encoder.encodeSerializableValue(LaunchActivity.serializer(), value)
        }
    }

    override fun deserialize(decoder: Decoder): InteractionResponse {
        val jsonDecoder = decoder as? JsonDecoder ?: error("InteractionResponse can be deserialized only by JSON")
        val element = jsonDecoder.decodeJsonElement()
        val type = element.jsonObject["type"]?.jsonPrimitive?.intOrNull
            ?: element.jsonObject["typeString"]?.jsonPrimitive?.intOrNull
        @Suppress("DEPRECATION")
        val deserializer = when (type) {
            1 -> PingResponse.serializer()
            4 -> ChannelMessageWithSource.serializer()
            5 -> DeferredChannelMessageWithSource.serializer()
            6 -> DeferredUpdateMessage.serializer()
            7 -> UpdateMessage.serializer()
            8 -> ApplicationCommandAutocompleteResult.serializer()
            9 -> CreateModalResult.serializer()
            10 -> PremiumRequired.serializer()
            12 -> LaunchActivity.serializer()
            else -> error("Unknown InteractionResponse type: $type")
        }
        return jsonDecoder.json.decodeFromJsonElement(deserializer, element)
    }
}

@Serializable
public open class PingResponse(
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type") public override val type: Int = 1
) : InteractionResponse() {
    override fun equals(other: Any?): Boolean = other is PingResponse
    override fun hashCode(): Int = type
    public companion object : PingResponse()
}

@Serializable
public data class ChannelMessageWithSource(
    @SerialName("data") public val data: Data,
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type") public override val type: Int = 4
) : InteractionResponse() {
    @Serializable
    public data class Data(
        @SerialName("tts") val tts: Boolean = false,
        @SerialName("content") val content: String? = null,
        @SerialName("embeds") val embeds: List<Embed> = emptyList(),
        @SerialName("allowed_mentions") val allowedMentions: AllowedMentions? = null,
        @SerialName("flags") val flags: InteractionCommandCallbackDataFlags = InteractionCommandCallbackDataFlags.NONE,
        @SerialName("components") val components: List<MessageComponent> = emptyList(),
        @SerialName("attachments") val attachments: List<AttachmentRequest>? = null,
        @SerialName("poll") val poll: CreatePoll? = null
    )
}

@Serializable
public data class DeferredChannelMessageWithSource(
    @SerialName("data") public val data: Data = Data(),
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type") public override val type: Int = 5
) : InteractionResponse() {
    @Serializable
    public data class Data(
        @SerialName("flags") val flags: InteractionCommandCallbackDataFlags = InteractionCommandCallbackDataFlags.NONE,
    )
}

/**
 * Valid for message component and modal submit interactions triggered by components.
 */
@Serializable
public open class DeferredUpdateMessage(
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type") public override val type: Int = 6
) : InteractionResponse() {
    override fun equals(other: Any?): Boolean = other is DeferredUpdateMessage
    override fun hashCode(): Int = type
    public companion object : DeferredUpdateMessage()
}

/**
 * Valid for message component and modal submit interactions triggered by components.
 */
@Serializable
public data class UpdateMessage(
    @SerialName("data") public val data: Data,
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type") public override val type: Int = 7
) : InteractionResponse() {
    @Serializable
    public data class Data(
        @SerialName("tts") val tts: Boolean = false,
        @SerialName("content") val content: String? = null,
        @SerialName("embeds") val embeds: List<Embed> = emptyList(),
        @SerialName("allowed_mentions") val allowedMentions: AllowedMentions? = null,
        @SerialName("flags") val flags: InteractionCommandCallbackDataFlags = InteractionCommandCallbackDataFlags.NONE,
        @SerialName("components") val components: List<MessageComponent> = emptyList(),
        @SerialName("attachments") val attachments: List<AttachmentRequest>? = null
    )
}

@Serializable
public data class ApplicationCommandAutocompleteResult(
    @SerialName("data") public val data: Data,
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type") public override val type: Int = 8
) : InteractionResponse() {
    @Serializable
    public data class Data(
        @SerialName("choices") val suggestions: List<CommandOption.CommandOptionChoice>
    )
}

@Serializable
public data class CreateModalResult(
    @SerialName("data") public val data: Data,
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type") public override val type: Int = 9
) : InteractionResponse() {
    @Serializable
    public data class Data(
        @SerialName("custom_id") val customId: String,
        @SerialName("title") val modalTitle: String,
        @SerialName("components") val components: List<MessageComponent>
    )
}

@Deprecated("Deprecated by Discord in favor of ButtonStyle.Premium buttons.")
@Serializable
public open class PremiumRequired(
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type") public override val type: Int = 10
) : InteractionResponse() {
    @Suppress("DEPRECATION")
    override fun equals(other: Any?): Boolean = other is PremiumRequired
    override fun hashCode(): Int = type
    @Suppress("DEPRECATION")
    public companion object : PremiumRequired()
}

@Serializable
public open class LaunchActivity(
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type") public override val type: Int = 12
) : InteractionResponse() {
    override fun equals(other: Any?): Boolean = other is LaunchActivity
    override fun hashCode(): Int = type
    public companion object : LaunchActivity()
}

@Serializable
public data class InteractionCallbackResponse(
    @SerialName("interaction") val interaction: InteractionCallbackData,
    @SerialName("resource") val resource: InteractionCallbackResource? = null
)

@Serializable
public data class InteractionCallbackData(
    @SerialName("id") val id: String,
    @SerialName("type") val type: Int,
    @SerialName("activity_instance_id") val activityInstanceId: String? = null,
    @SerialName("response_message_id") val responseMessageId: String? = null,
    @SerialName("response_message_loading") val responseMessageLoading: Boolean? = null,
    @SerialName("response_message_ephemeral") val responseMessageEphemeral: Boolean? = null
)

@Serializable
public data class InteractionCallbackResource(
    @SerialName("type") val type: Int,
    @SerialName("activity_instance") val activityInstance: InteractionCallbackActivityInstanceResource? = null,
    @SerialName("message") val message: Message? = null
)

@Serializable
public data class InteractionCallbackActivityInstanceResource(
    @SerialName("id") val id: String
)

@Serializable
public data class InteractionCommandCallbackData(
    @SerialName("tts") val tts: Boolean = false,
    @SerialName("content") val content: String? = null,
    @SerialName("embeds") val embeds: List<Embed> = emptyList(),
    @SerialName("allowed_mentions") val allowedMentions: AllowedMentions? = null,
    @SerialName("flags") val flags: InteractionCommandCallbackDataFlags = InteractionCommandCallbackDataFlags.NONE,
    @SerialName("components") val components: List<MessageComponent> = emptyList(),
    @SerialName("attachments") val attachments: List<AttachmentRequest>? = null,
    @SerialName("poll") val poll: CreatePoll? = null
)

public enum class InteractionCommandCallbackDataFlag(internal val mask: Int) {
    /**
     * Do not include any embeds when serializing this message
     */
    SUPPRESS_EMBEDS(1 shl 2),

    /**
     * Only the user receiving the message can see it
     */
    EPHEMERAL(1 shl 6),

    /**
     * This message will not trigger push and desktop notifications
     */
    SUPPRESS_NOTIFICATIONS(1 shl 12),

    /**
     * This message is a voice message
     */
    IS_VOICE_MESSAGE(1 shl 13),

    /**
     * Allows sending Components V2 (disables traditional content and embeds)
     */
    IS_COMPONENTS_V2(1 shl 15)
}

private typealias Flag = InteractionCommandCallbackDataFlag
private typealias Flags = InteractionCommandCallbackDataFlags
private typealias FlagsSerializer = InteractionCommandCallbackDataFlagsSerializer

@Serializable(with = FlagsSerializer::class)
public data class InteractionCommandCallbackDataFlags(val value: Int) {
    public operator fun contains(flag: Flag): Boolean = flag in value

    public operator fun contains(flags: Flags): Boolean = value and flags.value == flags.value

    public operator fun plus(flags: Int): Flags = Flags(value or flags)

    public operator fun plus(flags: Flags): Flags = plus(flags.value)

    public operator fun plus(flags: Collection<Flag>): Flags = Flags(flags.fold(value) { acc, flag -> acc or flag.mask })

    public operator fun plus(flag: Flag): Flags = plus(flag.mask)

    public operator fun minus(flags: Int): Flags = Flags(value and flags.inv())

    public operator fun minus(flags: Flags): Flags = minus(flags.value)

    public operator fun minus(flags: Collection<Flag>): Flags = Flags(flags.fold(value) { acc, flag -> acc and flag.mask.inv() })

    public operator fun minus(flag: Flag): Flags = minus(flag.mask)

    override fun toString(): String = "InteractionCommandCallbackDataFlags($value) --> ${Flag.entries.filter { it in value }.joinToString()}"

    public companion object {
        public val ALL: Flags = of(*Flag.entries.toTypedArray())

        public val NONE: Flags = Flags(0)

        public val SUPPRESS_EMBEDS: Flags = Flags(1 shl 2)
        public val EPHEMERAL: Flags = Flags(1 shl 6)
        public val SUPPRESS_NOTIFICATIONS: Flags = Flags(1 shl 12)
        public val IS_VOICE_MESSAGE: Flags = Flags(1 shl 13)
        public val IS_COMPONENTS_V2: Flags = Flags(1 shl 15)

        public fun of(vararg flags: Flag): Flags {
            return Flags(flags.fold(0) { acc, flag -> acc or flag.mask })
        }

        private operator fun Int.contains(flag: Flag) = this and flag.mask == flag.mask
    }
}

public object InteractionCommandCallbackDataFlagsSerializer : KSerializer<Flags> {
    override val descriptor: SerialDescriptor
        get() = PrimitiveSerialDescriptor("InteractionCommandCallbackDataFlags", PrimitiveKind.INT)

    override fun deserialize(decoder: Decoder): Flags = Flags(decoder.decodeInt())

    override fun serialize(encoder: Encoder, value: Flags): Unit = encoder.encodeInt(value.value)
}
