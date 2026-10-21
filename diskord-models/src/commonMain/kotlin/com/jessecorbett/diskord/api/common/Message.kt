package com.jessecorbett.diskord.api.common

import com.jessecorbett.diskord.api.channel.Embed
import com.jessecorbett.diskord.api.interaction.InteractionType
import com.jessecorbett.diskord.internal.CodeEnum
import com.jessecorbett.diskord.internal.CodeEnumSerializer
import com.jessecorbett.diskord.internal.MessageComponentSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.KSerializer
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

@Serializable
public data class Message(
    @SerialName("id") val id: String,
    @SerialName("channel_id") val channelId: String,
    @SerialName("guild_id") val guildId: String? = null,
    @SerialName("author") val author: User,
    @SerialName("member") val partialMember: GuildMember? = null,
    @SerialName("content") val content: String,
    @SerialName("timestamp") val sentAt: String,
    @SerialName("edited_timestamp") val editedAt: String?,
    @SerialName("tts") val isTTS: Boolean,
    @SerialName("mention_everyone") val mentionsEveryone: Boolean,
    @SerialName("mentions") val usersMentioned: List<User> = emptyList(),
    @SerialName("mention_roles") val rolesIdsMentioned: List<String> = emptyList(),
    @SerialName("attachments") val attachments: List<Attachment> = emptyList(),
    @SerialName("embeds") val embeds: List<Embed> = emptyList(),
    @SerialName("reactions") val reactions: List<Reaction> = emptyList(),
    @SerialName("nonce") val validationNonce: String? = null,
    @SerialName("pinned") val isPinned: Boolean,
    @SerialName("webhook_id") val webhookId: String? = null,
    @SerialName("type") val type: MessageType,
    @SerialName("activity") val activity: MessageActivity? = null,
    @SerialName("application") val application: MessageApplication? = null,
    @SerialName("message_reference") val reference: MessageReference? = null,
    @SerialName("flags") val flags: Int? = null,
    @SerialName("interaction") val interaction: MessageInteraction? = null,
    @SerialName("thread") val thread: Channel? = null,
    @SerialName("components") val components: List<MessageComponent> = emptyList(),
    @SerialName("sticker_items") val stickerList: List<PartialSticker> = emptyList(),
    @SerialName("poll") val poll: Poll? = null,
    @SerialName("interaction_metadata") val interactionMetadata: InteractionMetadata? = null,
    @SerialName("role_subscription_data") val roleSubscriptionData: RoleSubscriptionData? = null,
    @SerialName("message_snapshots") val messageSnapshots: List<MessageSnapshot> = emptyList(),
    @SerialName("referenced_message") val referencedMessage: Message? = null,
    @SerialName("mention_channels") val mentionChannels: List<ChannelMention> = emptyList(),
    @SerialName("position") val position: Int? = null,
)

@Serializable(with = MessageTypeSerializer::class)
public enum class MessageType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    DEFAULT(0),
    RECIPIENT_ADD(1),
    RECIPIENT_REMOVE(2),
    CALL(3),
    CHANNEL_NAME_CHANGE(4),
    CHANNEL_ICON_CHANGE(5),
    CHANNEL_PINNED_MESSAGE(6),
    GUILD_MEMBER_JOIN(7),
    USER_PREMIUM_GUILD_SUBSCRIPTION(8),
    USER_PREMIUM_GUILD_SUBSCRIPTION_TIER_1(9),
    USER_PREMIUM_GUILD_SUBSCRIPTION_TIER_2(10),
    USER_PREMIUM_GUILD_SUBSCRIPTION_TIER_3(11),
    CHANNEL_FOLLOW_ADD(12),
    GUILD_DISCOVERY_DISQUALIFIED(14),
    GUILD_DISCOVERY_REQUALIFIED(15),
    GUILD_DISCOVERY_GRACE_PERIOD_INITIAL_WARNING(16),
    GUILD_DISCOVERY_GRACE_PERIOD_FINAL_WARNING(17),
    THREAD_CREATED(18),
    REPLY(19),
    APPLICATION_COMMAND(20),
    THREAD_STARTER_MESSAGE(21),
    GUILD_INVITE_REMINDER(22),
    CONTEXT_MENU_COMMAND(23),
    AUTO_MODERATION_ACTION(24),
    ROLE_SUBSCRIPTION_PURCHASE(25),
    INTERACTION_PREMIUM_UPSELL(26),
    STAGE_START(27),
    STAGE_END(28),
    STAGE_SPEAKER(29),
    STAGE_TOPIC(31),
    GUILD_APPLICATION_PREMIUM_SUBSCRIPTION(32),
    GUILD_INCIDENT_ALERT_MODE_ENABLED(36),
    GUILD_INCIDENT_ALERT_MODE_DISABLED(37),
    GUILD_INCIDENT_REPORT_RAID(38),
    GUILD_INCIDENT_REPORT_FALSE_ALARM(39),
    PURCHASE_NOTIFICATION(44),
    POLL_RESULT(46)
}

