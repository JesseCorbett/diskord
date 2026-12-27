package com.jessecorbett.diskord.bot.interaction

import com.jessecorbett.diskord.DiskordDsl
import com.jessecorbett.diskord.api.common.ComponentType
import com.jessecorbett.diskord.api.common.Permissions
import com.jessecorbett.diskord.api.interaction.ApplicationCommand
import com.jessecorbett.diskord.api.interaction.AutocompletePrompt
import com.jessecorbett.diskord.api.interaction.CommandInteractionOptionResponse
import com.jessecorbett.diskord.api.interaction.CreateCommand
import com.jessecorbett.diskord.api.interaction.IntegerResponse
import com.jessecorbett.diskord.api.interaction.Interaction
import com.jessecorbett.diskord.api.interaction.InteractionClient
import com.jessecorbett.diskord.api.interaction.InteractionPing
import com.jessecorbett.diskord.api.interaction.MessageComponent
import com.jessecorbett.diskord.api.interaction.ModalSubmit
import com.jessecorbett.diskord.api.interaction.NumberResponse
import com.jessecorbett.diskord.api.interaction.StringResponse
import com.jessecorbett.diskord.api.interaction.SubCommandGroupResponse
import com.jessecorbett.diskord.api.interaction.SubCommandResponse
import com.jessecorbett.diskord.api.interaction.callback.PingResponse
import com.jessecorbett.diskord.api.interaction.command.CommandOption
import com.jessecorbett.diskord.api.interaction.command.CommandType
import com.jessecorbett.diskord.bot.events.BotEvents
import com.jessecorbett.diskord.internal.client.RestClient
import com.jessecorbett.diskord.util.interaction.InteractionDeclaration
import com.jessecorbett.diskord.util.interaction.InteractionRegistrar
import com.jessecorbett.diskord.util.interaction.MultiScopeSyncResult
import com.jessecorbett.diskord.util.interaction.SyncOptions
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.Job
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal data class CommandRouteKey(
    val type: CommandType,
    val name: String,
    val group: String? = null,
    val subcommand: String? = null
)

internal sealed class RegisteredCommandHandler {
    data class Slash(
        val handler: suspend SlashCommandContext.() -> Unit,
        val autocompleteHandlers: Map<String, suspend (AutocompleteContext<Any?>) -> Unit>
    ) : RegisteredCommandHandler()

    data class UserMenu(val handler: suspend UserCommandContext.() -> Unit) : RegisteredCommandHandler()
    data class MessageMenu(val handler: suspend MessageCommandContext.() -> Unit) : RegisteredCommandHandler()
}

@DiskordDsl
public class SlashCommandBuilder(
    public val name: String,
    public val description: String
) : OptionDeclaringBuilder() {
    public var defaultMemberPermissions: Permissions? = null
    public var allowedInDms: Boolean = true
    public var nsfw: Boolean = false

    internal var handler: (suspend SlashCommandContext.() -> Unit)? = null

    public fun handle(block: suspend SlashCommandContext.() -> Unit) {
        handler = block
    }

    internal fun buildCommand(): CreateCommand = CreateCommand(
        name = name,
        description = description,
        options = declaredOptions.takeIf { it.isNotEmpty() },
        defaultPermission = defaultMemberPermissions,
        allowedInDms = allowedInDms,
        nsfw = nsfw,
        type = CommandType.ChatInput
    )
}

@DiskordDsl
public class SubcommandBuilder(
    public val name: String,
    public val description: String
) : OptionDeclaringBuilder() {
    internal var handler: (suspend SlashCommandContext.() -> Unit)? = null

    public fun handle(block: suspend SlashCommandContext.() -> Unit) {
        handler = block
    }

    internal fun buildOption(): CommandOption = CommandOption.fromOption(
        CommandOption.SubCommandOption(
            name = name,
            description = description,
            options = declaredOptions.toList()
        )
    )
}

@DiskordDsl
public class SubcommandGroupBuilder(
    public val name: String,
    public val description: String
) {
    internal val subcommands: MutableList<SubcommandBuilder> = mutableListOf()

    public fun subcommand(name: String, description: String, block: SubcommandBuilder.() -> Unit) {
        subcommands += SubcommandBuilder(name, description).apply(block)
    }

    internal fun buildOption(): CommandOption = CommandOption.fromOption(
        CommandOption.SubCommandGroupOption(
            name = name,
            description = description,
            options = subcommands.map { it.buildOption() }
        )
    )
}

