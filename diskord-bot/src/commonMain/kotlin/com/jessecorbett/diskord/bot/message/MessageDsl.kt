package com.jessecorbett.diskord.bot.message

import com.jessecorbett.diskord.DiskordDsl
import com.jessecorbett.diskord.api.channel.AllowedMentions
import com.jessecorbett.diskord.api.channel.CreateMessage
import com.jessecorbett.diskord.api.channel.Embed
import com.jessecorbett.diskord.api.channel.EmbedAuthor
import com.jessecorbett.diskord.api.channel.EmbedField
import com.jessecorbett.diskord.api.channel.EmbedFooter
import com.jessecorbett.diskord.api.channel.EmbedImage
import com.jessecorbett.diskord.api.common.ActionRow
import com.jessecorbett.diskord.api.common.Button
import com.jessecorbett.diskord.api.common.ButtonStyle
import com.jessecorbett.diskord.api.common.ChannelSelectMenu
import com.jessecorbett.diskord.api.common.ChannelType
import com.jessecorbett.diskord.api.common.Color
import com.jessecorbett.diskord.api.common.MentionableSelectMenu
import com.jessecorbett.diskord.api.common.MessageComponent
import com.jessecorbett.diskord.api.common.PartialEmoji
import com.jessecorbett.diskord.api.common.RoleSelectMenu
import com.jessecorbett.diskord.api.common.SelectOption
import com.jessecorbett.diskord.api.common.TextInput
import com.jessecorbett.diskord.api.common.TextInputStyle
import com.jessecorbett.diskord.api.common.TextSelectMenu
import com.jessecorbett.diskord.api.common.UserSelectMenu
import com.jessecorbett.diskord.api.interaction.callback.ChannelMessageWithSource
import com.jessecorbett.diskord.api.interaction.callback.CreateModalResult
import com.jessecorbett.diskord.api.interaction.callback.InteractionCommandCallbackDataFlag
import com.jessecorbett.diskord.api.interaction.callback.InteractionCommandCallbackDataFlags
import com.jessecorbett.diskord.api.interaction.callback.UpdateMessage
import com.jessecorbett.diskord.api.webhook.CreateWebhookMessage
import com.jessecorbett.diskord.api.webhook.PatchWebhookMessage

/**
 * Type-safe DSL builder for messages sent in interaction responses, follow-ups, edits, or channels.
 */
@DiskordDsl
public class MessageBuilder {
    public var content: String? = null
    public var tts: Boolean = false
    public var allowedMentions: AllowedMentions? = null
    public var flags: InteractionCommandCallbackDataFlags = InteractionCommandCallbackDataFlags.NONE

    private val embeds: MutableList<Embed> = mutableListOf()
    private val components: MutableList<MessageComponent> = mutableListOf()

    /**
     * Marks this interaction response as ephemeral (visible only to the invoking user).
     */
    public fun ephemeral(enabled: Boolean = true) {
        flags = if (enabled) {
            flags + InteractionCommandCallbackDataFlag.EPHEMERAL
        } else {
            flags - InteractionCommandCallbackDataFlag.EPHEMERAL
        }
    }

    public fun suppressEmbeds(enabled: Boolean = true) {
        flags = if (enabled) {
            flags + InteractionCommandCallbackDataFlag.SUPPRESS_EMBEDS
        } else {
            flags - InteractionCommandCallbackDataFlag.SUPPRESS_EMBEDS
        }
    }

    public fun suppressNotifications(enabled: Boolean = true) {
        flags = if (enabled) {
            flags + InteractionCommandCallbackDataFlag.SUPPRESS_NOTIFICATIONS
        } else {
            flags - InteractionCommandCallbackDataFlag.SUPPRESS_NOTIFICATIONS
        }
    }

    public fun embed(block: EmbedBuilder.() -> Unit) {
        embeds += EmbedBuilder().apply(block).build()
    }

    public fun components(block: ComponentsBuilder.() -> Unit) {
        components += ComponentsBuilder().apply(block).build()
    }

    public fun actionRow(block: ActionRowBuilder.() -> Unit) {
        components += ActionRowBuilder().apply(block).build()
    }

