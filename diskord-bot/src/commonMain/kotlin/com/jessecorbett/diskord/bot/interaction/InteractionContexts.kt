package com.jessecorbett.diskord.bot.interaction

import com.jessecorbett.diskord.api.common.Attachment
import com.jessecorbett.diskord.api.common.Color
import com.jessecorbett.diskord.api.common.GuildMember
import com.jessecorbett.diskord.api.common.Message
import com.jessecorbett.diskord.api.common.PartialChannel
import com.jessecorbett.diskord.api.common.PartialMember
import com.jessecorbett.diskord.api.common.Role
import com.jessecorbett.diskord.api.common.User
import com.jessecorbett.diskord.api.interaction.ApplicationCommand
import com.jessecorbett.diskord.api.interaction.AutocompletePrompt
import com.jessecorbett.diskord.api.interaction.Interaction
import com.jessecorbett.diskord.api.interaction.InteractionClient
import com.jessecorbett.diskord.api.interaction.MessageComponent
import com.jessecorbett.diskord.api.interaction.ModalSubmit
import com.jessecorbett.diskord.api.interaction.callback.ApplicationCommandAutocompleteResult
import com.jessecorbett.diskord.api.interaction.callback.ChannelMessageWithSource
import com.jessecorbett.diskord.api.interaction.callback.CreateModalResult
import com.jessecorbett.diskord.api.interaction.callback.DeferredChannelMessageWithSource
import com.jessecorbett.diskord.api.interaction.callback.DeferredUpdateMessage
import com.jessecorbett.diskord.api.interaction.callback.InteractionCallbackResponse
import com.jessecorbett.diskord.api.interaction.callback.InteractionCommandCallbackDataFlag
import com.jessecorbett.diskord.api.interaction.callback.InteractionCommandCallbackDataFlags
import com.jessecorbett.diskord.api.interaction.callback.LaunchActivity
import com.jessecorbett.diskord.api.interaction.callback.UpdateMessage
import com.jessecorbett.diskord.api.interaction.command.CommandOption
import com.jessecorbett.diskord.bot.RestClients
import com.jessecorbett.diskord.bot.message.MessageBuilder
import com.jessecorbett.diskord.bot.message.ModalBooleanKey
import com.jessecorbett.diskord.bot.message.ModalBuilder
import com.jessecorbett.diskord.bot.message.ModalColorKey
import com.jessecorbett.diskord.bot.message.ModalFieldKey
import com.jessecorbett.diskord.bot.message.ModalValuesKey
import com.jessecorbett.diskord.internal.client.RestClient
import kotlinx.serialization.json.JsonPrimitive
import kotlin.concurrent.Volatile

/**
 * Base responder shared by command, component, and modal-submit interaction contexts.
 */
