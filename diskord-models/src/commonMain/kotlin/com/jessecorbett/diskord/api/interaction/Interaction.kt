package com.jessecorbett.diskord.api.interaction

import com.jessecorbett.diskord.api.common.*
import com.jessecorbett.diskord.api.interaction.command.CommandType
import com.jessecorbett.diskord.internal.CodeEnum
import com.jessecorbett.diskord.internal.CodeEnumSerializer
import kotlinx.serialization.DeserializationStrategy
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
import kotlinx.serialization.json.JsonClassDiscriminator
import kotlinx.serialization.json.JsonContentPolymorphicSerializer
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@Serializable
public data class InteractionPartialGuild(
    @SerialName("id") public val id: String,
    @SerialName("locale") public val locale: String? = null,
    @SerialName("features") public val features: List<String> = emptyList()
)

@Serializable
@JsonClassDiscriminator("type")
public sealed class Interaction {
    public abstract val id: String
    public abstract val applicationId: String
    public abstract val token: String
    public abstract val version: Int
    public abstract val appPermissions: String?
    public abstract val context: InteractionContextType?
    public abstract val authorizingIntegrationOwners: Map<String, String>
    public abstract val entitlements: List<com.jessecorbett.diskord.api.monetization.Entitlement>
    public abstract val guild: InteractionPartialGuild?
    public abstract val channel: Channel?
    public abstract val attachmentSizeLimit: Int?
}

@Serializable(with = InteractionTypeSerializer::class)
public enum class InteractionType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    Ping(1),
    ApplicationCommand(2),
    MessageComponent(3),
    AutocompletePrompt(4),
    ModalSubmit(5)
}

public class InteractionTypeSerializer : CodeEnumSerializer<InteractionType>(InteractionType.UNKNOWN, InteractionType.entries.toTypedArray())

@Serializable
@SerialName("1")
public data class InteractionPing(
    @SerialName("id") override val id: String,
    @SerialName("application_id") override val applicationId: String,
    @SerialName("token") override val token: String,
    @SerialName("version") override val version: Int = 1,
    @SerialName("app_permissions") override val appPermissions: String? = null,
    @SerialName("context") override val context: InteractionContextType? = null,
    @SerialName("authorizing_integration_owners") override val authorizingIntegrationOwners: Map<String, String> = emptyMap(),
    @SerialName("entitlements") override val entitlements: List<com.jessecorbett.diskord.api.monetization.Entitlement> = emptyList(),
    @SerialName("guild") override val guild: InteractionPartialGuild? = null,
    @SerialName("channel") override val channel: Channel? = null,
    @SerialName("attachment_size_limit") override val attachmentSizeLimit: Int? = null
) : Interaction()