    public fun toCallbackData(): ChannelMessageWithSource.Data = ChannelMessageWithSource.Data(
        tts = tts,
        content = content,
        embeds = embeds.toList(),
        allowedMentions = allowedMentions,
        flags = flags,
        components = components.toList()
    )

    public fun toUpdateData(): UpdateMessage.Data = UpdateMessage.Data(
        tts = tts,
        content = content,
        embeds = embeds.toList(),
        allowedMentions = allowedMentions,
        flags = flags,
        components = components.toList()
    )

    public fun toPatchWebhookMessage(): PatchWebhookMessage = PatchWebhookMessage(
        content = content,
        embeds = embeds.takeIf { it.isNotEmpty() },
        allowedMentions = allowedMentions,
        components = components.takeIf { it.isNotEmpty() },
        flags = flags.takeIf { it != InteractionCommandCallbackDataFlags.NONE }
    )

    public fun toFollowUpMessage(): CreateWebhookMessage = CreateWebhookMessage(
        content = content,
        useTTS = tts,
        embeds = embeds.toList(),
        allowedMentions = allowedMentions ?: AllowedMentions.ALL,
        components = components.toList(),
        flags = flags.takeIf { it != InteractionCommandCallbackDataFlags.NONE }
    )

    public fun toCreateMessage(): CreateMessage = CreateMessage(
        content = content.orEmpty(),
        tts = tts,
        embeds = embeds.toList(),
        allowedMentions = allowedMentions ?: AllowedMentions.ALL,
        messageComponents = components.takeIf { it.isNotEmpty() },
        flags = flags.value.takeIf { it != 0 }
    )
}

@DiskordDsl
public class EmbedBuilder {
    public var title: String? = null
    public var description: String? = null
    public var url: String? = null
    public var timestamp: String? = null
    public var color: Color? = null

    private var footer: EmbedFooter? = null
    private var image: EmbedImage? = null
    private var thumbnail: EmbedImage? = null
    private var author: EmbedAuthor? = null
    private val fields: MutableList<EmbedField> = mutableListOf()

    public fun footer(text: String, iconUrl: String? = null) {
        footer = EmbedFooter(text = text, iconUrl = iconUrl)
    }

    public fun image(url: String) {
        image = EmbedImage(url = url)
    }

    public fun thumbnail(url: String) {
        thumbnail = EmbedImage(url = url)
    }

    public fun author(name: String, url: String? = null, iconUrl: String? = null) {
        author = EmbedAuthor(name = name, authorUrl = url, authorImageUrl = iconUrl)
    }

    public fun field(name: String, value: String, inline: Boolean = false) {
        fields += EmbedField(name = name, value = value, inline = inline)
    }

    public fun build(): Embed = Embed(
        title = title,
        description = description,
        url = url,
        timestamp = timestamp,
        color = color,
        footer = footer,
        image = image,
        thumbnail = thumbnail,
        author = author,
        fields = fields.toMutableList()
    )
}

@DiskordDsl
public class ComponentsBuilder {
    private val rows: MutableList<MessageComponent> = mutableListOf()

    public fun actionRow(block: ActionRowBuilder.() -> Unit) {
        rows += ActionRowBuilder().apply(block).build()
    }

    public fun build(): List<MessageComponent> = rows.toList()
}

@DiskordDsl
public class ActionRowBuilder {
    private val items: MutableList<MessageComponent> = mutableListOf()

    public fun button(
        customId: String,
        label: String? = null,
        style: ButtonStyle = ButtonStyle.Primary,
        emoji: PartialEmoji? = null,
        disabled: Boolean = false
    ) {
        items += Button(
            customId = customId,
            label = label,
            style = style,
            emoji = emoji,
            disabled = disabled
        )
    }

    public fun linkButton(
        url: String,
        label: String? = null,
        emoji: PartialEmoji? = null,
        disabled: Boolean = false
    ) {
        items += Button(
            url = url,
            label = label,
            style = ButtonStyle.Link,
            emoji = emoji,
            disabled = disabled
        )
    }