public abstract class InteractionResponder(
    public val interaction: Interaction,
    public override val rest: RestClient,
    private val registerOneShotModal: (suspend (customId: String, userId: String?, handler: suspend ModalSubmitContext.() -> Unit) -> Unit)? = null,
    private val unregisterOneShotModal: (suspend (customId: String, userId: String?) -> Unit)? = null
) : RestClients {
    public val interactionClient: InteractionClient = InteractionClient(
        applicationId = interaction.applicationId,
        interactionToken = interaction.token,
        client = rest
    )

    @Volatile
    private var acknowledged: Boolean = false

    public val isAcknowledged: Boolean
        get() = acknowledged

    public suspend fun respond(content: String, ephemeral: Boolean = false) {
        respond {
            text(content)
            if (ephemeral) ephemeral()
        }
    }

    public suspend fun respond(block: MessageBuilder.() -> Unit) {
        val builder = MessageBuilder().apply(block)
        val files = builder.attachments
        if (!acknowledged) {
            acknowledged = true
            val response = ChannelMessageWithSource(builder.toCallbackData())
            if (files.isEmpty()) {
                interactionClient.createInteractionResponse(interaction.id, response)
            } else {
                interactionClient.createInteractionResponse(interaction.id, response, files)
            }
        } else {
            val followUpPayload = builder.toFollowUpMessage()
            if (files.isEmpty()) {
                interactionClient.createFollowupMessage(followUpPayload)
            } else {
                interactionClient.createFollowupMessage(followUpPayload, files)
            }
        }
    }

    public suspend fun respondWithResponse(content: String, ephemeral: Boolean = false): InteractionCallbackResponse =
        respondWithResponse {
            text(content)
            if (ephemeral) ephemeral()
        }

    /**
     * Sends the initial message response with `with_response=true` and returns Discord's [InteractionCallbackResponse].
     */
    public suspend fun respondWithResponse(block: MessageBuilder.() -> Unit): InteractionCallbackResponse {
        check(!acknowledged) { "Interaction ${interaction.id} has already been acknowledged" }
        val builder = MessageBuilder().apply(block)
        val files = builder.attachments
        acknowledged = true
        val response = ChannelMessageWithSource(builder.toCallbackData())
        return requireNotNull(
            if (files.isEmpty()) {
                interactionClient.createInteractionResponse(interaction.id, response, withResponse = true)
            } else {
                interactionClient.createInteractionResponse(interaction.id, response, files, withResponse = true)
            }
        ) { "Expected InteractionCallbackResponse when withResponse=true" }
    }

    public suspend fun defer(ephemeral: Boolean = false) {
        check(!acknowledged) { "Interaction ${interaction.id} has already been acknowledged" }
        acknowledged = true
        val flags = if (ephemeral) {
            InteractionCommandCallbackDataFlags.of(InteractionCommandCallbackDataFlag.EPHEMERAL)
        } else {
            InteractionCommandCallbackDataFlags.NONE
        }
        interactionClient.createInteractionResponse(
            interaction.id,
            DeferredChannelMessageWithSource(DeferredChannelMessageWithSource.Data(flags))
        )
    }

    /**
     * Defers the initial response with `with_response=true` and returns Discord's [InteractionCallbackResponse].
     */
    public suspend fun deferWithResponse(ephemeral: Boolean = false): InteractionCallbackResponse {
        check(!acknowledged) { "Interaction ${interaction.id} has already been acknowledged" }
        acknowledged = true
        val flags = if (ephemeral) {
            InteractionCommandCallbackDataFlags.of(InteractionCommandCallbackDataFlag.EPHEMERAL)
        } else {
            InteractionCommandCallbackDataFlags.NONE
        }
        return requireNotNull(
            interactionClient.createInteractionResponse(
                interaction.id,
                DeferredChannelMessageWithSource(DeferredChannelMessageWithSource.Data(flags)),
                withResponse = true
            )
        ) { "Expected InteractionCallbackResponse when withResponse=true" }
    }

    /**
     * Launches the application's associated Activity for the invoking user (`LAUNCH_ACTIVITY`, callback type 12).
     */
    public suspend fun launchActivity() {
        check(!acknowledged) { "Interaction ${interaction.id} has already been acknowledged" }
        acknowledged = true
        interactionClient.createInteractionResponse(interaction.id, LaunchActivity)
    }

    /**
     * Launches the application's associated Activity with `with_response=true` and returns Discord's
     * [InteractionCallbackResponse] (including the launched activity instance metadata).
     */
    public suspend fun launchActivityWithResponse(): InteractionCallbackResponse {
        check(!acknowledged) { "Interaction ${interaction.id} has already been acknowledged" }
        acknowledged = true
        return requireNotNull(
            interactionClient.createInteractionResponse(interaction.id, LaunchActivity, withResponse = true)
        ) { "Expected InteractionCallbackResponse when withResponse=true" }
    }

    public suspend fun getOriginal(threadId: String? = null): Message =
        interactionClient.getOriginalInteractionResponse(threadId = threadId)

    public suspend fun editOriginal(content: String): Message = editOriginal {
        text(content)
    }

    public suspend fun editOriginal(block: MessageBuilder.() -> Unit): Message {
        val builder = MessageBuilder().apply(block)
        val patch = builder.toPatchWebhookMessage()
        val files = builder.attachments
        return if (files.isEmpty()) {
            interactionClient.updateOriginalInteractionResponse(patch)
        } else {
            interactionClient.updateOriginalInteractionResponse(patch, files)
        }
    }

    public suspend fun deleteOriginal() {
        interactionClient.deleteOriginalInteractionResponse()
    }

    public suspend fun followUp(content: String, ephemeral: Boolean = false): Message = followUp {
        text(content)
        if (ephemeral) ephemeral()
    }

    public suspend fun followUp(block: MessageBuilder.() -> Unit): Message {
        val builder = MessageBuilder().apply(block)
        val payload = builder.toFollowUpMessage()
        val files = builder.attachments
        return if (files.isEmpty()) {
            interactionClient.createFollowupMessage(payload)
        } else {
            interactionClient.createFollowupMessage(payload, files)
        }
    }

    public suspend fun editFollowUp(
        messageId: String,
        content: String,
        threadId: String? = null,
        withComponents: Boolean = false
    ): Message = editFollowUp(messageId, threadId, withComponents) {
        text(content)
    }

    public suspend fun editFollowUp(
        messageId: String,
        threadId: String? = null,
        withComponents: Boolean = false,
        block: MessageBuilder.() -> Unit
    ): Message {
        val builder = MessageBuilder().apply(block)
        val patch = builder.toPatchWebhookMessage()
        val files = builder.attachments
        return if (files.isEmpty()) {
            interactionClient.updateFollowupMessage(messageId, patch, threadId, withComponents)
        } else {
            interactionClient.updateFollowupMessage(messageId, patch, files, threadId, withComponents)
        }
    }

    public suspend fun deleteFollowUp(messageId: String, threadId: String? = null) {
        interactionClient.deleteFollowupMessage(messageId, threadId)
    }

    /**
     * Opens a modal dialog for the invoking user. If [onSubmit] is provided, a one-shot handler is
     * registered for [customId] scoped to the invoking user automatically.
     */
    public suspend fun showModal(
        customId: String,
        title: String,
        onSubmit: (suspend ModalSubmitContext.() -> Unit)? = null,
        block: ModalBuilder.() -> Unit
    ) {
        check(!acknowledged) { "Cannot show a modal after interaction ${interaction.id} has already been acknowledged" }
        val modalData = ModalBuilder(customId, title).apply(block).build()
        val invokingUserId = when (val i = interaction) {
            is ApplicationCommand -> i.user?.id ?: i.member?.user?.id
            is MessageComponent -> i.user?.id ?: i.member?.user?.id
            is ModalSubmit -> i.user?.id ?: i.member?.user?.id
            is AutocompletePrompt -> i.user?.id ?: i.member?.user?.id
            else -> null
        }
        if (onSubmit != null) {
            registerOneShotModal?.invoke(customId, invokingUserId, onSubmit)
        }
        acknowledged = true
        try {
            interactionClient.createInteractionResponse(
                interaction.id,
                CreateModalResult(modalData)
            )
        } catch (t: Throwable) {
            acknowledged = false
            if (onSubmit != null) {
                unregisterOneShotModal?.invoke(customId, invokingUserId)
            }
            throw t
        }
    }

    protected suspend fun sendUpdateMessage(block: MessageBuilder.() -> Unit) {
        check(!acknowledged) { "Interaction ${interaction.id} has already been acknowledged" }
        val builder = MessageBuilder().apply(block)
        val files = builder.attachments
        acknowledged = true
        val update = UpdateMessage(builder.toUpdateData())
        if (files.isEmpty()) {
            interactionClient.createInteractionResponse(interaction.id, update)
        } else {
            interactionClient.createInteractionResponse(interaction.id, update, files)
        }
    }

    protected suspend fun sendUpdateMessageWithResponse(block: MessageBuilder.() -> Unit): InteractionCallbackResponse {
        check(!acknowledged) { "Interaction ${interaction.id} has already been acknowledged" }
        val builder = MessageBuilder().apply(block)
        val files = builder.attachments
        acknowledged = true
        val update = UpdateMessage(builder.toUpdateData())
        return requireNotNull(
            if (files.isEmpty()) {
                interactionClient.createInteractionResponse(interaction.id, update, withResponse = true)
            } else {
                interactionClient.createInteractionResponse(interaction.id, update, files, withResponse = true)
            }
        ) { "Expected InteractionCallbackResponse when withResponse=true" }
    }

    protected suspend fun sendDeferUpdate() {
        check(!acknowledged) { "Interaction ${interaction.id} has already been acknowledged" }
        acknowledged = true
        interactionClient.createInteractionResponse(interaction.id, DeferredUpdateMessage)
    }

    protected suspend fun sendDeferUpdateWithResponse(): InteractionCallbackResponse {
        check(!acknowledged) { "Interaction ${interaction.id} has already been acknowledged" }
        acknowledged = true
        return requireNotNull(
            interactionClient.createInteractionResponse(interaction.id, DeferredUpdateMessage, withResponse = true)
        ) { "Expected InteractionCallbackResponse when withResponse=true" }
    }
}