@Serializable
@SerialName("2")
public data class ApplicationCommand(
    @SerialName("id") override val id: String,
    @SerialName("application_id") override val applicationId: String,
    @SerialName("token") override val token: String,
    @SerialName("version") override val version: Int,
    @SerialName("app_permissions") override val appPermissions: String? = null,
    @SerialName("data") val data: Data,
    @SerialName("guild") override val guild: InteractionPartialGuild? = null,
    @SerialName("guild_id") val guildId: String? = null,
    @SerialName("channel_id") val channelId: String? = null,
    @SerialName("member") val member: GuildMember? = null,
    @SerialName("user") val user: User? = null,
    @SerialName("message") val message: Message? = null,
    @SerialName("locale") val userLocale: String? = null,
    @SerialName("guild_locale") val guildLocale: String? = null,
    @SerialName("context") override val context: InteractionContextType? = null,
    @SerialName("authorizing_integration_owners") override val authorizingIntegrationOwners: Map<String, String> = emptyMap(),
    @SerialName("entitlements") override val entitlements: List<com.jessecorbett.diskord.api.monetization.Entitlement> = emptyList(),
    @SerialName("channel") override val channel: Channel? = null,
    @SerialName("attachment_size_limit") override val attachmentSizeLimit: Int? = null
) : Interaction() {
    @Serializable
    @JsonClassDiscriminator("type")
    public sealed class Data {
        public abstract val commandId: String
        public abstract val commandName: String
        public abstract val guildId: String?
    }

    @Serializable
    @SerialName("1")
    public data class ChatData(
        @SerialName("id") override val commandId: String,
        @SerialName("name") override val commandName: String,
        @SerialName("resolved") public val resolvedResources: CommandInteractionDataResolved? = null,
        @SerialName("options") public val options: List<CommandInteractionOptionResponse> = emptyList(),
        @SerialName("guild_id") override val guildId: String? = null
    ) : Data()

    @Serializable
    @SerialName("2")
    public data class UserData(
        @SerialName("id") override val commandId: String,
        @SerialName("name") override val commandName: String,
        @SerialName("resolved") public val convertedUsersRolesChannels: CommandInteractionDataResolved? = null,
        @SerialName("target_id") public val targetId: String? = null,
        @SerialName("guild_id") override val guildId: String? = null
    ) : Data()

    @Serializable
    @SerialName("3")
    public data class MessageData(
        @SerialName("id") override val commandId: String,
        @SerialName("name") override val commandName: String,
        @SerialName("resolved") public val convertedUsersRolesChannels: CommandInteractionDataResolved? = null,
        @SerialName("target_id") public val targetId: String? = null,
        @SerialName("guild_id") override val guildId: String? = null
    ) : Data()

    @Serializable
    @SerialName("4")
    public data class PrimaryEntryPointData(
        @SerialName("id") override val commandId: String,
        @SerialName("name") override val commandName: String,
        @SerialName("guild_id") override val guildId: String? = null
    ) : Data()
}

@Serializable
@SerialName("3")
public data class MessageComponent(
    @SerialName("id") override val id: String,
    @SerialName("application_id") override val applicationId: String,
    @SerialName("data") val data: Data,
    @SerialName("guild") override val guild: InteractionPartialGuild? = null,
    @SerialName("guild_id") val guildId: String? = null,
    @SerialName("channel_id") val channelId: String? = null,
    @SerialName("member") val member: GuildMember? = null,
    @SerialName("user") val user: User? = null,
    @SerialName("token") override val token: String,
    @SerialName("version") override val version: Int,
    @SerialName("app_permissions") override val appPermissions: String? = null,
    @SerialName("message") val message: Message? = null,
    @SerialName("locale") val userLocale: String? = null,
    @SerialName("guild_locale") val guildLocale: String? = null,
    @SerialName("context") override val context: InteractionContextType? = null,
    @SerialName("authorizing_integration_owners") override val authorizingIntegrationOwners: Map<String, String> = emptyMap(),
    @SerialName("entitlements") override val entitlements: List<com.jessecorbett.diskord.api.monetization.Entitlement> = emptyList(),
    @SerialName("channel") override val channel: Channel? = null,
    @SerialName("attachment_size_limit") override val attachmentSizeLimit: Int? = null
) : Interaction() {
    @Serializable
    public data class Data(
        @SerialName("custom_id") public val customId: String,
        @SerialName("component_type") public val type: Int,
        @SerialName("values") public val values: List<String> = emptyList(),
        @SerialName("resolved") public val resolved: CommandInteractionDataResolved? = null,
        @SerialName("id") public val id: Int? = null
    )
}

