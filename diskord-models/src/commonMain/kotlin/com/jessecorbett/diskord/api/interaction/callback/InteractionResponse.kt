package com.jessecorbett.diskord.api.interaction.callback

import com.jessecorbett.diskord.api.channel.AllowedMentions
import com.jessecorbett.diskord.api.channel.Embed
import com.jessecorbett.diskord.api.common.Attachment
import com.jessecorbett.diskord.api.common.Message
import com.jessecorbett.diskord.api.common.MessageComponent
import com.jessecorbett.diskord.api.interaction.command.CommandOption
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.json.JsonContentPolymorphicSerializer
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@Serializable(with = InteractionResponseSerializer::class)
public sealed class InteractionResponse {
    public abstract val type: Int
}

public object InteractionResponseSerializer : JsonContentPolymorphicSerializer<InteractionResponse>(InteractionResponse::class) {
    override fun selectDeserializer(element: JsonElement): DeserializationStrategy<InteractionResponse> {
        val type = element.jsonObject["type"]?.jsonPrimitive?.intOrNull
            ?: element.jsonObject["typeString"]?.jsonPrimitive?.intOrNull
        return when (type) {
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
    }
}

@Serializable
public open class PingResponse(
    @SerialName("type") public override val type: Int = 1
) : InteractionResponse() {
    override fun equals(other: Any?): Boolean = other is PingResponse
    override fun hashCode(): Int = type
    public companion object : PingResponse()
}

@Serializable
public data class ChannelMessageWithSource(
    @SerialName("data") public val data: Data,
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
        @SerialName("attachments") val attachments: List<Attachment> = emptyList()
    )
}

@Serializable
public data class DeferredChannelMessageWithSource(
    @SerialName("data") public val data: Data = Data(),
    @SerialName("type") public override val type: Int = 5
) : InteractionResponse() {
    @Serializable
    public data class Data(
        @SerialName("flags") val flags: InteractionCommandCallbackDataFlags = InteractionCommandCallbackDataFlags.NONE,
    )
}

/**
 * Only for modals
 */
@Serializable
public open class DeferredUpdateMessage(
    @SerialName("type") public override val type: Int = 6
) : InteractionResponse() {
    override fun equals(other: Any?): Boolean = other is DeferredUpdateMessage
    override fun hashCode(): Int = type
    public companion object : DeferredUpdateMessage()
}

/**
 * Only for modals
 */
@Serializable
public data class UpdateMessage(
    @SerialName("data") public val data: Data,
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
        @SerialName("attachments") val attachments: List<Attachment> = emptyList()
    )
}

@Serializable
public data class ApplicationCommandAutocompleteResult(
    @SerialName("data") public val data: Data,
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
    @SerialName("type") public override val type: Int = 9
) : InteractionResponse() {
    @Serializable
    public data class Data(
        @SerialName("custom_id") val customId: String,
        @SerialName("title") val modalTitle: String,
        @SerialName("components") val components: List<MessageComponent>
    )
}

@Serializable
public open class PremiumRequired(
    @SerialName("type") public override val type: Int = 10
) : InteractionResponse() {
    override fun equals(other: Any?): Boolean = other is PremiumRequired
    override fun hashCode(): Int = type
    public companion object : PremiumRequired()
}

@Serializable
public open class LaunchActivity(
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
    @SerialName("attachments") val attachments: List<Attachment> = emptyList()
)

public enum class InteractionCommandCallbackDataFlag(internal val mask: Int) {
    /**
     * Only the use receiving the message can see it
     */
    EPHEMERAL(1 shl 6),

    /**
     * Do not include any embeds when serializing this message
     */
    SUPPRESS_EMBEDS(1 shl 2)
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

    public operator fun plus(flags: Collection<Flag>): Unit = flags.forEach { plus(it.mask) }

    public operator fun plus(flag: Flag): Flags = plus(flag.mask)

    public operator fun minus(flags: Int): Flags = Flags(value and flags.inv())

    public operator fun minus(flags: Flags): Flags = minus(flags.value)

    public operator fun minus(flags: Collection<Flag>): Unit = flags.forEach { minus(it.mask) }

    public operator fun minus(flag: Flag): Flags = minus(flag.mask)

    override fun toString(): String = "InteractionCommandCallbackDataFlags($value) --> ${Flag.values().filter { it in value }.joinToString()}"

    public companion object {
        public val ALL: Flags = of(*Flag.values())

        public val NONE: Flags = Flags(0)

        public val SUPPRESS_EMBEDS: Flags = Flags(1 shl 2)
        public val EPHEMERAL: Flags = Flags(1 shl 6)

        public fun of(vararg flags: Flag): Flags {
            return Flags(flags.map { flag -> flag.mask }.reduce { left, right -> left or right })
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
