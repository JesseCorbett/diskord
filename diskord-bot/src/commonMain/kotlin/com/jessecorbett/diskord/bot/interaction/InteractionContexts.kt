package com.jessecorbett.diskord.bot.interaction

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
import com.jessecorbett.diskord.api.interaction.callback.InteractionCommandCallbackDataFlag
import com.jessecorbett.diskord.api.interaction.callback.InteractionCommandCallbackDataFlags
import com.jessecorbett.diskord.api.interaction.callback.UpdateMessage
import com.jessecorbett.diskord.api.interaction.command.CommandOption
import com.jessecorbett.diskord.bot.message.MessageBuilder
import com.jessecorbett.diskord.bot.message.ModalBuilder
import com.jessecorbett.diskord.bot.message.ModalFieldKey
import com.jessecorbett.diskord.internal.client.RestClient
import kotlinx.serialization.json.JsonPrimitive
import kotlin.concurrent.Volatile

/**
 * Base responder shared by command, component, and modal-submit interaction contexts.
 */
public abstract class InteractionResponder(
    public val interaction: Interaction,
    public val rest: RestClient,
    private val registerOneShotModal: ((customId: String, handler: suspend ModalSubmitContext.() -> Unit) -> Unit)? = null
) {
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
            this.content = content
            if (ephemeral) ephemeral()
        }
    }

    public suspend fun respond(block: MessageBuilder.() -> Unit) {
        val builder = MessageBuilder().apply(block)
        if (!acknowledged) {
            acknowledged = true
            interactionClient.createInteractionResponse(
                interaction.id,
                ChannelMessageWithSource(builder.toCallbackData())
            )
        } else {
            interactionClient.createFollowupMessage(builder.toFollowUpMessage())
        }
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

    public suspend fun editOriginal(content: String): Message = editOriginal {
        this.content = content
    }

    public suspend fun editOriginal(block: MessageBuilder.() -> Unit): Message {
        val builder = MessageBuilder().apply(block)
        return interactionClient.updateOriginalInteractionResponse(builder.toPatchWebhookMessage())
    }

    public suspend fun deleteOriginal() {
        interactionClient.deleteOriginalInteractionResponse()
    }

    public suspend fun followUp(content: String, ephemeral: Boolean = false): Message = followUp {
        this.content = content
        if (ephemeral) ephemeral()
    }

    public suspend fun followUp(block: MessageBuilder.() -> Unit): Message {
        val builder = MessageBuilder().apply(block)
        return interactionClient.createFollowupMessage(builder.toFollowUpMessage())
    }

    /**
     * Opens a modal dialog for the invoking user. If [onSubmit] is provided, a one-shot handler is
     * registered for [customId] automatically.
     */
    public suspend fun showModal(
        customId: String,
        title: String,
        onSubmit: (suspend ModalSubmitContext.() -> Unit)? = null,
        block: ModalBuilder.() -> Unit
    ) {
        check(!acknowledged) { "Cannot show a modal after interaction ${interaction.id} has already been acknowledged" }
        val modalData = ModalBuilder(customId, title).apply(block).build()
        if (onSubmit != null) {
            registerOneShotModal?.invoke(customId, onSubmit)
        }
        acknowledged = true
        interactionClient.createInteractionResponse(
            interaction.id,
            CreateModalResult(modalData)
        )
    }

    protected suspend fun sendUpdateMessage(block: MessageBuilder.() -> Unit) {
        val builder = MessageBuilder().apply(block)
        acknowledged = true
        interactionClient.createInteractionResponse(
            interaction.id,
            UpdateMessage(builder.toUpdateData())
        )
    }

    protected suspend fun sendDeferUpdate() {
        check(!acknowledged) { "Interaction ${interaction.id} has already been acknowledged" }
        acknowledged = true
        interactionClient.createInteractionResponse(interaction.id, DeferredUpdateMessage)
    }
}

/**
 * Context passed to slash command and subcommand handlers.
 */
public class SlashCommandContext(
    public val command: ApplicationCommand,
    public override val optionData: OptionInvocationData,
    rest: RestClient,
    registerOneShotModal: (String, suspend ModalSubmitContext.() -> Unit) -> Unit
) : InteractionResponder(command, rest, registerOneShotModal), OptionAwareContext {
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
    registerOneShotModal: (String, suspend ModalSubmitContext.() -> Unit) -> Unit
) : InteractionResponder(command, rest, registerOneShotModal) {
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
    registerOneShotModal: (String, suspend ModalSubmitContext.() -> Unit) -> Unit
) : InteractionResponder(command, rest, registerOneShotModal) {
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
    registerOneShotModal: (String, suspend ModalSubmitContext.() -> Unit) -> Unit
) : InteractionResponder(component, rest, registerOneShotModal) {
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
        updateMessage { this.content = content }
    }

    public suspend fun updateMessage(block: MessageBuilder.() -> Unit) {
        sendUpdateMessage(block)
    }

    public suspend fun deferUpdate() {
        sendDeferUpdate()
    }
}

/**
 * Context passed to modal submission handlers.
 */
public class ModalSubmitContext(
    public val modal: ModalSubmit,
    rest: RestClient,
    registerOneShotModal: (String, suspend ModalSubmitContext.() -> Unit) -> Unit
) : InteractionResponder(modal, rest, registerOneShotModal) {
    public val customId: String get() = modal.data.modalCustomId
    public val guildId: String? get() = modal.guildId
    public val channelId: String? get() = modal.channelId
    public val member: GuildMember? get() = modal.member
    public val user: User? get() = modal.user ?: modal.member?.user
    public val message: Message? get() = modal.message

    private val textValuesById: Map<String, String> by lazy {
        buildMap {
            fun collect(components: List<ModalSubmit.ModalSubmitComponent>) {
                for (comp in components) {
                    when (comp) {
                        is ModalSubmit.ActionRowResponse -> collect(comp.components)
                        is ModalSubmit.LabelResponse -> collect(listOf(comp.component))
                        is ModalSubmit.TextInputResponse -> put(comp.customId, comp.value)
                        else -> {}
                    }
                }
            }
            collect(modal.data.componentResponses)
        }
    }

    public fun textValue(customId: String): String? = textValuesById[customId]

    public operator fun get(key: ModalFieldKey): String? = textValuesById[key.customId]

    public suspend fun updateMessage(block: MessageBuilder.() -> Unit) {
        sendUpdateMessage(block)
    }

    public suspend fun deferUpdate() {
        sendDeferUpdate()
    }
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
