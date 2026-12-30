package com.jessecorbett.diskord.bot

import com.jessecorbett.diskord.AutoGateway
import com.jessecorbett.diskord.DiskordDsl
import com.jessecorbett.diskord.api.application.ApplicationClient
import com.jessecorbett.diskord.api.common.UserStatus
import com.jessecorbett.diskord.api.gateway.GatewayDispatchEvent
import com.jessecorbett.diskord.api.gateway.GatewaySession
import com.jessecorbett.diskord.api.gateway.commands.RequestChannelInfo
import com.jessecorbett.diskord.api.gateway.commands.RequestGuildMembers
import com.jessecorbett.diskord.api.gateway.commands.RequestSoundboardSounds
import com.jessecorbett.diskord.api.gateway.commands.UpdateStatus
import com.jessecorbett.diskord.api.gateway.commands.UpdateVoiceState
import com.jessecorbett.diskord.api.gateway.model.GatewayIntent
import com.jessecorbett.diskord.api.gateway.model.GatewayIntents
import com.jessecorbett.diskord.api.gateway.model.UserStatusActivity
import com.jessecorbett.diskord.api.interaction.CommandClient
import com.jessecorbett.diskord.bot.events.BotEvents
import com.jessecorbett.diskord.bot.interaction.InteractionRouter
import com.jessecorbett.diskord.bot.interaction.InteractionsBuilder
import com.jessecorbett.diskord.internal.client.RestClient
import com.jessecorbett.diskord.util.interaction.InteractionRegistrar
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlin.concurrent.Volatile

/**
 * Top-level DSL entry point: builds, starts, and blocks a [DiskordBot] until stopped.
 */
public suspend fun bot(token: String, configure: BotBuilder.() -> Unit) {
    val instance = buildBot(token, configure)
    try {
        instance.start()
        instance.block()
    } finally {
        instance.stop()
    }
}

/**
 * Builds a configured [DiskordBot] without starting its gateway connection (useful for manual lifecycle
 * control or unit testing).
 */
public fun buildBot(token: String, configure: BotBuilder.() -> Unit): DiskordBot {
    return BotBuilder(token).apply(configure).build()
}

@DiskordDsl
public class BotBuilder internal constructor(private val token: String) {
    /**
     * Optional explicit intents override. When `null` (default), intents are automatically computed
     * from all event properties accessed in [events] plus [extraIntents].
     */
    public var intentsOverride: GatewayIntents? = null

    /**
     * Additional intents (e.g., [GatewayIntent.MESSAGE_CONTENT]) merged with auto-inferred intents.
     */
    public var extraIntents: GatewayIntents = GatewayIntents.NONE

    /**
     * Optional custom [RestClient] (e.g., backed by a mock Ktor engine in tests).
     */
    public var restClient: RestClient? = null

    /**
     * Optional custom root [SharedFlow] of [GatewayDispatchEvent]s (primarily for testing without a WebSocket).
     */
    public var eventSource: SharedFlow<GatewayDispatchEvent>? = null

    /**
     * Dispatcher used for bot coroutines and gateway sessions.
     */
    public var dispatcher: CoroutineDispatcher = Dispatchers.Default

    /**
     * Optional initial presence sent in the Gateway `IDENTIFY` payload on connect.
     */
    public var initialPresence: UpdateStatus? = null

    private val eventConfigBlocks: MutableList<BotEvents.() -> Unit> = mutableListOf()
    private val interactionsBuilder = InteractionsBuilder()
    private var interactionsConfigured: Boolean = false
    private var errorHandler: (suspend (Throwable) -> Unit)? = null

    public fun extraIntent(vararg intents: GatewayIntent) {
        extraIntents += intents.toList()
    }

    public operator fun GatewayIntent.unaryPlus() {
        extraIntent(this)
    }

    public operator fun GatewayIntents.unaryPlus() {
        extraIntents += this
    }

    public fun events(block: BotEvents.() -> Unit) {
        eventConfigBlocks += block
    }

    public fun interactions(block: InteractionsBuilder.() -> Unit) {
        interactionsConfigured = true
        interactionsBuilder.apply(block)
    }

    public fun onError(handler: suspend (Throwable) -> Unit) {
        errorHandler = handler
    }

