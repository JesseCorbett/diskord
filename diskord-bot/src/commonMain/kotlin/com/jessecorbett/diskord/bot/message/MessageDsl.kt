package com.jessecorbett.diskord.bot.message

import com.jessecorbett.diskord.DiskordDsl
import com.jessecorbett.diskord.api.channel.AllowedMentions
import com.jessecorbett.diskord.api.channel.CreateMessage
import com.jessecorbett.diskord.api.channel.CreatePoll
import com.jessecorbett.diskord.api.channel.MessageEdit
import com.jessecorbett.diskord.api.channel.PollAnswerRequest
import com.jessecorbett.diskord.api.common.ActionRow
import com.jessecorbett.diskord.api.common.Button
import com.jessecorbett.diskord.api.common.ButtonStyle
import com.jessecorbett.diskord.api.common.ChannelSelectMenu
import com.jessecorbett.diskord.api.common.ChannelType
import com.jessecorbett.diskord.api.common.Checkbox
import com.jessecorbett.diskord.api.common.CheckboxGroup
import com.jessecorbett.diskord.api.common.CheckboxGroupOption
import com.jessecorbett.diskord.api.common.Collapsible
import com.jessecorbett.diskord.api.common.CollapsibleItem
import com.jessecorbett.diskord.api.common.Color
import com.jessecorbett.diskord.api.common.ColorPicker
import com.jessecorbett.diskord.api.common.Container
import com.jessecorbett.diskord.api.common.FileComponent
import com.jessecorbett.diskord.api.common.FileData
import com.jessecorbett.diskord.api.common.FileUpload
import com.jessecorbett.diskord.api.common.Label
import com.jessecorbett.diskord.api.common.MediaGallery
import com.jessecorbett.diskord.api.common.MediaGalleryItem
import com.jessecorbett.diskord.api.common.MentionableSelectMenu
import com.jessecorbett.diskord.api.common.MenuActionItem
import com.jessecorbett.diskord.api.common.MenuActionItemStyle
import com.jessecorbett.diskord.api.common.MessageComponent
import com.jessecorbett.diskord.api.common.OverflowMenu
import com.jessecorbett.diskord.api.common.OverflowMenuGroup
import com.jessecorbett.diskord.api.common.PartialEmoji
import com.jessecorbett.diskord.api.common.PollMedia
import com.jessecorbett.diskord.api.common.RadioGroup
import com.jessecorbett.diskord.api.common.RadioGroupOption
import com.jessecorbett.diskord.api.common.RoleSelectMenu
import com.jessecorbett.diskord.api.common.Section
import com.jessecorbett.diskord.api.common.SelectDefaultValue
import com.jessecorbett.diskord.api.common.SelectOption
import com.jessecorbett.diskord.api.common.Separator
import com.jessecorbett.diskord.api.common.SeparatorSpacing
import com.jessecorbett.diskord.api.common.TextDisplay
import com.jessecorbett.diskord.api.common.TextInput
import com.jessecorbett.diskord.api.common.TextInputStyle
import com.jessecorbett.diskord.api.common.TextSelectMenu
import com.jessecorbett.diskord.api.common.Thumbnail
import com.jessecorbett.diskord.api.common.ThumbnailSize
import com.jessecorbett.diskord.api.common.UnfurledMediaItem
import com.jessecorbett.diskord.api.common.UserSelectMenu
import com.jessecorbett.diskord.api.interaction.callback.ChannelMessageWithSource
import com.jessecorbett.diskord.api.interaction.callback.CreateModalResult
import com.jessecorbett.diskord.api.interaction.callback.InteractionCommandCallbackDataFlag
import com.jessecorbett.diskord.api.interaction.callback.InteractionCommandCallbackDataFlags
import com.jessecorbett.diskord.api.interaction.callback.UpdateMessage
import com.jessecorbett.diskord.api.webhook.CreateWebhookMessage
import com.jessecorbett.diskord.api.webhook.PatchWebhookMessage

