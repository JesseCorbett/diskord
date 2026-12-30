package com.jessecorbett.diskord.bot.interaction

import com.jessecorbett.diskord.DiskordDsl
import com.jessecorbett.diskord.api.common.ComponentType
import com.jessecorbett.diskord.api.common.Permissions
import com.jessecorbett.diskord.api.interaction.ApplicationCommand
import com.jessecorbett.diskord.api.interaction.AutocompletePrompt
import com.jessecorbett.diskord.api.interaction.CommandIntegrationType
import com.jessecorbett.diskord.api.interaction.CommandInteractionOptionResponse
import com.jessecorbett.diskord.api.interaction.CreateCommand
import com.jessecorbett.diskord.api.interaction.IntegerResponse
import com.jessecorbett.diskord.api.interaction.Interaction
import com.jessecorbett.diskord.api.interaction.InteractionClient
import com.jessecorbett.diskord.api.interaction.InteractionContextType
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
import com.jessecorbett.diskord.api.interaction.command.EntryPointCommandHandlerType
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
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeMark
import kotlin.time.TimeSource

internal data class CommandRouteKey(
    val type: CommandType,
    val name: String,
    val group: String? = null,
    val subcommand: String? = null,
    val guildId: String? = null
)

internal data class ComponentHandlerEntry(
    val key: String,
    val componentTypes: Set<Int>?,
    val handler: suspend ComponentContext.() -> Unit
)

internal sealed class RegisteredCommandHandler {
    data class Slash(
        val handler: suspend SlashCommandContext.() -> Unit,
        val autocompleteHandlers: Map<String, suspend (AutocompleteContext<Any?>) -> Unit>
    ) : RegisteredCommandHandler()

    data class UserMenu(val handler: suspend UserCommandContext.() -> Unit) : RegisteredCommandHandler()
    data class MessageMenu(val handler: suspend MessageCommandContext.() -> Unit) : RegisteredCommandHandler()
    data class PrimaryEntryPoint(val handler: suspend PrimaryEntryPointCommandContext.() -> Unit) : RegisteredCommandHandler()
}

@DiskordDsl
public class SlashCommandBuilder(
    public val name: String,
    public val description: String
) : OptionDeclaringBuilder() {
    public var defaultMemberPermissions: Permissions? = null
    public var contexts: Set<InteractionContextType>? = null
    public var integrationTypes: Set<CommandIntegrationType>? = null
    public var localizedNames: Map<String, String>? = null
    public var localizedDescriptions: Map<String, String>? = null
    public var nsfw: Boolean = false

    internal var handler: (suspend SlashCommandContext.() -> Unit)? = null

    public fun handle(block: suspend SlashCommandContext.() -> Unit) {
        handler = block
    }

    internal fun buildCommand(): CreateCommand = CreateCommand(
        name = name,
        localizedNames = localizedNames,
        description = description,
        localizedDescriptions = localizedDescriptions,
        options = declaredOptions.takeIf { it.isNotEmpty() },
        defaultPermission = defaultMemberPermissions,
        nsfw = nsfw,
        type = CommandType.ChatInput,
        integrationTypes = integrationTypes,
        contexts = contexts
    )
}

@DiskordDsl
public class SubcommandBuilder(
    public val name: String,
    public val description: String
) : OptionDeclaringBuilder() {
    public var localizedNames: Map<String, String> = emptyMap()
    public var localizedDescriptions: Map<String, String> = emptyMap()

    internal var handler: (suspend SlashCommandContext.() -> Unit)? = null

    public fun handle(block: suspend SlashCommandContext.() -> Unit) {
        handler = block
    }

    internal fun buildOption(): CommandOption = CommandOption.fromOption(
        CommandOption.SubCommandOption(
            name = name,
            localizedNames = localizedNames,
            description = description,
            localizedDescriptions = localizedDescriptions,
            options = declaredOptions.toList()
        )
    )
}