    public fun stringSelect(
        customId: String,
        placeholder: String? = null,
        minValues: Int = 1,
        maxValues: Int = 1,
        disabled: Boolean = false,
        block: SelectOptionsBuilder.() -> Unit
    ) {
        items += TextSelectMenu(
            customId = customId,
            options = SelectOptionsBuilder().apply(block).build(),
            placeholder = placeholder,
            minValues = minValues,
            maxValues = maxValues,
            disabled = disabled
        )
    }

    public fun userSelect(
        customId: String,
        placeholder: String? = null,
        minValues: Int = 1,
        maxValues: Int = 1,
        disabled: Boolean = false
    ) {
        items += UserSelectMenu(
            customId = customId,
            placeholder = placeholder,
            minValues = minValues,
            maxValues = maxValues,
            disabled = disabled
        )
    }

    public fun roleSelect(
        customId: String,
        placeholder: String? = null,
        minValues: Int = 1,
        maxValues: Int = 1,
        disabled: Boolean = false
    ) {
        items += RoleSelectMenu(
            customId = customId,
            placeholder = placeholder,
            minValues = minValues,
            maxValues = maxValues,
            disabled = disabled
        )
    }

    public fun mentionableSelect(
        customId: String,
        placeholder: String? = null,
        minValues: Int = 1,
        maxValues: Int = 1,
        disabled: Boolean = false
    ) {
        items += MentionableSelectMenu(
            customId = customId,
            placeholder = placeholder,
            minValues = minValues,
            maxValues = maxValues,
            disabled = disabled
        )
    }

    public fun channelSelect(
        customId: String,
        channelTypes: List<ChannelType>? = null,
        placeholder: String? = null,
        minValues: Int = 1,
        maxValues: Int = 1,
        disabled: Boolean = false
    ) {
        items += ChannelSelectMenu(
            customId = customId,
            channelTypes = channelTypes,
            placeholder = placeholder,
            minValues = minValues,
            maxValues = maxValues,
            disabled = disabled
        )
    }

    public fun build(): ActionRow = ActionRow(components = items.toList())
}

@DiskordDsl
public class SelectOptionsBuilder {
    private val options: MutableList<SelectOption> = mutableListOf()

    public fun option(
        label: String,
        value: String = label,
        description: String? = null,
        emoji: PartialEmoji? = null,
        default: Boolean = false
    ) {
        options += SelectOption(
            label = label,
            value = value,
            description = description,
            emoji = emoji,
            default = default
        )
    }

    public fun build(): List<SelectOption> = options.toList()
}

/**
 * Type-safe handle to a modal text input field created in a [ModalBuilder].
 */
public data class ModalFieldKey(public val customId: String)

@DiskordDsl
public class ModalBuilder(
    public val customId: String,
    public var title: String
) {
    private val rows: MutableList<ActionRow> = mutableListOf()

    public fun shortText(
        customId: String,
        label: String,
        placeholder: String? = null,
        required: Boolean = true,
        minLength: Int? = null,
        maxLength: Int? = null,
        value: String? = null
    ): ModalFieldKey {
        rows += ActionRow(
            TextInput(
                customId = customId,
                label = label,
                style = TextInputStyle.Short,
                placeholder = placeholder,
                required = required,
                minLength = minLength,
                maxLength = maxLength,
                presetValue = value
            )
        )
        return ModalFieldKey(customId)
    }

    public fun paragraphText(
        customId: String,
        label: String,
        placeholder: String? = null,
        required: Boolean = true,
        minLength: Int? = null,
        maxLength: Int? = null,
        value: String? = null
    ): ModalFieldKey {
        rows += ActionRow(
            TextInput(
                customId = customId,
                label = label,
                style = TextInputStyle.Paragraph,
                placeholder = placeholder,
                required = required,
                minLength = minLength,
                maxLength = maxLength,
                presetValue = value
            )
        )
        return ModalFieldKey(customId)
    }

    public fun build(): CreateModalResult.Data = CreateModalResult.Data(
        customId = customId,
        modalTitle = title,
        components = rows.toList()
    )
}