/**
 * Shared Components V2 layout builder supporting top-level message components as well as
 * nested components inside [Container] and [Collapsible] items.
 */
@DiskordDsl
public open class ComponentLayoutBuilder {
    protected val items: MutableList<MessageComponent> = mutableListOf()

    public fun text(content: String, id: Int? = null) {
        items += TextDisplay(content = content, id = id)
    }

    public fun actionRow(id: Int? = null, block: ActionRowBuilder.() -> Unit) {
        items += ActionRowBuilder(id).apply(block).build()
    }

    public fun section(id: Int? = null, block: SectionBuilder.() -> Unit) {
        items += SectionBuilder(id).apply(block).build()
    }

    public fun mediaGallery(id: Int? = null, block: MediaGalleryBuilder.() -> Unit) {
        items += MediaGalleryBuilder(id).apply(block).build()
    }

    public fun file(url: String, spoiler: Boolean = false, id: Int? = null) {
        items += FileComponent(file = UnfurledMediaItem(url = url), spoiler = spoiler, id = id)
    }

    public fun separator(
        divider: Boolean = true,
        spacing: SeparatorSpacing = SeparatorSpacing.SMALL,
        id: Int? = null
    ) {
        items += Separator(divider = divider, spacing = spacing, id = id)
    }

    public fun collapsible(id: Int? = null, block: CollapsibleBuilder.() -> Unit) {
        items += CollapsibleBuilder(id).apply(block).build()
    }

    public fun component(component: MessageComponent) {
        items += component
    }

    public fun buildComponents(): List<MessageComponent> = items.toList()
}

/**
 * Type-safe Components V2 DSL builder for messages sent in interaction responses, follow-ups, edits, or channels.
 *
 * Always sets [InteractionCommandCallbackDataFlag.IS_COMPONENTS_V2] (`1 shl 15`) and structures all message
 * content using V2 components ([text], [container], [section], [actionRow], [mediaGallery], [file], [separator],
 * [collapsible]).
 */
@DiskordDsl
public class PollBuilder(
    public var question: String,
    public var durationHours: Int = 24,
    public var allowMultiselect: Boolean = false
) {
    private val answers: MutableList<PollAnswerRequest> = mutableListOf()

    public fun answer(text: String, emoji: PartialEmoji? = null) {
        answers += PollAnswerRequest(PollMedia(text = text, emoji = emoji))
    }

    public fun build(): CreatePoll = CreatePoll(
        question = PollMedia(text = question),
        answers = answers.toList(),
        durationHours = durationHours,
        allowMultiselect = allowMultiselect
    )
}

@DiskordDsl
public class MessageBuilder : ComponentLayoutBuilder() {
    public var allowedMentions: AllowedMentions? = null
    public var flags: InteractionCommandCallbackDataFlags = InteractionCommandCallbackDataFlags.IS_COMPONENTS_V2
    public var poll: CreatePoll? = null

    private val attachedFiles: MutableList<FileData> = mutableListOf()

    /**
     * Files staged for multipart upload alongside this message.
     */
    public val attachments: List<FileData>
        get() = attachedFiles.toList()

    private val effectiveFlags: InteractionCommandCallbackDataFlags
        get() = flags + InteractionCommandCallbackDataFlag.IS_COMPONENTS_V2

    /**
     * Stages [file] for multipart upload with this message. Reference it from components via
     * `"attachment://${file.filename}"` (e.g. in [file], [mediaGallery], or [SectionBuilder.thumbnail]).
     */
    public fun attach(file: FileData) {
        attachedFiles += file
    }

    /**
     * Stages [data] for multipart upload and adds a [FileComponent] referencing `"attachment://${data.filename}"`.
     */
    public fun file(data: FileData, spoiler: Boolean = false, id: Int? = null) {
        attach(data)
        file(url = "attachment://${data.filename}", spoiler = spoiler, id = id)
    }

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

