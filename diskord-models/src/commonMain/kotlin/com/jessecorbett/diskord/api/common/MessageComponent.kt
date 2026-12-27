package com.jessecorbett.diskord.api.common

import com.jessecorbett.diskord.internal.CodeEnum
import com.jessecorbett.diskord.internal.CodeEnumSerializer
import com.jessecorbett.diskord.internal.MessageComponentSerializer
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@Serializable(with = ComponentTypeSerializer::class)
public enum class ComponentType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    ACTION_ROW(1),
    BUTTON(2),
    STRING_SELECT(3),
    TEXT_INPUT(4),
    USER_SELECT(5),
    ROLE_SELECT(6),
    MENTIONABLE_SELECT(7),
    CHANNEL_SELECT(8),
    SECTION(9),
    TEXT_DISPLAY(10),
    THUMBNAIL(11),
    MEDIA_GALLERY(12),
    FILE(13),
    SEPARATOR(14),
    CONTAINER(17),
    LABEL(18),
    FILE_UPLOAD(19),
    RADIO_GROUP(21),
    CHECKBOX_GROUP(22),
    CHECKBOX(23),
    COLLAPSIBLE(24),
    OVERFLOW_MENU(25),
    MENU_ACTION_ITEM(26),
    COLOR_PICKER(28)
}

public class ComponentTypeSerializer : CodeEnumSerializer<ComponentType>(
    ComponentType.UNKNOWN,
    ComponentType.entries.toTypedArray()
)

@Serializable(with = MessageComponentSerializer::class)
public sealed class MessageComponent {
    public abstract val type: Int
    public abstract val id: Int?
}

@Serializable
public data class ActionRow(
    @SerialName("components") public val components: List<MessageComponent>,
    @SerialName("id") public override val id: Int? = null
) : MessageComponent() {
    public constructor(component: MessageComponent) : this(listOf(component))

    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type")
    public override val type: Int = 1
}

@Serializable
public data class Button(
    @SerialName("custom_id") public val customId: String? = null,
    @SerialName("disabled") public val disabled: Boolean = false,
    @SerialName("style") public val style: ButtonStyle,
    @SerialName("label") public val label: String? = null,
    @SerialName("emoji") public val emoji: PartialEmoji? = null,
    @SerialName("url") public val url: String? = null,
    @SerialName("sku_id") public val skuId: String? = null,
    @SerialName("id") public override val id: Int? = null
) : MessageComponent() {
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type")
    public override val type: Int = 2
}

@Serializable
public data class TextSelectMenu(
    @SerialName("custom_id") public val customId: String,
    @SerialName("disabled") public val disabled: Boolean? = null,
    @SerialName("options") public val options: List<SelectOption>,
    @SerialName("placeholder") public val placeholder: String? = null,
    @SerialName("min_values") public val minValues: Int = 1,
    @SerialName("max_values") public val maxValues: Int = 1,
    @SerialName("required") public val required: Boolean? = null,
    @SerialName("id") public override val id: Int? = null
) : MessageComponent() {
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type")
    public override val type: Int = 3
}

@Serializable
public data class TextInput(
    @SerialName("custom_id") public val customId: String,
    @SerialName("label") public val label: String? = null,
    @SerialName("style") public val style: TextInputStyle = TextInputStyle.Short,
    @SerialName("placeholder") public val placeholder: String? = null,
    @SerialName("min_length") public val minLength: Int? = null,
    @SerialName("max_length") public val maxLength: Int? = null,
    @SerialName("required") public val required: Boolean = true,
    @SerialName("value") public val presetValue: String? = null,
    @SerialName("id") public override val id: Int? = null
) : MessageComponent() {
    @Deprecated("Use minLength instead.", ReplaceWith("minLength"))
    public val mindLength: Int?
        get() = minLength

    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type")
    public override val type: Int = 4
}

@Serializable(with = TextInputStyleSerializer::class)
public enum class TextInputStyle(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    Short(1),
    Paragraph(2)
}

public class TextInputStyleSerializer : CodeEnumSerializer<TextInputStyle>(
    TextInputStyle.UNKNOWN,
    TextInputStyle.entries.toTypedArray()
)

@Serializable
public data class SelectDefaultValue(
    @SerialName("id") public val id: String,
    @SerialName("type") public val type: String
) {
    public companion object {
        public const val USER: String = "user"
        public const val ROLE: String = "role"
        public const val CHANNEL: String = "channel"
    }
}