@Serializable
@SerialName("4")
public data class AutocompletePrompt(
    @SerialName("id") override val id: String,
    @SerialName("application_id") override val applicationId: String,
    @SerialName("data") val data: CommandInteractionData? = null,
    @SerialName("guild") override val guild: InteractionPartialGuild? = null,
    @SerialName("guild_id") val guildId: String? = null,
    @SerialName("channel_id") val channelId: String? = null,
    @SerialName("member") val member: GuildMember? = null,
    @SerialName("user") val user: User? = null,
    @SerialName("token") override val token: String,
    @SerialName("version") override val version: Int,
    @SerialName("app_permissions") override val appPermissions: String? = null,
    @SerialName("message") val message: Message? = null,
    @SerialName("locale") val userLocale: String? = null,
    @SerialName("guild_locale") val guildLocale: String? = null,
    @SerialName("context") override val context: InteractionContextType? = null,
    @SerialName("authorizing_integration_owners") override val authorizingIntegrationOwners: Map<String, String> = emptyMap(),
    @SerialName("entitlements") override val entitlements: List<com.jessecorbett.diskord.api.monetization.Entitlement> = emptyList(),
    @SerialName("channel") override val channel: Channel? = null,
    @SerialName("attachment_size_limit") override val attachmentSizeLimit: Int? = null
) : Interaction()