    public fun suppressNotifications(enabled: Boolean = true) {
        flags = if (enabled) {
            flags + InteractionCommandCallbackDataFlag.SUPPRESS_NOTIFICATIONS
        } else {
            flags - InteractionCommandCallbackDataFlag.SUPPRESS_NOTIFICATIONS
        }
    }

    public fun container(
        accentColor: Color? = null,
        spoiler: Boolean = false,
        id: Int? = null,
        block: ContainerBuilder.() -> Unit
    ) {
        items += ContainerBuilder(accentColor, spoiler, id).apply(block).build()
    }

    public fun poll(
        question: String,
        durationHours: Int = 24,
        allowMultiselect: Boolean = false,
        block: PollBuilder.() -> Unit
    ) {
        poll = PollBuilder(question, durationHours, allowMultiselect).apply(block).build()
    }

    public fun toCallbackData(): ChannelMessageWithSource.Data = ChannelMessageWithSource.Data(
        allowedMentions = allowedMentions,
        flags = effectiveFlags,
        components = buildComponents(),
        poll = poll
    )

    public fun toUpdateData(): UpdateMessage.Data = UpdateMessage.Data(
        allowedMentions = allowedMentions,
        flags = effectiveFlags,
        components = buildComponents()
    )

    public fun toPatchWebhookMessage(): PatchWebhookMessage = PatchWebhookMessage(
        allowedMentions = allowedMentions,
        components = buildComponents(),
        flags = effectiveFlags,
        poll = poll
    )

    public fun toFollowUpMessage(): CreateWebhookMessage = CreateWebhookMessage(
        allowedMentions = allowedMentions ?: AllowedMentions.ALL,
        components = buildComponents(),
        flags = effectiveFlags,
        poll = poll
    )

    public fun toCreateMessage(): CreateMessage = CreateMessage(
        allowedMentions = allowedMentions ?: AllowedMentions.ALL,
        messageComponents = buildComponents(),
        flags = effectiveFlags.value,
        poll = poll
    )

    public fun toMessageEdit(): MessageEdit = MessageEdit(
        allowedMentions = allowedMentions,
        components = buildComponents(),
        flags = effectiveFlags.value
    )
}

@DiskordDsl
public class ContainerBuilder(
    public var accentColor: Color? = null,
    public var spoiler: Boolean = false,
    public var id: Int? = null
) : ComponentLayoutBuilder() {
    public fun build(): Container = Container(
        components = buildComponents(),
        accentColor = accentColor,
        spoiler = spoiler,
        id = id
    )
}

@DiskordDsl
public class SectionBuilder(public var id: Int? = null) {
    private val textItems: MutableList<MessageComponent> = mutableListOf()
    private var accessory: MessageComponent? = null

    public fun text(content: String, id: Int? = null) {
        textItems += TextDisplay(content = content, id = id)
    }

    public fun button(
        customId: String,
        label: String? = null,
        style: ButtonStyle = ButtonStyle.Primary,
        emoji: PartialEmoji? = null,
        disabled: Boolean = false,
        id: Int? = null
    ) {
        accessory = Button(
            customId = customId,
            label = label,
            style = style,
            emoji = emoji,
            disabled = disabled,
            id = id
        )
    }

    public fun linkButton(
        url: String,
        label: String? = null,
        emoji: PartialEmoji? = null,
        disabled: Boolean = false,
        id: Int? = null
    ) {
        accessory = Button(
            url = url,
            label = label,
            style = ButtonStyle.Link,
            emoji = emoji,
            disabled = disabled,
            id = id
        )
    }

    public fun premiumButton(
        skuId: String,
        disabled: Boolean = false,
        id: Int? = null
    ) {
        accessory = Button(
            skuId = skuId,
            style = ButtonStyle.Premium,
            disabled = disabled,
            id = id
        )
    }

    public fun thumbnail(
        url: String,
        description: String? = null,
        spoiler: Boolean = false,
        size: ThumbnailSize? = null,
        id: Int? = null
    ) {
        accessory = Thumbnail(
            media = UnfurledMediaItem(url = url),
            description = description,
            spoiler = spoiler,
            size = size,
            id = id
        )
    }