@DiskordDsl
public class SubcommandGroupBuilder(
    public val name: String,
    public val description: String
) {
    public var localizedNames: Map<String, String> = emptyMap()
    public var localizedDescriptions: Map<String, String> = emptyMap()

    internal val subcommands: MutableList<SubcommandBuilder> = mutableListOf()

    public fun subcommand(name: String, description: String, block: SubcommandBuilder.() -> Unit) {
        subcommands += SubcommandBuilder(name, description).apply(block)
    }

    internal fun buildOption(): CommandOption = CommandOption.fromOption(
        CommandOption.SubCommandGroupOption(
            name = name,
            localizedNames = localizedNames,
            description = description,
            localizedDescriptions = localizedDescriptions,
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
    public var contexts: Set<InteractionContextType>? = null
    public var integrationTypes: Set<CommandIntegrationType>? = null
    public var localizedNames: Map<String, String>? = null
    public var localizedDescriptions: Map<String, String>? = null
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
        localizedNames = localizedNames,
        description = description,
        localizedDescriptions = localizedDescriptions,
        options = subcommands.map { it.buildOption() } + subgroups.map { it.buildOption() },
        defaultPermission = defaultMemberPermissions,
        nsfw = nsfw,
        type = CommandType.ChatInput,
        integrationTypes = integrationTypes,
        contexts = contexts
    )
}

@DiskordDsl
public class UserCommandBuilder(public val name: String) {
    public var defaultMemberPermissions: Permissions? = null
    public var contexts: Set<InteractionContextType>? = null
    public var integrationTypes: Set<CommandIntegrationType>? = null
    public var localizedNames: Map<String, String>? = null
    public var nsfw: Boolean = false

    internal var handler: (suspend UserCommandContext.() -> Unit)? = null

    public fun handle(block: suspend UserCommandContext.() -> Unit) {
        handler = block
    }

    internal fun buildCommand(): CreateCommand = CreateCommand(
        name = name,
        localizedNames = localizedNames,
        defaultPermission = defaultMemberPermissions,
        nsfw = nsfw,
        type = CommandType.User,
        integrationTypes = integrationTypes,
        contexts = contexts
    )
}

@DiskordDsl
public class MessageCommandBuilder(public val name: String) {
    public var defaultMemberPermissions: Permissions? = null
    public var contexts: Set<InteractionContextType>? = null
    public var integrationTypes: Set<CommandIntegrationType>? = null
    public var localizedNames: Map<String, String>? = null
    public var nsfw: Boolean = false

    internal var handler: (suspend MessageCommandContext.() -> Unit)? = null

    public fun handle(block: suspend MessageCommandContext.() -> Unit) {
        handler = block
    }

    internal fun buildCommand(): CreateCommand = CreateCommand(
        name = name,
        localizedNames = localizedNames,
        defaultPermission = defaultMemberPermissions,
        nsfw = nsfw,
        type = CommandType.Message,
        integrationTypes = integrationTypes,
        contexts = contexts
    )
}

@DiskordDsl
public class PrimaryEntryPointCommandBuilder(
    public val name: String,
    public val description: String
) {
    public var handlerType: EntryPointCommandHandlerType = EntryPointCommandHandlerType.APP_HANDLER
    public var defaultMemberPermissions: Permissions? = null
    public var contexts: Set<InteractionContextType>? = null
    public var integrationTypes: Set<CommandIntegrationType>? = null
    public var localizedNames: Map<String, String>? = null
    public var localizedDescriptions: Map<String, String>? = null
    public var nsfw: Boolean = false

    internal var handler: (suspend PrimaryEntryPointCommandContext.() -> Unit)? = null

    public fun handle(block: suspend PrimaryEntryPointCommandContext.() -> Unit) {
        handler = block
    }

    internal fun buildCommand(): CreateCommand = CreateCommand(
        name = name,
        localizedNames = localizedNames,
        description = description,
        localizedDescriptions = localizedDescriptions,
        defaultPermission = defaultMemberPermissions,
        nsfw = nsfw,
        type = CommandType.PrimaryEntryPoint,
        integrationTypes = integrationTypes,
        contexts = contexts,
        handler = handlerType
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

    public fun primaryEntryPointCommand(
        name: String,
        description: String,
        block: PrimaryEntryPointCommandBuilder.() -> Unit
    ) {
        val builder = PrimaryEntryPointCommandBuilder(name, description).apply(block)
        if (builder.handlerType == EntryPointCommandHandlerType.APP_HANDLER) {
            requireNotNull(builder.handler) {
                "Primary entry point command '$name' with APP_HANDLER must define a handle { } block"
            }
        }
        addCommand(builder.buildCommand())
        builder.handler?.let { handler ->
            addRoute(
                CommandRouteKey(CommandType.PrimaryEntryPoint, name),
                RegisteredCommandHandler.PrimaryEntryPoint(handler)
            )
        }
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

    private val exactComponentHandlers: MutableList<ComponentHandlerEntry> = mutableListOf()
    private val prefixComponentHandlers: MutableList<ComponentHandlerEntry> = mutableListOf()

    private val exactModalHandlers: MutableMap<String, suspend ModalSubmitContext.() -> Unit> = mutableMapOf()
    private val prefixModalHandlers: MutableList<Pair<String, suspend ModalSubmitContext.() -> Unit>> = mutableListOf()

    private val globalScope = CommandScopeBuilder(
        addCommand = { globalCommands += it },
        addRoute = { key, handler -> commandRoutes[key.copy(guildId = null)] = handler }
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

    public fun primaryEntryPointCommand(
        name: String,
        description: String,
        block: PrimaryEntryPointCommandBuilder.() -> Unit
    ) {
        globalScope.primaryEntryPointCommand(name, description, block)
    }

    public fun guild(guildId: String, block: CommandScopeBuilder.() -> Unit) {
        val list = guildCommands.getOrPut(guildId) { mutableListOf() }
        CommandScopeBuilder(
            addCommand = { list += it },
            addRoute = { key, handler -> commandRoutes[key.copy(guildId = guildId)] = handler }
        ).apply(block)
    }

    // ---- Component Handlers ----

    public fun button(customId: String, handler: suspend ComponentContext.() -> Unit) {
        exactComponentHandlers.removeAll { it.key == customId && it.componentTypes == BUTTON_COMPONENT_TYPES }
        exactComponentHandlers += ComponentHandlerEntry(customId, BUTTON_COMPONENT_TYPES, handler)
    }

    public fun buttonPrefix(prefix: String, handler: suspend ComponentContext.() -> Unit) {
        prefixComponentHandlers += ComponentHandlerEntry(prefix, BUTTON_COMPONENT_TYPES, handler)
    }

    public fun selectMenu(customId: String, handler: suspend ComponentContext.() -> Unit) {
        exactComponentHandlers.removeAll { it.key == customId && it.componentTypes == SELECT_MENU_COMPONENT_TYPES }
        exactComponentHandlers += ComponentHandlerEntry(customId, SELECT_MENU_COMPONENT_TYPES, handler)
    }

    public fun selectMenuPrefix(prefix: String, handler: suspend ComponentContext.() -> Unit) {
        prefixComponentHandlers += ComponentHandlerEntry(prefix, SELECT_MENU_COMPONENT_TYPES, handler)
    }

    public fun menuActionItem(customId: String, handler: suspend ComponentContext.() -> Unit) {
        exactComponentHandlers.removeAll { it.key == customId && it.componentTypes == MENU_ACTION_COMPONENT_TYPES }
        exactComponentHandlers += ComponentHandlerEntry(customId, MENU_ACTION_COMPONENT_TYPES, handler)
    }

    public fun menuActionItemPrefix(prefix: String, handler: suspend ComponentContext.() -> Unit) {
        prefixComponentHandlers += ComponentHandlerEntry(prefix, MENU_ACTION_COMPONENT_TYPES, handler)
    }

    public fun component(customId: String, handler: suspend ComponentContext.() -> Unit) {
        exactComponentHandlers.removeAll { it.key == customId && it.componentTypes == null }
        exactComponentHandlers += ComponentHandlerEntry(customId, null, handler)
    }

    public fun componentPrefix(prefix: String, handler: suspend ComponentContext.() -> Unit) {
        prefixComponentHandlers += ComponentHandlerEntry(prefix, null, handler)
    }

    // ---- Modal Handlers ----

    public fun modal(customId: String, handler: suspend ModalSubmitContext.() -> Unit) {
        exactModalHandlers[customId] = handler
    }

    public fun modalPrefix(prefix: String, handler: suspend ModalSubmitContext.() -> Unit) {
        prefixModalHandlers += prefix to handler
    }

    internal fun build(syncGlobalWhenEmpty: Boolean = true): InteractionRouter {
        val declaration = InteractionDeclaration(
            globalCommands = globalCommands.toList(),
            syncGlobalScope = syncGlobalWhenEmpty && autoSync,
            guildCommands = guildCommands.mapValues { it.value.toList() }
        )
        return InteractionRouter(
            declaration = declaration,
            autoSync = autoSync,
            syncOptions = syncOptions,
            commandRoutes = commandRoutes.toMap(),
            exactComponentHandlers = exactComponentHandlers.toList(),
            prefixComponentHandlers = prefixComponentHandlers.sortedByDescending { it.key.length },
            exactModalHandlers = exactModalHandlers.toMap(),
            prefixModalHandlers = prefixModalHandlers.sortedByDescending { it.first.length }
        )
    }

    private companion object {
        private val BUTTON_COMPONENT_TYPES = setOf(ComponentType.BUTTON.code)
        private val MENU_ACTION_COMPONENT_TYPES = setOf(ComponentType.MENU_ACTION_ITEM.code)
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
    private val exactComponentHandlers: List<ComponentHandlerEntry>,
    private val prefixComponentHandlers: List<ComponentHandlerEntry>,
    private val exactModalHandlers: Map<String, suspend ModalSubmitContext.() -> Unit>,
    private val prefixModalHandlers: List<Pair<String, suspend ModalSubmitContext.() -> Unit>>,
    private val oneShotModalTtl: Duration = 15.minutes
) {
    private data class OneShotModalKey(val customId: String, val userId: String?)

    private data class OneShotModalEntry(
        val handler: suspend ModalSubmitContext.() -> Unit,
        val registeredAt: TimeMark
    )

    private val logger = KotlinLogging.logger {}
    private val modalMutex = Mutex()
    private val oneShotModals: MutableMap<OneShotModalKey, OneShotModalEntry> = mutableMapOf()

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

    private fun resolveCommandRoute(key: CommandRouteKey, guildId: String?): RegisteredCommandHandler? {
        if (guildId != null) {
            commandRoutes[key.copy(guildId = guildId)]?.let { return it }
        }
        return commandRoutes[key.copy(guildId = null)]
    }

    private suspend fun handleCommand(interaction: ApplicationCommand, rest: RestClient) {
        when (val data = interaction.data) {
            is ApplicationCommand.ChatData -> {
                val (key, leafOptions) = extractChatRoute(data.commandName, data.options)
                val registered = resolveCommandRoute(key, interaction.guildId) as? RegisteredCommandHandler.Slash ?: run {
                    logger.debug { "No slash command handler registered for $key" }
                    return
                }
                val optionData = OptionInvocationData(leafOptions.associateBy { it.name }, data.resolvedResources)
                val ctx = SlashCommandContext(interaction, optionData, rest, ::registerOneShotModal, ::unregisterOneShotModal)
                registered.handler.invoke(ctx)
            }
            is ApplicationCommand.UserData -> {
                val key = CommandRouteKey(CommandType.User, data.commandName)
                val registered = resolveCommandRoute(key, interaction.guildId) as? RegisteredCommandHandler.UserMenu ?: return
                val targetId = data.targetId ?: return
                val targetUser = data.convertedUsersRolesChannels?.users?.get(targetId) ?: return
                val targetMember = data.convertedUsersRolesChannels?.members?.get(targetId)
                val ctx = UserCommandContext(interaction, targetUser, targetMember, rest, ::registerOneShotModal, ::unregisterOneShotModal)
                registered.handler.invoke(ctx)
            }
            is ApplicationCommand.MessageData -> {
                val key = CommandRouteKey(CommandType.Message, data.commandName)
                val registered = resolveCommandRoute(key, interaction.guildId) as? RegisteredCommandHandler.MessageMenu ?: return
                val targetId = data.targetId ?: return
                val targetMessage = data.convertedUsersRolesChannels?.messages?.get(targetId) ?: return
                val ctx = MessageCommandContext(interaction, targetMessage, rest, ::registerOneShotModal, ::unregisterOneShotModal)
                registered.handler.invoke(ctx)
            }
            is ApplicationCommand.PrimaryEntryPointData -> {
                val key = CommandRouteKey(CommandType.PrimaryEntryPoint, data.commandName)
                val registered = resolveCommandRoute(key, interaction.guildId) as? RegisteredCommandHandler.PrimaryEntryPoint ?: run {
                    logger.debug { "No PrimaryEntryPoint command handler registered for $key" }
                    return
                }
                val ctx = PrimaryEntryPointCommandContext(interaction, rest, ::registerOneShotModal, ::unregisterOneShotModal)
                registered.handler.invoke(ctx)
            }
        }
    }

    private suspend fun handleAutocomplete(interaction: AutocompletePrompt, rest: RestClient) {
        val data = interaction.data ?: return
        val (key, leafOptions) = extractChatRoute(data.name, data.options)
        val registered = resolveCommandRoute(key, interaction.guildId) as? RegisteredCommandHandler.Slash ?: return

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
        val componentType = interaction.data.type
        val handler = exactComponentHandlers.firstOrNull {
            it.key == customId && (it.componentTypes == null || componentType in it.componentTypes)
        }?.handler
            ?: prefixComponentHandlers.firstOrNull {
                customId.startsWith(it.key) && (it.componentTypes == null || componentType in it.componentTypes)
            }?.handler
            ?: run {
                logger.debug { "No component handler registered for customId='$customId' (type=$componentType)" }
                return
            }
        val ctx = ComponentContext(interaction, rest, ::registerOneShotModal, ::unregisterOneShotModal)
        handler.invoke(ctx)
    }

    private suspend fun handleModal(interaction: ModalSubmit, rest: RestClient) {
        val customId = interaction.data.modalCustomId
        val userId = interaction.user?.id ?: interaction.member?.user?.id
        val oneShot = modalMutex.withLock {
            pruneExpiredModalsLocked()
            oneShotModals.remove(OneShotModalKey(customId, userId))?.handler
                ?: oneShotModals.remove(OneShotModalKey(customId, null))?.handler
        }
        val handler = oneShot
            ?: exactModalHandlers[customId]
            ?: prefixModalHandlers.firstOrNull { (prefix, _) -> customId.startsWith(prefix) }?.second
            ?: run {
                logger.debug { "No modal handler registered for customId='$customId'" }
                return
            }
        val ctx = ModalSubmitContext(interaction, rest, ::registerOneShotModal, ::unregisterOneShotModal)
        handler.invoke(ctx)
    }

    private suspend fun registerOneShotModal(
        customId: String,
        userId: String?,
        handler: suspend ModalSubmitContext.() -> Unit
    ) {
        modalMutex.withLock {
            pruneExpiredModalsLocked()
            oneShotModals[OneShotModalKey(customId, userId)] = OneShotModalEntry(handler, TimeSource.Monotonic.markNow())
        }
    }

    private suspend fun unregisterOneShotModal(customId: String, userId: String?) {
        modalMutex.withLock {
            oneShotModals.remove(OneShotModalKey(customId, userId))
        }
    }

    private fun pruneExpiredModalsLocked() {
        val iterator = oneShotModals.entries.iterator()
        while (iterator.hasNext()) {
            if (iterator.next().value.registeredAt.elapsedNow() > oneShotModalTtl) {
                iterator.remove()
            }
        }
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