@Serializable
public data class UserSelectMenu(
    @SerialName("custom_id") public val customId: String,
    @SerialName("disabled") public val disabled: Boolean? = null,
    @SerialName("placeholder") public val placeholder: String? = null,
    @SerialName("min_values") public val minValues: Int = 1,
    @SerialName("max_values") public val maxValues: Int = 1,
    @SerialName("default_values") public val defaultValues: List<SelectDefaultValue>? = null,
    @SerialName("required") public val required: Boolean? = null,
    @SerialName("id") public override val id: Int? = null
) : MessageComponent() {
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type")
    public override val type: Int = 5
}

@Serializable
public data class RoleSelectMenu(
    @SerialName("custom_id") public val customId: String,
    @SerialName("disabled") public val disabled: Boolean? = null,
    @SerialName("placeholder") public val placeholder: String? = null,
    @SerialName("min_values") public val minValues: Int = 1,
    @SerialName("max_values") public val maxValues: Int = 1,
    @SerialName("default_values") public val defaultValues: List<SelectDefaultValue>? = null,
    @SerialName("required") public val required: Boolean? = null,
    @SerialName("id") public override val id: Int? = null
) : MessageComponent() {
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type")
    public override val type: Int = 6
}

@Serializable
public data class MentionableSelectMenu(
    @SerialName("custom_id") public val customId: String,
    @SerialName("disabled") public val disabled: Boolean? = null,
    @SerialName("placeholder") public val placeholder: String? = null,
    @SerialName("min_values") public val minValues: Int = 1,
    @SerialName("max_values") public val maxValues: Int = 1,
    @SerialName("default_values") public val defaultValues: List<SelectDefaultValue>? = null,
    @SerialName("required") public val required: Boolean? = null,
    @SerialName("id") public override val id: Int? = null
) : MessageComponent() {
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type")
    public override val type: Int = 7
}

@Serializable
public data class ChannelSelectMenu(
    @SerialName("custom_id") public val customId: String,
    @SerialName("disabled") public val disabled: Boolean? = null,
    @SerialName("channel_types") public val channelTypes: List<ChannelType>? = null,
    @SerialName("placeholder") public val placeholder: String? = null,
    @SerialName("min_values") public val minValues: Int = 1,
    @SerialName("max_values") public val maxValues: Int = 1,
    @SerialName("default_values") public val defaultValues: List<SelectDefaultValue>? = null,
    @SerialName("required") public val required: Boolean? = null,
    @SerialName("id") public override val id: Int? = null
) : MessageComponent() {
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type")
    public override val type: Int = 8
}

@Serializable
public data class Section(
    @SerialName("components") public val components: List<MessageComponent>,
    @SerialName("accessory") public val accessory: MessageComponent,
    @SerialName("id") public override val id: Int? = null
) : MessageComponent() {
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type")
    public override val type: Int = 9
}

@Serializable
public data class TextDisplay(
    @SerialName("content") public val content: String,
    @SerialName("id") public override val id: Int? = null
) : MessageComponent() {
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type")
    public override val type: Int = 10
}

@Serializable
public data class ContentScanMetadata(
    @SerialName("flags") public val flags: Int = 0
) {
    public companion object {
        public const val IS_EXPLICIT_CONTENT: Int = 1 shl 0
        public const val IS_GORE_CONTENT: Int = 1 shl 1
        public const val IS_SELF_HARM_CONTENT: Int = 1 shl 2
    }
}

@Serializable
public data class UnfurledMediaItem(
    @SerialName("url") public val url: String,
    @SerialName("proxy_url") public val proxyUrl: String? = null,
    @SerialName("height") public val height: Int? = null,
    @SerialName("width") public val width: Int? = null,
    @SerialName("placeholder") public val placeholder: String? = null,
    @SerialName("placeholder_version") public val placeholderVersion: Int? = null,
    @SerialName("content_type") public val contentType: String? = null,
    @SerialName("flags") public val flags: Int? = null,
    @SerialName("content_scan_metadata") public val contentScanMetadata: ContentScanMetadata? = null,
    @SerialName("attachment_id") public val attachmentId: String? = null
) {
    public companion object {
        public const val IS_ANIMATED: Int = 1 shl 0
    }
}

@Serializable(with = ThumbnailSizeSerializer::class)
public enum class ThumbnailSize(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    LARGE_RESPONSIVE(0),
    LARGE(1),
    MEDIUM_RESPONSIVE(2),
    MEDIUM(3),
    SMALL(4)
}