    internal fun build(): DiskordBot {
        val ownsRest = restClient == null
        val rest = restClient ?: RestClient.default(token)
        val botScope = CoroutineScope(SupervisorJob() + dispatcher)

        val sharedSink: MutableSharedFlow<GatewayDispatchEvent>? =
            if (eventSource == null) {
                MutableSharedFlow(extraBufferCapacity = GatewaySession.DEFAULT_EVENT_BUFFER_CAPACITY)
            } else {
                null
            }
        val rootFlow: SharedFlow<GatewayDispatchEvent> = eventSource ?: sharedSink!!.asSharedFlow()

        val botEvents = if (errorHandler != null) {
            BotEvents(rootFlow, botScope, rest, errorHandler!!)
        } else {
            BotEvents(rootFlow, botScope, rest)
        }

        // Run user event blocks now so custom getters record required intents before gateway IDENTIFY
        eventConfigBlocks.forEach { it.invoke(botEvents) }

        val router = interactionsBuilder.build(syncGlobalWhenEmpty = interactionsConfigured)
        router.attach(botEvents, rest)

        val effectiveIntents = intentsOverride ?: (botEvents.requiredIntents + extraIntents)

        val gateway = sharedSink?.let { sink ->
            AutoGateway(
                token = token,
                intents = effectiveIntents,
                restClient = rest,
                eventSink = sink,
                sessionDispatcher = dispatcher,
                initialPresence = initialPresence
            )
        }

        return DiskordBot(
            rest = rest,
            ownsRestClient = ownsRest,
            botScope = botScope,
            events = botEvents,
            interactions = router,
            intents = effectiveIntents,
            gateway = gateway
        )
    }
}

/**
 * Core Diskord bot instance orchestrating the event [SharedFlow] tree, [InteractionRouter],
 * [RestClient], and [AutoGateway].
 */
public class DiskordBot internal constructor(
    public override val rest: RestClient,
    private val ownsRestClient: Boolean,
    public val botScope: CoroutineScope,
    public val events: BotEvents,
    public val interactions: InteractionRouter,
    public val intents: GatewayIntents,
    public val gateway: AutoGateway?
) : RestClients {
    private val logger = KotlinLogging.logger {}

    @Volatile
    private var started: Boolean = false

    public val isRunning: Boolean
        get() = started && (gateway?.isRunning ?: true)

    /**
     * Activates the event router, optionally syncs declared application commands, and connects the gateway.
     */
    public suspend fun start() {
        if (started) {
            logger.warn { "Attempted to start a DiskordBot that is already started" }
            return
        }
        started = true

        try {
            // Activate root -> typed SharedFlow routing BEFORE connecting so no early events are missed
            events.activate()

            if (interactions.autoSync &&
                (interactions.declaration.hasGlobalCommands ||
                    interactions.declaration.guildCommands.isNotEmpty() ||
                    interactions.declaration.syncGlobalScope)
            ) {
                val app = ApplicationClient(client = rest).getCurrentApplication()
                val registrar = InteractionRegistrar(CommandClient(app.id, rest))
                val result = interactions.sync(registrar)
                logger.info { "Synced application commands: $result" }
            }

            gateway?.start()
        } catch (t: Throwable) {
            events.stop()
            started = false
            throw t
        }
    }

    /**
     * Suspends until all gateway sessions have stopped.
     */
    public suspend fun block() {
        gateway?.block()
    }

    /**
     * Stops the gateway, cancels bot coroutines, and closes the [RestClient] if owned by this bot.
     */
    public suspend fun stop() {
        if (!started) return
        started = false
        gateway?.stop()
        events.stop()
        botScope.cancel()
        if (ownsRestClient) {
            rest.close()
        }
    }

    public val shardCount: Int
        get() = gateway?.shardCount ?: 0

    public fun sessionForGuild(guildId: String): GatewaySession? = gateway?.sessionForGuild(guildId)

    public suspend fun setStatus(
        status: UserStatus,
        isAfk: Boolean = false,
        idleTime: Long? = null,
        activity: UserStatusActivity? = null
    ) {
        gateway?.setStatus(status, isAfk, idleTime, activity)
    }

    public suspend fun setStatus(
        status: UserStatus,
        activities: List<UserStatusActivity>,
        isAfk: Boolean = false,
        idleTime: Long? = null
    ) {
        gateway?.setStatus(status, activities, isAfk, idleTime)
    }

    public suspend fun requestGuildMembers(request: RequestGuildMembers) {
        gateway?.requestGuildMembers(request)
    }

    public suspend fun updateVoiceState(request: UpdateVoiceState) {
        gateway?.updateVoiceState(request)
    }

    public suspend fun updateVoiceState(
        guildId: String,
        channelId: String?,
        selfMute: Boolean = false,
        selfDeaf: Boolean = false
    ) {
        gateway?.updateVoiceState(guildId, channelId, selfMute, selfDeaf)
    }

    public suspend fun requestSoundboardSounds(request: RequestSoundboardSounds) {
        gateway?.requestSoundboardSounds(request)
    }

    public suspend fun requestChannelInfo(request: RequestChannelInfo) {
        gateway?.requestChannelInfo(request)
    }
}