    public fun overflowMenu(id: Int? = null, block: OverflowMenuBuilder.() -> Unit) {
        accessory = OverflowMenuBuilder(id).apply(block).build()
    }

    public fun build(): Section {
        val acc = requireNotNull(accessory) { "Section requires an accessory (button, linkButton, premiumButton, thumbnail, or overflowMenu)" }
        return Section(components = textItems.toList(), accessory = acc, id = id)
    }
}

@DiskordDsl
public class MediaGalleryBuilder(public var id: Int? = null) {
    private val galleryItems: MutableList<MediaGalleryItem> = mutableListOf()

    public fun item(url: String, description: String? = null, spoiler: Boolean = false) {
        galleryItems += MediaGalleryItem(
            media = UnfurledMediaItem(url = url),
            description = description,
            spoiler = spoiler
        )
    }

    public fun build(): MediaGallery = MediaGallery(items = galleryItems.toList(), id = id)
}

@DiskordDsl
public class CollapsibleBuilder(public var id: Int? = null) {
    private val collapsibleItems: MutableList<CollapsibleItem> = mutableListOf()

    public fun item(
        label: String,
        description: String? = null,
        expanded: Boolean = false,
        block: ComponentLayoutBuilder.() -> Unit
    ) {
        collapsibleItems += CollapsibleItem(
            label = label,
            description = description,
            expanded = expanded,
            components = ComponentLayoutBuilder().apply(block).buildComponents()
        )
    }

    public fun build(): Collapsible = Collapsible(items = collapsibleItems.toList(), id = id)
}

@DiskordDsl
public class OverflowMenuBuilder(public var id: Int? = null) {
    private val groups: MutableList<OverflowMenuGroup> = mutableListOf()

    public fun group(label: String? = null, block: OverflowMenuGroupBuilder.() -> Unit) {
        groups += OverflowMenuGroup(
            label = label,
            components = OverflowMenuGroupBuilder().apply(block).build()
        )
    }

    public fun build(): OverflowMenu = OverflowMenu(groups = groups.toList(), id = id)
}

@DiskordDsl
public class OverflowMenuGroupBuilder {
    private val actions: MutableList<MenuActionItem> = mutableListOf()

    public fun action(
        customId: String,
        label: String,
        style: MenuActionItemStyle = MenuActionItemStyle.DEFAULT,
        description: String? = null,
        emoji: PartialEmoji? = null,
        disabled: Boolean = false,
        id: Int? = null
    ) {
        actions += MenuActionItem(
            customId = customId,
            label = label,
            style = style,
            description = description,
            emoji = emoji,
            disabled = disabled,
            id = id
        )
    }

    public fun linkAction(
        url: String,
        label: String,
        description: String? = null,
        emoji: PartialEmoji? = null,
        disabled: Boolean = false,
        id: Int? = null
    ) {
        actions += MenuActionItem(
            url = url,
            label = label,
            style = MenuActionItemStyle.LINK,
            description = description,
            emoji = emoji,
            disabled = disabled,
            id = id
        )
    }

    public fun build(): List<MenuActionItem> = actions.toList()
}

@DiskordDsl
public class ActionRowBuilder(public var id: Int? = null) {
    private val items: MutableList<MessageComponent> = mutableListOf()

    public fun button(
        customId: String,
        label: String? = null,
        style: ButtonStyle = ButtonStyle.Primary,
        emoji: PartialEmoji? = null,
        disabled: Boolean = false,
        id: Int? = null
    ) {
        items += Button(
            customId = customId,
            label = label,
            style = style,
            emoji = emoji,
            disabled = disabled,
            id = id
        )
    }

    public fun linkButton(
        url: String,
        label: String? = null,
        emoji: PartialEmoji? = null,
        disabled: Boolean = false,
        id: Int? = null
    ) {
        items += Button(
            url = url,
            label = label,
            style = ButtonStyle.Link,
            emoji = emoji,
            disabled = disabled,
            id = id
        )
    }