public class MessageTypeSerializer : CodeEnumSerializer<MessageType>(MessageType.UNKNOWN, MessageType.entries.toTypedArray())

@Serializable
public data class Poll(
    @SerialName("question") val question: PollMedia,
    @SerialName("answers") val answers: List<PollAnswer>,
    @SerialName("expiry") val expiry: String? = null,
    @SerialName("allow_multiselect") val allowMultiselect: Boolean = false,
    @SerialName("layout_type") val layoutType: Int = 1,
    @SerialName("results") val results: PollResults? = null
)

@Serializable
public data class PollMedia(
    @SerialName("text") val text: String? = null,
    @SerialName("emoji") val emoji: PartialEmoji? = null
)

@Serializable
public data class PollAnswer(
    @SerialName("answer_id") val answerId: Int,
    @SerialName("poll_media") val pollMedia: PollMedia
)

@Serializable
public data class PollResults(
    @SerialName("is_finalized") val isFinalized: Boolean = false,
    @SerialName("answer_counts") val answerCounts: List<PollAnswerCount> = emptyList()
)

@Serializable
public data class PollAnswerCount(
    @SerialName("id") val id: Int,
    @SerialName("count") val count: Int,
    @SerialName("me_voted") val meVoted: Boolean = false
)

@Serializable
public data class InteractionMetadata(
    @SerialName("id") val id: String,
    @SerialName("type") val type: InteractionType,
    @SerialName("user") val user: User,
    @SerialName("authorizing_integration_owners") val authorizingIntegrationOwners: Map<String, String> = emptyMap(),
    @SerialName("original_response_message_id") val originalResponseMessageId: String? = null,
    @SerialName("interacted_message_id") val interactedMessageId: String? = null
)

@Serializable
public data class RoleSubscriptionData(
    @SerialName("role_subscription_listing_id") val roleSubscriptionListingId: String,
    @SerialName("tier_name") val tierName: String,
    @SerialName("total_months_subscribed") val totalMonthsSubscribed: Int,
    @SerialName("is_renewal") val isRenewal: Boolean
)

@Serializable
public data class MessageActivity(
    @SerialName("type") val type: MessageActivityType,
    @SerialName("party_id") val partyId: String? = null
)

@Serializable(with = MessageActivityTypeSerializer::class)
public enum class MessageActivityType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    JOIN(1),
    SPECTATE(2),
    LISTEN(3),
    JOIN_REQUEST(5)
}

public class MessageActivityTypeSerializer : CodeEnumSerializer<MessageActivityType>(MessageActivityType.UNKNOWN, MessageActivityType.values())

@Serializable
public data class MessageApplication(
    @SerialName("id") val id: String,
    @SerialName("cover_image") val coverImage: String? = null,
    @SerialName("description") val description: String,
    @SerialName("icon") val icon: String?,
    @SerialName("name") val name: String
)