@Serializable
@SerialName("5")
public data class ModalSubmit(
    @SerialName("id") override val id: String,
    @SerialName("application_id") override val applicationId: String,
    @SerialName("data") val data: Data,
    @SerialName("guild") override val guild: InteractionPartialGuild? = null,
    @SerialName("guild_id") val guildId: String? = null,
    @SerialName("channel_id") val channelId: String? = null,
    @SerialName("member") val member: GuildMember? = null,
    @SerialName("user") val user: User? = null,
    @SerialName("message") val message: Message? = null,
    @SerialName("token") override val token: String,
    @SerialName("version") override val version: Int,
    @SerialName("app_permissions") override val appPermissions: String? = null,
    @SerialName("locale") val userLocale: String? = null,
    @SerialName("guild_locale") val guildLocale: String? = null,
    @SerialName("context") override val context: InteractionContextType? = null,
    @SerialName("authorizing_integration_owners") override val authorizingIntegrationOwners: Map<String, String> = emptyMap(),
    @SerialName("entitlements") override val entitlements: List<com.jessecorbett.diskord.api.monetization.Entitlement> = emptyList(),
    @SerialName("channel") override val channel: Channel? = null,
    @SerialName("attachment_size_limit") override val attachmentSizeLimit: Int? = null
) : Interaction() {
    @Serializable
    public data class Data(
        @SerialName("custom_id") public val modalCustomId: String,
        @SerialName("components") public val componentResponses: List<ModalSubmitComponent>,
        @SerialName("resolved") public val resolved: CommandInteractionDataResolved? = null
    )

    @Serializable(with = ModalSubmitComponentSerializer::class)
    public sealed class ModalSubmitComponent {
        public abstract val type: Int
        public abstract val id: Int?
    }

    @Serializable
    public data class ActionRowResponse(
        @SerialName("components") public val components: List<ModalSubmitComponent>,
        @SerialName("id") public override val id: Int? = null
    ) : ModalSubmitComponent() {
        @EncodeDefault(EncodeDefault.Mode.ALWAYS)
        @SerialName("type")
        public override val type: Int = 1
    }

    @Serializable
    public data class StringSelectResponse(
        @SerialName("custom_id") public val customId: String,
        @SerialName("values") public val values: List<String> = emptyList(),
        @SerialName("id") public override val id: Int? = null
    ) : ModalSubmitComponent() {
        @EncodeDefault(EncodeDefault.Mode.ALWAYS)
        @SerialName("type")
        public override val type: Int = 3
    }

    @Serializable
    public data class TextInputResponse(
        @SerialName("custom_id") public val customId: String,
        @SerialName("value") public val value: String,
        @SerialName("id") public override val id: Int? = null
    ) : ModalSubmitComponent() {
        @EncodeDefault(EncodeDefault.Mode.ALWAYS)
        @SerialName("type")
        public override val type: Int = 4
    }

    @Serializable
    public data class UserSelectResponse(
        @SerialName("custom_id") public val customId: String,
        @SerialName("values") public val values: List<String> = emptyList(),
        @SerialName("id") public override val id: Int? = null
    ) : ModalSubmitComponent() {
        @EncodeDefault(EncodeDefault.Mode.ALWAYS)
        @SerialName("type")
        public override val type: Int = 5
    }

    @Serializable
    public data class RoleSelectResponse(
        @SerialName("custom_id") public val customId: String,
        @SerialName("values") public val values: List<String> = emptyList(),
        @SerialName("id") public override val id: Int? = null
    ) : ModalSubmitComponent() {
        @EncodeDefault(EncodeDefault.Mode.ALWAYS)
        @SerialName("type")
        public override val type: Int = 6
    }

    @Serializable
    public data class MentionableSelectResponse(
        @SerialName("custom_id") public val customId: String,
        @SerialName("values") public val values: List<String> = emptyList(),
        @SerialName("id") public override val id: Int? = null
    ) : ModalSubmitComponent() {
        @EncodeDefault(EncodeDefault.Mode.ALWAYS)
        @SerialName("type")
        public override val type: Int = 7
    }

    @Serializable
    public data class ChannelSelectResponse(
        @SerialName("custom_id") public val customId: String,
        @SerialName("values") public val values: List<String> = emptyList(),
        @SerialName("id") public override val id: Int? = null
    ) : ModalSubmitComponent() {
        @EncodeDefault(EncodeDefault.Mode.ALWAYS)
        @SerialName("type")
        public override val type: Int = 8
    }

    @Serializable
    public data class TextDisplayResponse(
        @SerialName("id") public override val id: Int? = null
    ) : ModalSubmitComponent() {
        @EncodeDefault(EncodeDefault.Mode.ALWAYS)
        @SerialName("type")
        public override val type: Int = 10
    }

    @Serializable
    public data class LabelResponse(
        @SerialName("component") public val component: ModalSubmitComponent,
        @SerialName("id") public override val id: Int? = null
    ) : ModalSubmitComponent() {
        @EncodeDefault(EncodeDefault.Mode.ALWAYS)
        @SerialName("type")
        public override val type: Int = 18
    }

    @Serializable
    public data class FileUploadResponse(
        @SerialName("custom_id") public val customId: String,
        @SerialName("values") public val values: List<String> = emptyList(),
        @SerialName("id") public override val id: Int? = null
    ) : ModalSubmitComponent() {
        @EncodeDefault(EncodeDefault.Mode.ALWAYS)
        @SerialName("type")
        public override val type: Int = 19
    }

    @Serializable
    public data class RadioGroupResponse(
        @SerialName("custom_id") public val customId: String,
        @SerialName("value") public val value: String? = null,
        @SerialName("id") public override val id: Int? = null
    ) : ModalSubmitComponent() {
        @EncodeDefault(EncodeDefault.Mode.ALWAYS)
        @SerialName("type")
        public override val type: Int = 21
    }

    @Serializable
    public data class CheckboxGroupResponse(
        @SerialName("custom_id") public val customId: String,
        @SerialName("values") public val values: List<String> = emptyList(),
        @SerialName("id") public override val id: Int? = null
    ) : ModalSubmitComponent() {
        @EncodeDefault(EncodeDefault.Mode.ALWAYS)
        @SerialName("type")
        public override val type: Int = 22
    }

    @Serializable
    public data class CheckboxResponse(
        @SerialName("custom_id") public val customId: String,
        @SerialName("value") public val value: Boolean,
        @SerialName("id") public override val id: Int? = null
    ) : ModalSubmitComponent() {
        @EncodeDefault(EncodeDefault.Mode.ALWAYS)
        @SerialName("type")
        public override val type: Int = 23
    }

    @Serializable
    public data class ColorPickerResponse(
        @SerialName("custom_id") public val customId: String,
        @SerialName("value") public val value: Int? = null,
        @SerialName("id") public override val id: Int? = null
    ) : ModalSubmitComponent() {
        @EncodeDefault(EncodeDefault.Mode.ALWAYS)
        @SerialName("type")
        public override val type: Int = 28
    }

    @Serializable(with = UnknownModalComponentResponseSerializer::class)
    public data class UnknownModalComponentResponse(
        public override val type: Int,
        public val data: JsonObject = JsonObject(emptyMap()),
        public override val id: Int? = data["id"]?.jsonPrimitive?.intOrNull
    ) : ModalSubmitComponent()
}