@DiskordDsl
public class CommandGroupBuilder(
    public val name: String,
    public val description: String
) {
    public var defaultMemberPermissions: Permissions? = null
    public var allowedInDms: Boolean = true
    public var nsfw: Boolean = false

    internal val subcommands: MutableList<SubcommandBuilder> = mutableListOf()
    internal val subgroups: MutableList<SubcommandGroupBuilder> = mutableListOf()

    public fun subcommand(name: String, description: String, block: SubcommandBuilder.() -> Unit) {
        subcommands += SubcommandBuilder(name, description).apply(block)
    }

    public fun subgroup(name: String, description: String, block: SubcommandGroupBuilder.() -> Unit) {
        subgroups += SubcommandGroupBuilder(name, description).apply(block)
    }

    internal fun buildCommand(): CreateCommand = CreateCommand(
        name = name,
        description = description,
        options = subcommands.map { it.buildOption() } + subgroups.map { it.buildOption() },
        defaultPermission = defaultMemberPermissions,
        allowedInDms = allowedInDms,
        nsfw = nsfw,
        type = CommandType.ChatInput
    )
}

@DiskordDsl
public class UserCommandBuilder(public val name: String) {
    public var defaultMemberPermissions: Permissions? = null
    public var allowedInDms: Boolean = true

    internal var handler: (suspend UserCommandContext.() -> Unit)? = null

    public fun handle(block: suspend UserCommandContext.() -> Unit) {
        handler = block
    }

    internal fun buildCommand(): CreateCommand = CreateCommand(
        name = name,
        defaultPermission = defaultMemberPermissions,
        allowedInDms = allowedInDms,
        type = CommandType.User
    )
}

@DiskordDsl
public class MessageCommandBuilder(public val name: String) {
    public var defaultMemberPermissions: Permissions? = null
    public var allowedInDms: Boolean = true

    internal var handler: (suspend MessageCommandContext.() -> Unit)? = null

    public fun handle(block: suspend MessageCommandContext.() -> Unit) {
        handler = block
    }

    internal fun buildCommand(): CreateCommand = CreateCommand(
        name = name,
        defaultPermission = defaultMemberPermissions,
        allowedInDms = allowedInDms,
        type = CommandType.Message
    )
}

/**
 * Scope for declaring application commands (either globally or for a specific guild).
 */
@DiskordDsl
public open class CommandScopeBuilder internal constructor(
    private val addCommand: (CreateCommand) -> Unit,
    private val addRoute: (CommandRouteKey, RegisteredCommandHandler) -> Unit
) {
    public fun slashCommand(name: String, description: String, block: SlashCommandBuilder.() -> Unit) {
        val builder = SlashCommandBuilder(name, description).apply(block)
        val handler = requireNotNull(builder.handler) { "Slash command '$name' must define a handle { } block" }
        addCommand(builder.buildCommand())
        addRoute(
            CommandRouteKey(CommandType.ChatInput, name),
            RegisteredCommandHandler.Slash(handler, builder.autocompleteHandlers.toMap())
        )
    }

    public fun commandGroup(name: String, description: String, block: CommandGroupBuilder.() -> Unit) {
        val builder = CommandGroupBuilder(name, description).apply(block)
        addCommand(builder.buildCommand())

        for (sub in builder.subcommands) {
            val handler = requireNotNull(sub.handler) {
                "Subcommand '$name ${sub.name}' must define a handle { } block"
            }
            addRoute(
                CommandRouteKey(CommandType.ChatInput, name, subcommand = sub.name),
                RegisteredCommandHandler.Slash(handler, sub.autocompleteHandlers.toMap())
            )
        }
        for (group in builder.subgroups) {
            for (sub in group.subcommands) {
                val handler = requireNotNull(sub.handler) {
                    "Subcommand '$name ${group.name} ${sub.name}' must define a handle { } block"
                }
                addRoute(
                    CommandRouteKey(CommandType.ChatInput, name, group = group.name, subcommand = sub.name),
                    RegisteredCommandHandler.Slash(handler, sub.autocompleteHandlers.toMap())
                )
            }
        }
    }

    public fun userCommand(name: String, block: UserCommandBuilder.() -> Unit) {
        val builder = UserCommandBuilder(name).apply(block)
        val handler = requireNotNull(builder.handler) { "User command '$name' must define a handle { } block" }
        addCommand(builder.buildCommand())
        addRoute(CommandRouteKey(CommandType.User, name), RegisteredCommandHandler.UserMenu(handler))
    }

    public fun messageCommand(name: String, block: MessageCommandBuilder.() -> Unit) {
        val builder = MessageCommandBuilder(name).apply(block)
        val handler = requireNotNull(builder.handler) { "Message command '$name' must define a handle { } block" }
        addCommand(builder.buildCommand())
        addRoute(CommandRouteKey(CommandType.Message, name), RegisteredCommandHandler.MessageMenu(handler))
    }
}