    public fun premiumButton(
        skuId: String,
        disabled: Boolean = false,
        id: Int? = null
    ) {
        items += Button(
            skuId = skuId,
            style = ButtonStyle.Premium,
            disabled = disabled,
            id = id
        )
    }

    public fun overflowMenu(id: Int? = null, block: OverflowMenuBuilder.() -> Unit) {
        items += OverflowMenuBuilder(id).apply(block).build()
    }

    public fun stringSelect(
        customId: String,
        placeholder: String? = null,
        minValues: Int = 1,
        maxValues: Int = 1,
        disabled: Boolean = false,
        id: Int? = null,
        block: SelectOptionsBuilder.() -> Unit
    ) {
        items += TextSelectMenu(
            customId = customId,
            options = SelectOptionsBuilder().apply(block).build(),
            placeholder = placeholder,
            minValues = minValues,
            maxValues = maxValues,
            disabled = disabled,
            id = id
        )
    }

    public fun userSelect(
        customId: String,
        placeholder: String? = null,
        minValues: Int = 1,
        maxValues: Int = 1,
        defaultValues: List<SelectDefaultValue>? = null,
        disabled: Boolean = false,
        id: Int? = null
    ) {
        items += UserSelectMenu(
            customId = customId,
            placeholder = placeholder,
            minValues = minValues,
            maxValues = maxValues,
            defaultValues = defaultValues,
            disabled = disabled,
            id = id
        )
    }

    public fun roleSelect(
        customId: String,
        placeholder: String? = null,
        minValues: Int = 1,
        maxValues: Int = 1,
        defaultValues: List<SelectDefaultValue>? = null,
        disabled: Boolean = false,
        id: Int? = null
    ) {
        items += RoleSelectMenu(
            customId = customId,
            placeholder = placeholder,
            minValues = minValues,
            maxValues = maxValues,
            defaultValues = defaultValues,
            disabled = disabled,
            id = id
        )
    }

    public fun mentionableSelect(
        customId: String,
        placeholder: String? = null,
        minValues: Int = 1,
        maxValues: Int = 1,
        defaultValues: List<SelectDefaultValue>? = null,
        disabled: Boolean = false,
        id: Int? = null
    ) {
        items += MentionableSelectMenu(
            customId = customId,
            placeholder = placeholder,
            minValues = minValues,
            maxValues = maxValues,
            defaultValues = defaultValues,
            disabled = disabled,
            id = id
        )
    }

    public fun channelSelect(
        customId: String,
        channelTypes: List<ChannelType>? = null,
        placeholder: String? = null,
        minValues: Int = 1,
        maxValues: Int = 1,
        defaultValues: List<SelectDefaultValue>? = null,
        disabled: Boolean = false,
        id: Int? = null
    ) {
        items += ChannelSelectMenu(
            customId = customId,
            channelTypes = channelTypes,
            placeholder = placeholder,
            minValues = minValues,
            maxValues = maxValues,
            defaultValues = defaultValues,
            disabled = disabled,
            id = id
        )
    }

    public fun build(): ActionRow = ActionRow(components = items.toList(), id = id)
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

@DiskordDsl
public class RadioGroupOptionsBuilder {
    private val options: MutableList<RadioGroupOption> = mutableListOf()

    public fun option(
        label: String,
        value: String = label,
        description: String? = null,
        default: Boolean = false
    ) {
        options += RadioGroupOption(
            value = value,
            label = label,
            description = description,
            default = default
        )
    }

    public fun build(): List<RadioGroupOption> = options.toList()
}

@DiskordDsl
public class CheckboxGroupOptionsBuilder {
    private val options: MutableList<CheckboxGroupOption> = mutableListOf()

    public fun option(
        label: String,
        value: String = label,
        description: String? = null,
        default: Boolean = false
    ) {
        options += CheckboxGroupOption(
            value = value,
            label = label,
            description = description,
            default = default
        )
    }