public object ModalSubmitComponentSerializer :
    JsonContentPolymorphicSerializer<ModalSubmit.ModalSubmitComponent>(ModalSubmit.ModalSubmitComponent::class) {
    override fun selectDeserializer(element: JsonElement): DeserializationStrategy<ModalSubmit.ModalSubmitComponent> {
        val obj = element.jsonObject
        val type = obj["type"]?.jsonPrimitive?.intOrNull
        return when (type) {
            1 -> ModalSubmit.ActionRowResponse.serializer()
            3 -> ModalSubmit.StringSelectResponse.serializer()
            4 -> ModalSubmit.TextInputResponse.serializer()
            5 -> ModalSubmit.UserSelectResponse.serializer()
            6 -> ModalSubmit.RoleSelectResponse.serializer()
            7 -> ModalSubmit.MentionableSelectResponse.serializer()
            8 -> ModalSubmit.ChannelSelectResponse.serializer()
            10 -> ModalSubmit.TextDisplayResponse.serializer()
            18 -> ModalSubmit.LabelResponse.serializer()
            19 -> ModalSubmit.FileUploadResponse.serializer()
            21 -> ModalSubmit.RadioGroupResponse.serializer()
            22 -> ModalSubmit.CheckboxGroupResponse.serializer()
            23 -> ModalSubmit.CheckboxResponse.serializer()
            28 -> ModalSubmit.ColorPickerResponse.serializer()
            null -> if ("components" in obj) {
                ModalSubmit.ActionRowResponse.serializer()
            } else {
                ModalSubmit.UnknownModalComponentResponse.serializer()
            }
            else -> ModalSubmit.UnknownModalComponentResponse.serializer()
        }
    }
}

public object UnknownModalComponentResponseSerializer : KSerializer<ModalSubmit.UnknownModalComponentResponse> {
    override val descriptor: SerialDescriptor = buildClassSerialDescriptor("UnknownModalComponentResponse")

    override fun deserialize(decoder: Decoder): ModalSubmit.UnknownModalComponentResponse {
        val jsonDecoder = decoder as? JsonDecoder ?: error("Can be deserialized only by JSON")
        val jsonObject = jsonDecoder.decodeJsonElement().jsonObject
        val type = jsonObject["type"]?.jsonPrimitive?.intOrNull ?: -1
        val id = jsonObject["id"]?.jsonPrimitive?.intOrNull
        return ModalSubmit.UnknownModalComponentResponse(type, jsonObject, id)
    }

    override fun serialize(encoder: Encoder, value: ModalSubmit.UnknownModalComponentResponse) {
        val jsonEncoder = encoder as? JsonEncoder ?: error("Can be serialized only by JSON")
        jsonEncoder.encodeJsonElement(value.data)
    }
}

@Serializable
public data class CommandInteractionData(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("type") val type: CommandType,
    @SerialName("resolved") val resolved: CommandInteractionDataResolved? = null,
    @SerialName("options") val options: List<CommandInteractionOptionResponse> = emptyList(),
    @SerialName("guild_id") val guildId: String? = null,
    @SerialName("target_id") val targetId: String? = null
)

@Serializable
public data class CommandInteractionDataResolved(
    @SerialName("users") val users: Map<String, User> = emptyMap(),
    @SerialName("members") val members: Map<String, PartialMember> = emptyMap(),
    @SerialName("roles") val roles: Map<String, Role> = emptyMap(),
    @SerialName("channels") val channels: Map<String, PartialChannel> = emptyMap(),
    // Note: API denotes "partial" but does not mention what constitutes a partial message
    @SerialName("messages") val messages: Map<String, Message> = emptyMap(),
    @SerialName("attachments") val attachments: Map<String, Attachment> = emptyMap()
)