/**
 * Top-level DSL for declaring application commands, autocomplete, message components, and modals.
 */
@DiskordDsl
public class InteractionsBuilder {
    public var autoSync: Boolean = true
    public var syncOptions: SyncOptions = SyncOptions.DEFAULT

    private val globalCommands: MutableList<CreateCommand> = mutableListOf()
    private val guildCommands: MutableMap<String, MutableList<CreateCommand>> = mutableMapOf()
    private val commandRoutes: MutableMap<CommandRouteKey, RegisteredCommandHandler> = mutableMapOf()

    private val exactComponentHandlers: MutableMap<String, suspend ComponentContext.() -> Unit> = mutableMapOf()
    private val prefixComponentHandlers: MutableList<Pair<String, suspend ComponentContext.() -> Unit>> = mutableListOf()

    private val exactModalHandlers: MutableMap<String, suspend ModalSubmitContext.() -> Unit> = mutableMapOf()
    private val prefixModalHandlers: MutableList<Pair<String, suspend ModalSubmitContext.() -> Unit>> = mutableListOf()

    private val globalScope = CommandScopeBuilder(
        addCommand = { globalCommands += it },
        addRoute = { key, handler -> commandRoutes[key] = handler }
    )

    public fun slashCommand(name: String, description: String, block: SlashCommandBuilder.() -> Unit) {
        globalScope.slashCommand(name, description, block)
    }

    public fun commandGroup(name: String, description: String, block: CommandGroupBuilder.() -> Unit) {
        globalScope.commandGroup(name, description, block)
    }

    public fun userCommand(name: String, block: UserCommandBuilder.() -> Unit) {
        globalScope.userCommand(name, block)
    }

    public fun messageCommand(name: String, block: MessageCommandBuilder.() -> Unit) {
        globalScope.messageCommand(name, block)
    }

    public fun guild(guildId: String, block: CommandScopeBuilder.() -> Unit) {
        val list = guildCommands.getOrPut(guildId) { mutableListOf() }
        CommandScopeBuilder(
            addCommand = { list += it },
            addRoute = { key, handler -> commandRoutes[key] = handler }
        ).apply(block)
    }

    // ---- Component Handlers ----

    public fun button(customId: String, handler: suspend ComponentContext.() -> Unit) {
        component(customId) {
            if (componentType == ComponentType.BUTTON.code) handler()
        }
    }

    public fun buttonPrefix(prefix: String, handler: suspend ComponentContext.() -> Unit) {
        componentPrefix(prefix) {
            if (componentType == ComponentType.BUTTON.code) handler()
        }
    }

    public fun selectMenu(customId: String, handler: suspend ComponentContext.() -> Unit) {
        component(customId) {
            if (componentType in SELECT_MENU_COMPONENT_TYPES) handler()
        }
    }

    public fun selectMenuPrefix(prefix: String, handler: suspend ComponentContext.() -> Unit) {
        componentPrefix(prefix) {
            if (componentType in SELECT_MENU_COMPONENT_TYPES) handler()
        }
    }

    public fun component(customId: String, handler: suspend ComponentContext.() -> Unit) {
        exactComponentHandlers[customId] = handler
    }

    public fun componentPrefix(prefix: String, handler: suspend ComponentContext.() -> Unit) {
        prefixComponentHandlers += prefix to handler
    }

    // ---- Modal Handlers ----

    public fun modal(customId: String, handler: suspend ModalSubmitContext.() -> Unit) {
        exactModalHandlers[customId] = handler
    }

    public fun modalPrefix(prefix: String, handler: suspend ModalSubmitContext.() -> Unit) {
        prefixModalHandlers += prefix to handler
    }