    public fun build(): List<CheckboxGroupOption> = options.toList()
}

/**
 * Type-safe handle to a text-valued modal field (TextInput or RadioGroup) created in a [ModalBuilder].
 */
public data class ModalFieldKey(public val customId: String)

/**
 * Type-safe handle to a multi-value modal field (Select menus, FileUpload, CheckboxGroup).
 */
public data class ModalValuesKey(public val customId: String)

/**
 * Type-safe handle to a boolean modal field (Checkbox).
 */
public data class ModalBooleanKey(public val customId: String)

/**
 * Type-safe handle to a color modal field (ColorPicker).
 */
public data class ModalColorKey(public val customId: String)

/**
 * Components V2 modal builder wrapping interactive fields in [Label] components and supporting [TextDisplay].
 */
@DiskordDsl
public class ModalBuilder(
    public val customId: String,
    public var title: String
) {
    private val components: MutableList<MessageComponent> = mutableListOf()

    public fun text(content: String, id: Int? = null) {
        components += TextDisplay(content = content, id = id)
    }

    public fun shortText(
        customId: String,
        label: String,
        description: String? = null,
        placeholder: String? = null,
        required: Boolean = true,
        minLength: Int? = null,
        maxLength: Int? = null,
        value: String? = null,
        id: Int? = null
    ): ModalFieldKey {
        components += Label(
            label = label,
            description = description,
            component = TextInput(
                customId = customId,
                style = TextInputStyle.Short,
                placeholder = placeholder,
                required = required,
                minLength = minLength,
                maxLength = maxLength,
                presetValue = value,
                id = id
            )
        )
        return ModalFieldKey(customId)
    }

    public fun paragraphText(
        customId: String,
        label: String,
        description: String? = null,
        placeholder: String? = null,
        required: Boolean = true,
        minLength: Int? = null,
        maxLength: Int? = null,
        value: String? = null,
        id: Int? = null
    ): ModalFieldKey {
        components += Label(
            label = label,
            description = description,
            component = TextInput(
                customId = customId,
                style = TextInputStyle.Paragraph,
                placeholder = placeholder,
                required = required,
                minLength = minLength,
                maxLength = maxLength,
                presetValue = value,
                id = id
            )
        )
        return ModalFieldKey(customId)
    }

    public fun stringSelect(
        customId: String,
        label: String,
        description: String? = null,
        placeholder: String? = null,
        minValues: Int = 1,
        maxValues: Int = 1,
        required: Boolean = true,
        id: Int? = null,
        block: SelectOptionsBuilder.() -> Unit
    ): ModalValuesKey {
        components += Label(
            label = label,
            description = description,
            component = TextSelectMenu(
                customId = customId,
                options = SelectOptionsBuilder().apply(block).build(),
                placeholder = placeholder,
                minValues = minValues,
                maxValues = maxValues,
                required = required,
                id = id
            )
        )
        return ModalValuesKey(customId)
    }

    public fun userSelect(
        customId: String,
        label: String,
        description: String? = null,
        placeholder: String? = null,
        minValues: Int = 1,
        maxValues: Int = 1,
        defaultValues: List<SelectDefaultValue>? = null,
        required: Boolean = true,
        id: Int? = null
    ): ModalValuesKey {
        components += Label(
            label = label,
            description = description,
            component = UserSelectMenu(
                customId = customId,
                placeholder = placeholder,
                minValues = minValues,
                maxValues = maxValues,
                defaultValues = defaultValues,
                required = required,
                id = id
            )
        )
        return ModalValuesKey(customId)
    }

    public fun roleSelect(
        customId: String,
        label: String,
        description: String? = null,
        placeholder: String? = null,
        minValues: Int = 1,
        maxValues: Int = 1,
        defaultValues: List<SelectDefaultValue>? = null,
        required: Boolean = true,
        id: Int? = null
    ): ModalValuesKey {
        components += Label(
            label = label,
            description = description,
            component = RoleSelectMenu(
                customId = customId,
                placeholder = placeholder,
                minValues = minValues,
                maxValues = maxValues,
                defaultValues = defaultValues,
                required = required,
                id = id
            )
        )
        return ModalValuesKey(customId)
    }

    public fun mentionableSelect(
        customId: String,
        label: String,
        description: String? = null,
        placeholder: String? = null,
        minValues: Int = 1,
        maxValues: Int = 1,
        defaultValues: List<SelectDefaultValue>? = null,
        required: Boolean = true,
        id: Int? = null
    ): ModalValuesKey {
        components += Label(
            label = label,
            description = description,
            component = MentionableSelectMenu(
                customId = customId,
                placeholder = placeholder,
                minValues = minValues,
                maxValues = maxValues,
                defaultValues = defaultValues,
                required = required,
                id = id
            )
        )
        return ModalValuesKey(customId)
    }

    public fun channelSelect(
        customId: String,
        label: String,
        description: String? = null,
        channelTypes: List<ChannelType>? = null,
        placeholder: String? = null,
        minValues: Int = 1,
        maxValues: Int = 1,
        defaultValues: List<SelectDefaultValue>? = null,
        required: Boolean = true,
        id: Int? = null
    ): ModalValuesKey {
        components += Label(
            label = label,
            description = description,
            component = ChannelSelectMenu(
                customId = customId,
                channelTypes = channelTypes,
                placeholder = placeholder,
                minValues = minValues,
                maxValues = maxValues,
                defaultValues = defaultValues,
                required = required,
                id = id
            )
        )
        return ModalValuesKey(customId)
    }

    public fun fileUpload(
        customId: String,
        label: String,
        description: String? = null,
        minValues: Int? = null,
        maxValues: Int? = null,
        required: Boolean = true,
        fileTypes: List<String>? = null,
        id: Int? = null
    ): ModalValuesKey {
        components += Label(
            label = label,
            description = description,
            component = FileUpload(
                customId = customId,
                minValues = minValues,
                maxValues = maxValues,
                required = required,
                fileTypes = fileTypes,
                id = id
            )
        )
        return ModalValuesKey(customId)
    }

    public fun radioGroup(
        customId: String,
        label: String,
        description: String? = null,
        required: Boolean = true,
        id: Int? = null,
        block: RadioGroupOptionsBuilder.() -> Unit
    ): ModalFieldKey {
        components += Label(
            label = label,
            description = description,
            component = RadioGroup(
                customId = customId,
                options = RadioGroupOptionsBuilder().apply(block).build(),
                required = required,
                id = id
            )
        )
        return ModalFieldKey(customId)
    }

    public fun checkboxGroup(
        customId: String,
        label: String,
        description: String? = null,
        minValues: Int? = null,
        maxValues: Int? = null,
        required: Boolean = true,
        id: Int? = null,
        block: CheckboxGroupOptionsBuilder.() -> Unit
    ): ModalValuesKey {
        components += Label(
            label = label,
            description = description,
            component = CheckboxGroup(
                customId = customId,
                options = CheckboxGroupOptionsBuilder().apply(block).build(),
                minValues = minValues,
                maxValues = maxValues,
                required = required,
                id = id
            )
        )
        return ModalValuesKey(customId)
    }

    public fun checkbox(
        customId: String,
        label: String,
        description: String? = null,
        default: Boolean = false,
        id: Int? = null
    ): ModalBooleanKey {
        components += Label(
            label = label,
            description = description,
            component = Checkbox(
                customId = customId,
                default = default,
                id = id
            )
        )
        return ModalBooleanKey(customId)
    }

    public fun colorPicker(
        customId: String,
        label: String,
        description: String? = null,
        required: Boolean = true,
        default: Color? = null,
        id: Int? = null
    ): ModalColorKey {
        components += Label(
            label = label,
            description = description,
            component = ColorPicker(
                customId = customId,
                required = required,
                default = default,
                id = id
            )
        )
        return ModalColorKey(customId)
    }

    public fun build(): CreateModalResult.Data = CreateModalResult.Data(
        customId = customId,
        modalTitle = title,
        components = components.toList()
    )
}