public class ThumbnailSizeSerializer : CodeEnumSerializer<ThumbnailSize>(
    ThumbnailSize.UNKNOWN,
    ThumbnailSize.entries.toTypedArray()
)

@Serializable
public data class Thumbnail(
    @SerialName("media") public val media: UnfurledMediaItem,
    @SerialName("description") public val description: String? = null,
    @SerialName("spoiler") public val spoiler: Boolean = false,
    @SerialName("size") public val size: ThumbnailSize? = null,
    @SerialName("id") public override val id: Int? = null
) : MessageComponent() {
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type")
    public override val type: Int = 11
}

@Serializable
public data class MediaGalleryItem(
    @SerialName("media") public val media: UnfurledMediaItem,
    @SerialName("description") public val description: String? = null,
    @SerialName("spoiler") public val spoiler: Boolean = false
)

@Serializable
public data class MediaGallery(
    @SerialName("items") public val items: List<MediaGalleryItem>,
    @SerialName("id") public override val id: Int? = null
) : MessageComponent() {
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type")
    public override val type: Int = 12
}

@Serializable
public data class FileComponent(
    @SerialName("file") public val file: UnfurledMediaItem,
    @SerialName("spoiler") public val spoiler: Boolean = false,
    @SerialName("name") public val name: String? = null,
    @SerialName("size") public val size: Int? = null,
    @SerialName("id") public override val id: Int? = null
) : MessageComponent() {
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type")
    public override val type: Int = 13
}

@Serializable(with = SeparatorSpacingSerializer::class)
public enum class SeparatorSpacing(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    SMALL(1),
    LARGE(2)
}

public class SeparatorSpacingSerializer : CodeEnumSerializer<SeparatorSpacing>(
    SeparatorSpacing.UNKNOWN,
    SeparatorSpacing.entries.toTypedArray()
)

@Serializable
public data class Separator(
    @SerialName("divider") public val divider: Boolean = true,
    @SerialName("spacing") public val spacing: SeparatorSpacing = SeparatorSpacing.SMALL,
    @SerialName("id") public override val id: Int? = null
) : MessageComponent() {
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type")
    public override val type: Int = 14
}

@Serializable
public data class Container(
    @SerialName("components") public val components: List<MessageComponent>,
    @SerialName("accent_color") public val accentColor: Color? = null,
    @SerialName("spoiler") public val spoiler: Boolean = false,
    @SerialName("id") public override val id: Int? = null
) : MessageComponent() {
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type")
    public override val type: Int = 17
}

@Serializable
public data class Label(
    @SerialName("label") public val label: String,
    @SerialName("description") public val description: String? = null,
    @SerialName("component") public val component: MessageComponent,
    @SerialName("id") public override val id: Int? = null
) : MessageComponent() {
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type")
    public override val type: Int = 18
}

@Serializable
public data class FileUpload(
    @SerialName("custom_id") public val customId: String,
    @SerialName("min_values") public val minValues: Int? = null,
    @SerialName("max_values") public val maxValues: Int? = null,
    @SerialName("required") public val required: Boolean? = null,
    @SerialName("file_types") public val fileTypes: List<String>? = null,
    @SerialName("id") public override val id: Int? = null
) : MessageComponent() {
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type")
    public override val type: Int = 19
}

@Serializable
public data class RadioGroupOption(
    @SerialName("value") public val value: String,
    @SerialName("label") public val label: String,
    @SerialName("description") public val description: String? = null,
    @SerialName("default") public val default: Boolean = false
)

@Serializable
public data class RadioGroup(
    @SerialName("custom_id") public val customId: String,
    @SerialName("options") public val options: List<RadioGroupOption>,
    @SerialName("required") public val required: Boolean? = null,
    @SerialName("id") public override val id: Int? = null
) : MessageComponent() {
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type")
    public override val type: Int = 21
}

@Serializable
public data class CheckboxGroupOption(
    @SerialName("value") public val value: String,
    @SerialName("label") public val label: String,
    @SerialName("description") public val description: String? = null,
    @SerialName("default") public val default: Boolean = false
)

@Serializable
public data class CheckboxGroup(
    @SerialName("custom_id") public val customId: String,
    @SerialName("options") public val options: List<CheckboxGroupOption>,
    @SerialName("min_values") public val minValues: Int? = null,
    @SerialName("max_values") public val maxValues: Int? = null,
    @SerialName("required") public val required: Boolean? = null,
    @SerialName("id") public override val id: Int? = null
) : MessageComponent() {
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type")
    public override val type: Int = 22
}