    internal fun build(): InteractionRouter {
        val declaration = InteractionDeclaration(
            globalCommands = globalCommands.toList(),
            guildCommands = guildCommands.mapValues { it.value.toList() }
        )
        return InteractionRouter(
            declaration = declaration,
            autoSync = autoSync,
            syncOptions = syncOptions,
            commandRoutes = commandRoutes.toMap(),
            exactComponentHandlers = exactComponentHandlers.toMap(),
            prefixComponentHandlers = prefixComponentHandlers.sortedByDescending { it.first.length },
            exactModalHandlers = exactModalHandlers.toMap(),
            prefixModalHandlers = prefixModalHandlers.sortedByDescending { it.first.length }
        )
    }

    private companion object {
        private val SELECT_MENU_COMPONENT_TYPES = setOf(
            ComponentType.STRING_SELECT.code,
            ComponentType.USER_SELECT.code,
            ComponentType.ROLE_SELECT.code,
            ComponentType.MENTIONABLE_SELECT.code,
            ComponentType.CHANNEL_SELECT.code
        )
    }
}

/**
 * Consumer of [BotEvents.interactionCreate] that routes slash commands, context menus, autocomplete,
 * message components, and modal submissions, and syncs command declarations via [InteractionRegistrar].
 */
public class InteractionRouter internal constructor(
    public val declaration: InteractionDeclaration,
    public val autoSync: Boolean,
    public val syncOptions: SyncOptions,
    private val commandRoutes: Map<CommandRouteKey, RegisteredCommandHandler>,
    private val exactComponentHandlers: Map<String, suspend ComponentContext.() -> Unit>,
    private val prefixComponentHandlers: List<Pair<String, suspend ComponentContext.() -> Unit>>,
    private val exactModalHandlers: Map<String, suspend ModalSubmitContext.() -> Unit>,
    private val prefixModalHandlers: List<Pair<String, suspend ModalSubmitContext.() -> Unit>>
) {
    private val logger = KotlinLogging.logger {}
    private val modalMutex = Mutex()
    private val oneShotModals: MutableMap<String, suspend ModalSubmitContext.() -> Unit> = mutableMapOf()

    public val hasHandlers: Boolean
        get() = commandRoutes.isNotEmpty() ||
            exactComponentHandlers.isNotEmpty() ||
            prefixComponentHandlers.isNotEmpty() ||
            exactModalHandlers.isNotEmpty() ||
            prefixModalHandlers.isNotEmpty()

    /**
     * Subscribes this router to [BotEvents.interactionCreate].
     */
    internal fun attach(events: BotEvents, rest: RestClient): Job? {
        if (!hasHandlers) return null
        return events.on(events.interactionCreate) { interaction ->
            handleInteraction(interaction, rest)
        }
    }

    /**
     * Synchronizes all declared global and guild commands using [InteractionRegistrar].
     */
    public suspend fun sync(registrar: InteractionRegistrar): MultiScopeSyncResult {
        return registrar.sync(declaration, syncOptions)
    }

    internal suspend fun handleInteraction(interaction: Interaction, rest: RestClient) {
        when (interaction) {
            is InteractionPing -> {
                InteractionClient(interaction.applicationId, interaction.token, rest)
                    .createInteractionResponse(interaction.id, PingResponse)
            }
            is ApplicationCommand -> handleCommand(interaction, rest)
            is AutocompletePrompt -> handleAutocomplete(interaction, rest)
            is MessageComponent -> handleComponent(interaction, rest)
            is ModalSubmit -> handleModal(interaction, rest)
        }
    }

    private suspend fun handleCommand(interaction: ApplicationCommand, rest: RestClient) {
        when (val data = interaction.data) {
            is ApplicationCommand.ChatData -> {
                val (key, leafOptions) = extractChatRoute(data.commandName, data.options)
                val registered = commandRoutes[key] as? RegisteredCommandHandler.Slash ?: run {
                    logger.debug { "No slash command handler registered for $key" }
                    return
                }
                val optionData = OptionInvocationData(leafOptions.associateBy { it.name }, data.resolvedResources)
                val ctx = SlashCommandContext(interaction, optionData, rest, ::registerOneShotModalSync)
                registered.handler.invoke(ctx)
            }
            is ApplicationCommand.UserData -> {
                val key = CommandRouteKey(CommandType.User, data.commandName)
                val registered = commandRoutes[key] as? RegisteredCommandHandler.UserMenu ?: return
                val targetId = data.targetId ?: return
                val targetUser = data.convertedUsersRolesChannels?.users?.get(targetId) ?: return
                val targetMember = data.convertedUsersRolesChannels?.members?.get(targetId)
                val ctx = UserCommandContext(interaction, targetUser, targetMember, rest, ::registerOneShotModalSync)
                registered.handler.invoke(ctx)
            }
            is ApplicationCommand.MessageData -> {
                val key = CommandRouteKey(CommandType.Message, data.commandName)
                val registered = commandRoutes[key] as? RegisteredCommandHandler.MessageMenu ?: return
                val targetId = data.targetId ?: return
                val targetMessage = data.convertedUsersRolesChannels?.messages?.get(targetId) ?: return
                val ctx = MessageCommandContext(interaction, targetMessage, rest, ::registerOneShotModalSync)
                registered.handler.invoke(ctx)
            }
            is ApplicationCommand.PrimaryEntryPointData -> {
                logger.debug { "Ignoring unhandled PrimaryEntryPoint command: ${data.commandName}" }
            }
        }
    }

    private suspend fun handleAutocomplete(interaction: AutocompletePrompt, rest: RestClient) {
        val data = interaction.data ?: return
        val (key, leafOptions) = extractChatRoute(data.name, data.options)
        val registered = commandRoutes[key] as? RegisteredCommandHandler.Slash ?: return

        val focused = findFocusedOption(leafOptions) ?: return
        val autocompleteHandler = registered.autocompleteHandlers[focused.first] ?: return
        val optionData = OptionInvocationData(leafOptions.associateBy { it.name }, data.resolved)
        val ctx = AutocompleteContext<Any?>(
            prompt = interaction,
            focusedOptionName = focused.first,
            focusedValue = focused.second,
            optionData = optionData,
            rest = rest
        )
        autocompleteHandler(ctx)
    }

    private suspend fun handleComponent(interaction: MessageComponent, rest: RestClient) {
        val customId = interaction.data.customId
        val handler = exactComponentHandlers[customId]
            ?: prefixComponentHandlers.firstOrNull { (prefix, _) -> customId.startsWith(prefix) }?.second
            ?: run {
                logger.debug { "No component handler registered for customId='$customId'" }
                return
            }
        val ctx = ComponentContext(interaction, rest, ::registerOneShotModalSync)
        handler.invoke(ctx)
    }

    private suspend fun handleModal(interaction: ModalSubmit, rest: RestClient) {
        val customId = interaction.data.modalCustomId
        val oneShot = modalMutex.withLock { oneShotModals.remove(customId) }
        val handler = oneShot
            ?: exactModalHandlers[customId]
            ?: prefixModalHandlers.firstOrNull { (prefix, _) -> customId.startsWith(prefix) }?.second
            ?: run {
                logger.debug { "No modal handler registered for customId='$customId'" }
                return
            }
        val ctx = ModalSubmitContext(interaction, rest, ::registerOneShotModalSync)
        handler.invoke(ctx)
    }

    private fun registerOneShotModalSync(customId: String, handler: suspend ModalSubmitContext.() -> Unit) {
        oneShotModals[customId] = handler
    }

    private fun extractChatRoute(
        commandName: String,
        options: List<CommandInteractionOptionResponse>
    ): Pair<CommandRouteKey, List<CommandInteractionOptionResponse>> {
        val first = options.firstOrNull()
        return when (first) {
            is SubCommandGroupResponse -> {
                val sub = first.options.firstOrNull() as? SubCommandResponse
                val key = CommandRouteKey(CommandType.ChatInput, commandName, group = first.name, subcommand = sub?.name)
                key to (sub?.options ?: emptyList())
            }
            is SubCommandResponse -> {
                val key = CommandRouteKey(CommandType.ChatInput, commandName, subcommand = first.name)
                key to first.options
            }
            else -> CommandRouteKey(CommandType.ChatInput, commandName) to options
        }
    }

    private fun findFocusedOption(options: List<CommandInteractionOptionResponse>): Pair<String, String>? {
        for (opt in options) {
            when (opt) {
                is StringResponse -> if (opt.focused) return opt.name to opt.value.orEmpty()
                is IntegerResponse -> if (opt.focused) return opt.name to (opt.value?.toString() ?: "")
                is NumberResponse -> if (opt.focused) return opt.name to (opt.value?.toString() ?: "")
                else -> {}
            }
        }
        return null
    }
}