/**
 * Context passed to slash command and subcommand handlers.
 */
public class SlashCommandContext(
    public val command: ApplicationCommand,
    public override val optionData: OptionInvocationData,
    rest: RestClient,
    registerOneShotModal: suspend (String, String?, suspend ModalSubmitContext.() -> Unit) -> Unit,
    unregisterOneShotModal: (suspend (String, String?) -> Unit)? = null
) : InteractionResponder(command, rest, registerOneShotModal, unregisterOneShotModal), OptionAwareContext {
    public val guildId: String? get() = command.guildId
    public val channelId: String? get() = command.channelId
    public val member: GuildMember? get() = command.member
    public val user: User? get() = command.user ?: command.member?.user
}

/**
 * Context passed to User context-menu command handlers.
 */
public class UserCommandContext(
    public val command: ApplicationCommand,
    public val targetUser: User,
    public val targetMember: PartialMember?,
    rest: RestClient,
    registerOneShotModal: suspend (String, String?, suspend ModalSubmitContext.() -> Unit) -> Unit,
    unregisterOneShotModal: (suspend (String, String?) -> Unit)? = null
) : InteractionResponder(command, rest, registerOneShotModal, unregisterOneShotModal) {
    public val guildId: String? get() = command.guildId
    public val channelId: String? get() = command.channelId
    public val member: GuildMember? get() = command.member
    public val user: User? get() = command.user ?: command.member?.user
}