@Serializable
@JsonClassDiscriminator("type")
public sealed class CommandInteractionOptionResponse {
    public abstract val name: String
}

@Serializable
@SerialName("1")
public data class SubCommandResponse(
    override val name: String,
    val options: List<CommandInteractionOptionResponse> = emptyList(),
) : CommandInteractionOptionResponse()

@Serializable
@SerialName("2")
public data class SubCommandGroupResponse(
    override val name: String,
    val options: List<CommandInteractionOptionResponse> = emptyList(),
) : CommandInteractionOptionResponse()

@Serializable
@SerialName("3")
public data class StringResponse(
    override val name: String,
    val value: String?,
    @SerialName("focused") val focused: Boolean = false,
) : CommandInteractionOptionResponse()

@Serializable
@SerialName("4")
public data class IntegerResponse(
    override val name: String,
    @Serializable(with = LenientLongOrNullSerializer::class)
    val value: Long? = null,
    @SerialName("focused") val focused: Boolean = false,
) : CommandInteractionOptionResponse()

@Serializable
@SerialName("5")
public data class BooleanResponse(
    override val name: String,
    val value: Boolean?,
) : CommandInteractionOptionResponse()

@Serializable
@SerialName("6")
public data class UserResponse(
    override val name: String,
    val value: String?,
) : CommandInteractionOptionResponse()

@Serializable
@SerialName("7")
public data class ChannelResponse(
    override val name: String,
    val value: String?,
) : CommandInteractionOptionResponse()

@Serializable
@SerialName("8")
public data class RoleResponse(
    override val name: String,
    val value: String?,
) : CommandInteractionOptionResponse()

@Serializable
@SerialName("9")
public data class MentionableResponse(
    override val name: String,
    val value: String?,
) : CommandInteractionOptionResponse()

@Serializable
@SerialName("10")
public data class NumberResponse(
    override val name: String,
    @Serializable(with = LenientDoubleOrNullSerializer::class)
    val value: Double? = null,
    @SerialName("focused") val focused: Boolean = false,
) : CommandInteractionOptionResponse()

@Serializable
@SerialName("11")
public data class AttachmentResponse(
    override val name: String,
    val value: String? = null,
) : CommandInteractionOptionResponse()

/**
 * Lenient serializer for Discord integer autocomplete/option values, which Discord may send as
 * an empty or partial string (e.g. `""`, `"-"`) while the user is typing.
 */
public object LenientLongOrNullSerializer : KSerializer<Long?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("LenientLongOrNull", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): Long? {
        if (decoder is JsonDecoder) {
            val element = decoder.decodeJsonElement()
            if (element is JsonNull) return null
            return element.jsonPrimitive.content.toLongOrNull()
        }
        return decoder.decodeString().toLongOrNull()
    }

    override fun serialize(encoder: Encoder, value: Long?) {
        if (value == null) encoder.encodeNull() else encoder.encodeLong(value)
    }
}

/**
 * Lenient serializer for Discord number autocomplete/option values, which Discord may send as
 * an empty or partial string (e.g. `""`, `"-"`, `"1."`) while the user is typing.
 */
public object LenientDoubleOrNullSerializer : KSerializer<Double?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("LenientDoubleOrNull", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): Double? {
        if (decoder is JsonDecoder) {
            val element = decoder.decodeJsonElement()
            if (element is JsonNull) return null
            return element.jsonPrimitive.content.toDoubleOrNull()
        }
        return decoder.decodeString().toDoubleOrNull()
    }

    override fun serialize(encoder: Encoder, value: Double?) {
        if (value == null) encoder.encodeNull() else encoder.encodeDouble(value)
    }
}