@Serializable
public data class Checkbox(
    @SerialName("custom_id") public val customId: String,
    @SerialName("default") public val default: Boolean = false,
    @SerialName("id") public override val id: Int? = null
) : MessageComponent() {
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type")
    public override val type: Int = 23
}

@Serializable
public data class CollapsibleItem(
    @SerialName("label") public val label: String,
    @SerialName("description") public val description: String? = null,
    @SerialName("expanded") public val expanded: Boolean = false,
    @SerialName("components") public val components: List<MessageComponent>
)

@Serializable
public data class Collapsible(
    @SerialName("items") public val items: List<CollapsibleItem>,
    @SerialName("id") public override val id: Int? = null
) : MessageComponent() {
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type")
    public override val type: Int = 24
}

@Serializable
public data class OverflowMenuGroup(
    @SerialName("label") public val label: String? = null,
    @SerialName("components") public val components: List<MenuActionItem>
)

@Serializable
public data class OverflowMenu(
    @SerialName("groups") public val groups: List<OverflowMenuGroup>,
    @SerialName("id") public override val id: Int? = null
) : MessageComponent() {
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type")
    public override val type: Int = 25
}

@Serializable(with = MenuActionItemStyleSerializer::class)
public enum class MenuActionItemStyle(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    DEFAULT(1),
    DANGER(2),
    LINK(3)
}

public class MenuActionItemStyleSerializer : CodeEnumSerializer<MenuActionItemStyle>(
    MenuActionItemStyle.UNKNOWN,
    MenuActionItemStyle.entries.toTypedArray()
)

@Serializable
public data class MenuActionItem(
    @SerialName("custom_id") public val customId: String? = null,
    @SerialName("label") public val label: String,
    @SerialName("style") public val style: MenuActionItemStyle = MenuActionItemStyle.DEFAULT,
    @SerialName("description") public val description: String? = null,
    @SerialName("url") public val url: String? = null,
    @SerialName("emoji") public val emoji: PartialEmoji? = null,
    @SerialName("disabled") public val disabled: Boolean = false,
    @SerialName("id") public override val id: Int? = null
) : MessageComponent() {
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type")
    public override val type: Int = 26
}

@Serializable
public data class ColorPicker(
    @SerialName("custom_id") public val customId: String,
    @SerialName("required") public val required: Boolean? = null,
    @SerialName("default") public val default: Color? = null,
    @SerialName("id") public override val id: Int? = null
) : MessageComponent() {
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type")
    public override val type: Int = 28
}

@Serializable(with = UnknownComponentSerializer::class)
public data class UnknownComponent(
    public override val type: Int,
    public val data: JsonObject = JsonObject(emptyMap()),
    public override val id: Int? = data["id"]?.jsonPrimitive?.intOrNull
) : MessageComponent()

public object UnknownComponentSerializer : KSerializer<UnknownComponent> {
    override val descriptor: SerialDescriptor = buildClassSerialDescriptor("UnknownComponent")

    override fun deserialize(decoder: Decoder): UnknownComponent {
        val jsonDecoder = decoder as? JsonDecoder ?: error("Can be deserialized only by JSON")
        val jsonObject = jsonDecoder.decodeJsonElement().jsonObject
        val type = jsonObject["type"]?.jsonPrimitive?.intOrNull ?: -1
        val id = jsonObject["id"]?.jsonPrimitive?.intOrNull
        return UnknownComponent(type, jsonObject, id)
    }

    override fun serialize(encoder: Encoder, value: UnknownComponent) {
        val jsonEncoder = encoder as? JsonEncoder ?: error("Can be serialized only by JSON")
        jsonEncoder.encodeJsonElement(value.data)
    }
}

@Serializable(with = ButtonStyleSerializer::class)
public enum class ButtonStyle(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    Primary(1),
    Secondary(2),
    Success(3),
    Danger(4),
    Link(5),
    Premium(6)
}

public class ButtonStyleSerializer : CodeEnumSerializer<ButtonStyle>(
    ButtonStyle.UNKNOWN,
    ButtonStyle.entries.toTypedArray()
)

@Serializable
public data class SelectOption(
    @SerialName("label") public val label: String,
    @SerialName("value") public val value: String,
    @SerialName("description") public val description: String? = null,
    @SerialName("emoji") public val emoji: PartialEmoji? = null,
    @SerialName("default") public val default: Boolean = false
)