/**
 * Context passed to Message context-menu command handlers.
 */
public class MessageCommandContext(
    public val command: ApplicationCommand,
    public val targetMessage: Message,
    rest: RestClient,
    registerOneShotModal: suspend (String, String?, suspend ModalSubmitContext.() -> Unit) -> Unit,
    unregisterOneShotModal: (suspend (String, String?) -> Unit)? = null
) : InteractionResponder(command, rest, registerOneShotModal, unregisterOneShotModal) {
    public val guildId: String? get() = command.guildId
    public val channelId: String? get() = command.channelId
    public val member: GuildMember? get() = command.member
    public val user: User? get() = command.user ?: command.member?.user
}

/**
 * Context passed to Primary Entry Point command handlers (used by Discord Activities).
 */
public class PrimaryEntryPointCommandContext(
    public val command: ApplicationCommand,
    rest: RestClient,
    registerOneShotModal: suspend (String, String?, suspend ModalSubmitContext.() -> Unit) -> Unit,
    unregisterOneShotModal: (suspend (String, String?) -> Unit)? = null
) : InteractionResponder(command, rest, registerOneShotModal, unregisterOneShotModal) {
    public val guildId: String? get() = command.guildId
    public val channelId: String? get() = command.channelId
    public val member: GuildMember? get() = command.member
    public val user: User? get() = command.user ?: command.member?.user
}

/**
 * Context passed to button and select-menu interaction handlers.
 */