@Serializable(with = MessageReferenceTypeSerializer::class)
public enum class MessageReferenceType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    DEFAULT(0),
    FORWARD(1)
}

public class MessageReferenceTypeSerializer : CodeEnumSerializer<MessageReferenceType>(
    MessageReferenceType.UNKNOWN,
    MessageReferenceType.entries.toTypedArray()
)

@Serializable
public data class MessageReference(
    @SerialName("type") val type: MessageReferenceType? = null,
    @SerialName("message_id") val messageId: String? = null,
    @SerialName("channel_id") val channelId: String? = null,
    @SerialName("guild_id") val guildId: String? = null,
    @SerialName("fail_if_not_exists") val failIfNotExists: Boolean? = null
)

@Serializable
public data class ChannelMention(
    @SerialName("id") val id: String,
    @SerialName("guild_id") val guildId: String,
    @SerialName("type") val type: ChannelType,
    @SerialName("name") val name: String
)

@Serializable
public data class MessageSnapshot(
    @SerialName("message") val message: MessageSnapshotData
)

@Serializable
public data class MessageSnapshotData(
    @SerialName("type") val type: MessageType? = null,
    @SerialName("content") val content: String = "",
    @SerialName("embeds") val embeds: List<Embed> = emptyList(),
    @SerialName("attachments") val attachments: List<Attachment> = emptyList(),
    @SerialName("timestamp") val timestamp: String? = null,
    @SerialName("edited_timestamp") val editedTimestamp: String? = null,
    @SerialName("flags") val flags: Int? = null,
    @SerialName("mentions") val mentions: List<User> = emptyList(),
    @SerialName("mention_roles") val mentionRoles: List<String> = emptyList(),
    @SerialName("sticker_items") val stickerItems: List<PartialSticker> = emptyList(),
    @SerialName("components") val components: List<MessageComponent> = emptyList()
)

@Serializable
public data class MessagePin(
    @SerialName("pinned_at") val pinnedAt: String,
    @SerialName("message") val message: Message
)

@Serializable
public data class PinnedMessages(
    @SerialName("items") val items: List<MessagePin>,
    @SerialName("has_more") val hasMore: Boolean
)

/**
 * The interaction that triggered this message, if the original interaction does not have a message of its own
 * So MessageComponent interactions don't have this property, since they require an existing message
 *
 * https://discord.com/developers/docs/interactions/receiving-and-responding#message-interaction-object
 */
@Serializable
public data class MessageInteraction(
    @SerialName("id") val id: String,
    @SerialName("type") val type: InteractionType,
    @SerialName("name") val commandName: String,
    @SerialName("user") val invokingUser: User,
    @SerialName("member") val guildMember: GuildMember? = null
)

@Serializable(with = MessageComponentSerializer::class)
public sealed class MessageComponent {
    public abstract val type: Int
}

@Serializable
public data class ActionRow(
    @SerialName("components") public val components: List<MessageComponent>
) : MessageComponent() {
    public constructor(component: MessageComponent) : this(listOf(component))

    override val type: Int = 1
}

@Serializable
public data class Button(
    @SerialName("custom_id") public val customId: String? = null,
    @SerialName("disabled") public val disabled: Boolean = false,
    @SerialName("style") public val style: ButtonStyle,
    @SerialName("label") public val label: String? = null,
    @SerialName("emoji") public val emoji: PartialEmoji? = null,
    @SerialName("url") public val url: String? = null
) : MessageComponent() {
    override val type: Int = 2
}

@Serializable
public data class TextSelectMenu(
    @SerialName("custom_id") public val customId: String,
    @SerialName("disabled") public val disabled: Boolean = false,
    @SerialName("options") public val options: List<SelectOption>,
    @SerialName("placeholder") public val placeholder: String? = null,
    @SerialName("min_values") public val minValues: Int = 1,
    @SerialName("max_values") public val maxValues: Int = 1
) : MessageComponent() {
    override val type: Int = 3
}