public class ComponentContext(
    public val component: MessageComponent,
    rest: RestClient,
    registerOneShotModal: suspend (String, String?, suspend ModalSubmitContext.() -> Unit) -> Unit,
    unregisterOneShotModal: (suspend (String, String?) -> Unit)? = null
) : InteractionResponder(component, rest, registerOneShotModal, unregisterOneShotModal) {
    public val customId: String get() = component.data.customId
    public val componentType: Int get() = component.data.type
    public val selectedValues: List<String> get() = component.data.values
    public val message: Message? get() = component.message
    public val guildId: String? get() = component.guildId
    public val channelId: String? get() = component.channelId
    public val member: GuildMember? get() = component.member
    public val user: User? get() = component.user ?: component.member?.user

    public val resolvedUsers: List<ResolvedUser>
        get() = selectedValues.mapNotNull { id ->
            component.data.resolved?.users?.get(id)?.let { ResolvedUser(it, component.data.resolved?.members?.get(id)) }
        }

    public val resolvedRoles: List<Role>
        get() = selectedValues.mapNotNull { id -> component.data.resolved?.roles?.get(id) }

    public val resolvedChannels: List<PartialChannel>
        get() = selectedValues.mapNotNull { id -> component.data.resolved?.channels?.get(id) }

    public suspend fun updateMessage(content: String) {
        updateMessage { text(content) }
    }

    public suspend fun updateMessage(block: MessageBuilder.() -> Unit) {
        sendUpdateMessage(block)
    }

    public suspend fun updateMessageWithResponse(content: String): InteractionCallbackResponse =
        updateMessageWithResponse { text(content) }

    public suspend fun updateMessageWithResponse(block: MessageBuilder.() -> Unit): InteractionCallbackResponse =
        sendUpdateMessageWithResponse(block)

    public suspend fun deferUpdate() {
        sendDeferUpdate()
    }

    public suspend fun deferUpdateWithResponse(): InteractionCallbackResponse =
        sendDeferUpdateWithResponse()
}

/**
 * Context passed to modal submission handlers.
 */
public class ModalSubmitContext(
    public val modal: ModalSubmit,
    rest: RestClient,
    registerOneShotModal: suspend (String, String?, suspend ModalSubmitContext.() -> Unit) -> Unit,
    unregisterOneShotModal: (suspend (String, String?) -> Unit)? = null
) : InteractionResponder(modal, rest, registerOneShotModal, unregisterOneShotModal) {
    public val customId: String get() = modal.data.modalCustomId
    public val guildId: String? get() = modal.guildId
    public val channelId: String? get() = modal.channelId
    public val member: GuildMember? get() = modal.member
    public val user: User? get() = modal.user ?: modal.member?.user
    public val message: Message? get() = modal.message

    private data class ModalParsedResponses(
        val textValues: Map<String, String>,
        val multiValues: Map<String, List<String>>,
        val booleanValues: Map<String, Boolean>,
        val colorValues: Map<String, Color?>
    )

    private val parsedResponses: ModalParsedResponses by lazy {
        val textMap = mutableMapOf<String, String>()
        val multiMap = mutableMapOf<String, List<String>>()
        val boolMap = mutableMapOf<String, Boolean>()
        val colorMap = mutableMapOf<String, Color?>()

        fun collect(components: List<ModalSubmit.ModalSubmitComponent>) {
            for (comp in components) {
                when (comp) {
                    is ModalSubmit.ActionRowResponse -> collect(comp.components)
                    is ModalSubmit.LabelResponse -> collect(listOf(comp.component))
                    is ModalSubmit.TextInputResponse -> textMap[comp.customId] = comp.value
                    is ModalSubmit.RadioGroupResponse -> comp.value?.let { textMap[comp.customId] = it }
                    is ModalSubmit.StringSelectResponse -> multiMap[comp.customId] = comp.values
                    is ModalSubmit.UserSelectResponse -> multiMap[comp.customId] = comp.values
                    is ModalSubmit.RoleSelectResponse -> multiMap[comp.customId] = comp.values
                    is ModalSubmit.MentionableSelectResponse -> multiMap[comp.customId] = comp.values
                    is ModalSubmit.ChannelSelectResponse -> multiMap[comp.customId] = comp.values
                    is ModalSubmit.FileUploadResponse -> multiMap[comp.customId] = comp.values
                    is ModalSubmit.CheckboxGroupResponse -> multiMap[comp.customId] = comp.values
                    is ModalSubmit.CheckboxResponse -> boolMap[comp.customId] = comp.value
                    is ModalSubmit.ColorPickerResponse -> colorMap[comp.customId] = comp.value
                    is ModalSubmit.TextDisplayResponse,
                    is ModalSubmit.UnknownModalComponentResponse -> {}
                }
            }
        }
        collect(modal.data.componentResponses)
        ModalParsedResponses(textMap, multiMap, boolMap, colorMap)
    }

    public fun textValue(customId: String): String? = parsedResponses.textValues[customId]

    public fun selectedValues(customId: String): List<String> = parsedResponses.multiValues[customId].orEmpty()

    public fun checkboxValue(customId: String): Boolean? = parsedResponses.booleanValues[customId]

    public fun colorValue(customId: String): Color? = parsedResponses.colorValues[customId]

    public fun resolvedUsers(customId: String): List<ResolvedUser> =
        selectedValues(customId).mapNotNull { id ->
            modal.data.resolved?.users?.get(id)?.let { ResolvedUser(it, modal.data.resolved?.members?.get(id)) }
        }

    public fun resolvedRoles(customId: String): List<Role> =
        selectedValues(customId).mapNotNull { id -> modal.data.resolved?.roles?.get(id) }

    public fun resolvedChannels(customId: String): List<PartialChannel> =
        selectedValues(customId).mapNotNull { id -> modal.data.resolved?.channels?.get(id) }

    public fun resolvedAttachments(customId: String): List<Attachment> =
        selectedValues(customId).mapNotNull { id -> modal.data.resolved?.attachments?.get(id) }

    public operator fun get(key: ModalFieldKey): String? = textValue(key.customId)

    public operator fun get(key: ModalValuesKey): List<String> = selectedValues(key.customId)

    public operator fun get(key: ModalBooleanKey): Boolean? = checkboxValue(key.customId)

    public operator fun get(key: ModalColorKey): Color? = colorValue(key.customId)

    public suspend fun updateMessage(content: String) {
        updateMessage { text(content) }
    }

    public suspend fun updateMessage(block: MessageBuilder.() -> Unit) {
        sendUpdateMessage(block)
    }

    public suspend fun updateMessageWithResponse(content: String): InteractionCallbackResponse =
        updateMessageWithResponse { text(content) }

    public suspend fun updateMessageWithResponse(block: MessageBuilder.() -> Unit): InteractionCallbackResponse =
        sendUpdateMessageWithResponse(block)

    public suspend fun deferUpdate() {
        sendDeferUpdate()
    }

    public suspend fun deferUpdateWithResponse(): InteractionCallbackResponse =
        sendDeferUpdateWithResponse()
}

/**
 * Typed context passed to option autocomplete handlers.
 *
 * Implements [OptionAwareContext] so autocomplete handlers can inspect other options already filled in
 * by the user alongside [focusedValue].
 */
public class AutocompleteContext<T>(
    public val prompt: AutocompletePrompt,
    public val focusedOptionName: String,
    public val focusedValue: String,
    public override val optionData: OptionInvocationData,
    public val rest: RestClient
) : OptionAwareContext {
    public val interactionClient: InteractionClient = InteractionClient(
        applicationId = prompt.applicationId,
        interactionToken = prompt.token,
        client = rest
    )

    public val guildId: String? get() = prompt.guildId
    public val channelId: String? get() = prompt.channelId
    public val member: GuildMember? get() = prompt.member
    public val user: User? get() = prompt.user ?: prompt.member?.user

    /**
     * Sends typed autocomplete choices (automatically capped at Discord's 25-choice limit).
     */
    internal suspend fun sendChoices(choices: List<Pair<String, T>>) {
        val mapped = choices.take(25).map { (name, value) ->
            CommandOption.CommandOptionChoice(name = name, value = toJsonPrimitive(value))
        }
        interactionClient.createInteractionResponse(
            prompt.id,
            ApplicationCommandAutocompleteResult(ApplicationCommandAutocompleteResult.Data(mapped))
        )
    }

    private fun toJsonPrimitive(value: T): JsonPrimitive = when (value) {
        is String -> JsonPrimitive(value)
        is Long -> JsonPrimitive(value)
        is Int -> JsonPrimitive(value.toLong())
        is Double -> JsonPrimitive(value)
        is Float -> JsonPrimitive(value.toDouble())
        else -> JsonPrimitive(value.toString())
    }
}