@Serializable
public data class TextInput(
    @SerialName("custom_id") public val customId: String,
    @SerialName("disabled") public val disabled: Boolean = false,
    @SerialName("label") public val label: String,
    @SerialName("style") public val style: TextInputStyle = TextInputStyle.Short,
    @SerialName("placeholder") public val placeholder: String? = null,
    @SerialName("min_length") public val mindLength: Int = 0,
    @SerialName("max_length") public val maxLength: Int = 4000,
    @SerialName("required") public val required: Boolean = true,
    @SerialName("value") public val presetValue: String? = null
) : MessageComponent() {
    override val type: Int = 4
}

@Serializable(with = TextInputStyleSerializer::class)
public enum class TextInputStyle(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    Short(1),
    Paragraph(2)
}

public class TextInputStyleSerializer : CodeEnumSerializer<TextInputStyle>(TextInputStyle.UNKNOWN, TextInputStyle.values())

@Serializable
public data class UserSelectMenu(
    @SerialName("custom_id") public val customId: String,
    @SerialName("disabled") public val disabled: Boolean = false,
    @SerialName("placeholder") public val placeholder: String? = null,
    @SerialName("min_values") public val minValues: Int = 1,
    @SerialName("max_values") public val maxValues: Int = 1
) : MessageComponent() {
    override val type: Int = 5
}

@Serializable
public data class RoleSelectMenu(
    @SerialName("custom_id") public val customId: String,
    @SerialName("disabled") public val disabled: Boolean = false,
    @SerialName("placeholder") public val placeholder: String? = null,
    @SerialName("min_values") public val minValues: Int = 1,
    @SerialName("max_values") public val maxValues: Int = 1,
) : MessageComponent() {
    override val type: Int = 6
}

@Serializable
public data class MentionableSelectMenu(
    @SerialName("custom_id") public val customId: String,
    @SerialName("disabled") public val disabled: Boolean = false,
    @SerialName("placeholder") public val placeholder: String? = null,
    @SerialName("min_values") public val minValues: Int = 1,
    @SerialName("max_values") public val maxValues: Int = 1,
) : MessageComponent() {
    override val type: Int = 7
}

@Serializable
public data class ChannelSelectMenu(
    @SerialName("custom_id") public val customId: String,
    @SerialName("disabled") public val disabled: Boolean = false,
    @SerialName("channel_types") public val channelTypes: List<ChannelType> = ChannelType.values().toList(),
    @SerialName("placeholder") public val placeholder: String? = null,
    @SerialName("min_values") public val minValues: Int = 1,
    @SerialName("max_values") public val maxValues: Int = 1,
) : MessageComponent() {
    override val type: Int = 8
}

@Serializable(with = UnknownComponentSerializer::class)
public data class UnknownComponent(
    override val type: Int,
    val data: JsonObject = JsonObject(emptyMap())
) : MessageComponent()

public object UnknownComponentSerializer : KSerializer<UnknownComponent> {
    override val descriptor: SerialDescriptor = buildClassSerialDescriptor("UnknownComponent")

    override fun deserialize(decoder: Decoder): UnknownComponent {
        val jsonDecoder = decoder as? JsonDecoder ?: error("Can be deserialized only by JSON")
        val jsonObject = jsonDecoder.decodeJsonElement().jsonObject
        val type = jsonObject["type"]?.jsonPrimitive?.intOrNull ?: -1
        return UnknownComponent(type, jsonObject)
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

public class ButtonStyleSerializer : CodeEnumSerializer<ButtonStyle>(ButtonStyle.UNKNOWN, ButtonStyle.values())

@Serializable
public data class SelectOption(
    @SerialName("label") public val label: String,
    @SerialName("value") public val value: String,
    @SerialName("description") public val description: String? = null,
    @SerialName("emoji") public val emoji: PartialEmoji? = null,
    @SerialName("default") public val default: Boolean = false
)
