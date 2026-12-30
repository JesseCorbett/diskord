package com.jessecorbett.diskord.api.gateway

import com.jessecorbett.diskord.api.common.UserStatus
import com.jessecorbett.diskord.api.exceptions.DiscordCompatibilityException
import com.jessecorbett.diskord.api.gateway.commands.*
import com.jessecorbett.diskord.api.gateway.events.DiscordEvent
import com.jessecorbett.diskord.api.gateway.events.Hello
import com.jessecorbett.diskord.api.gateway.events.Ready
import com.jessecorbett.diskord.api.gateway.model.GatewayIntents
import com.jessecorbett.diskord.api.gateway.model.GatewayMessage
import com.jessecorbett.diskord.api.gateway.model.OpCode
import com.jessecorbett.diskord.api.gateway.model.UserStatusActivity
import com.jessecorbett.diskord.api.global.GatewayBotUrl
import com.jessecorbett.diskord.internal.gateway.platformOsName
import com.jessecorbett.diskord.util.defaultJson
import com.jessecorbett.diskord.util.omitNullsJson
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonPrimitive
import kotlin.concurrent.Volatile
import kotlin.random.Random

public class GatewaySession internal constructor(
    private val token: String,
    private val intents: GatewayIntents,
    private val shardCount: Int,
    private val shardNumber: Int,
    private val eventSink: MutableSharedFlow<GatewayDispatchEvent>,
    socketFactory: (
        emitMessage: suspend (GatewayMessage) -> Unit,
        onDisconnect: suspend (WebSocketCloseCode?, Short?, Throwable?) -> Unit
    ) -> GatewaySocket,
    heartbeatDispatcher: CoroutineDispatcher = Dispatchers.Default,
    dispatchDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val jitterProvider: () -> Double = { Random.nextDouble() },
    private val initialPresence: UpdateStatus? = null
) {
    public constructor(
        token: String,
        gatewayBotUrl: GatewayBotUrl,
        intents: GatewayIntents,
        shardCount: Int = gatewayBotUrl.shards,
        shardNumber: Int = 0,
        eventSink: MutableSharedFlow<GatewayDispatchEvent> = MutableSharedFlow(extraBufferCapacity = DEFAULT_EVENT_BUFFER_CAPACITY),
        initialPresence: UpdateStatus? = null
    ) : this(
        token = token,
        intents = intents,
        shardCount = shardCount,
        shardNumber = shardNumber,
        eventSink = eventSink,
        socketFactory = { emitMessage, onDisconnect ->
            SocketManager(gatewayBotUrl.url, emitMessage, onDisconnect)
        },
        initialPresence = initialPresence
    )

    public companion object {
        public const val DEFAULT_EVENT_BUFFER_CAPACITY: Int = 256
    }

    /**
     * Hot stream of raw Discord dispatch events emitted by this session (no replay).
     */
    public val events: SharedFlow<GatewayDispatchEvent> = eventSink.asSharedFlow()

    private val logger = KotlinLogging.logger {}

    private val heartbeatScope: CoroutineScope = CoroutineScope(SupervisorJob() + heartbeatDispatcher)
    private val dispatchScope: CoroutineScope = CoroutineScope(SupervisorJob() + dispatchDispatcher)
    private val dispatchQueue: Channel<GatewayDispatchEvent> = Channel(Channel.UNLIMITED)
    private val socketManager: GatewaySocket = socketFactory(::receiveGatewayMessage, ::handleDisconnect)

    init {
        dispatchScope.launch {
            for (event in dispatchQueue) {
                eventSink.emit(event)
            }
        }
    }

    @Volatile
    private var sessionId: String? = null

    @Volatile
    private var sequenceNumber: Int? = null

    @Volatile
    private var heartbeatAcked: Boolean = true

    @Volatile
    private var heartbeatJob: Job? = null

    public val running: Boolean by socketManager::running
    public val alive: Boolean by socketManager::alive

    public suspend fun startSession(sessionId: String? = null, sequenceNumber: Int? = null) {
        this.sessionId = sessionId
        this.sequenceNumber = sequenceNumber
        socketManager.open()
    }

    public suspend fun closeSession() {
        heartbeatJob?.cancel()
        heartbeatJob = null
        socketManager.close()
        dispatchQueue.close()
        heartbeatScope.cancel()
        dispatchScope.cancel()
    }

    public suspend fun restartConnection() {
        heartbeatJob?.cancel()
        heartbeatJob = null
        socketManager.restartConnection(resume = true)
    }

    public suspend fun send(gatewayMessage: GatewayMessage) {
        logger.info { "Sending OpCode " + gatewayMessage.opCode }
        socketManager.send(gatewayMessage)
    }

    /**
     * Sets the user status in Discord.
     *
     * @param status The user status to set to.
     * @param isAfk If the user is AFK.
     * @param idleTime Unix time (in milliseconds) of when the client went idle, or null if not idle.
     * @param activity The activity, if any, that the user is performing.
     */
    public suspend fun setStatus(
        status: UserStatus,
        isAfk: Boolean = false,
        idleTime: Long? = null,
        activity: UserStatusActivity? = null
    ) {
        setStatus(status, listOfNotNull(activity), isAfk, idleTime)
    }

    /**
     * Sets the user status in Discord with zero or more activities.
     *
     * @param status The user status to set to.
     * @param activities The activities that the user is performing.
     * @param isAfk If the user is AFK.
     * @param idleTime Unix time (in milliseconds) of when the client went idle, or null if not idle.
     */
    public suspend fun setStatus(
        status: UserStatus,
        activities: List<UserStatusActivity>,
        isAfk: Boolean = false,
        idleTime: Long? = null
    ) {
        val json = defaultJson.encodeToJsonElement(UpdateStatus(idleTime, activities, status, isAfk))
        socketManager.send(
            GatewayMessage(
                OpCode.STATUS_UPDATE,
                json
            )
        )
    }

    /**
     * Sends a Request Guild Members (Opcode 8) command over the gateway.
     */
    public suspend fun requestGuildMembers(request: RequestGuildMembers) {
        send(GatewayMessage(OpCode.REQUEST_GUILD_MEMBERS, omitNullsJson.encodeToJsonElement(request)))
    }

    /**
     * Sends a Request Soundboard Sounds (Opcode 31) command over the gateway.
     */
    public suspend fun requestSoundboardSounds(request: RequestSoundboardSounds) {
        send(GatewayMessage(OpCode.REQUEST_SOUNDBOARD_SOUNDS, defaultJson.encodeToJsonElement(request)))
    }

    /**
     * Sends a Request Channel Info (Opcode 43) command over the gateway.
     */
    public suspend fun requestChannelInfo(request: RequestChannelInfo) {
        send(GatewayMessage(OpCode.REQUEST_CHANNEL_INFO, defaultJson.encodeToJsonElement(request)))
    }

    /**
     * Sends an Update Voice State (Opcode 4) command over the gateway to join, move, mute/deafen,
     * or disconnect (when [UpdateVoiceState.channelId] is `null`) from a voice channel.
     */
    public suspend fun updateVoiceState(request: UpdateVoiceState) {
        send(GatewayMessage(OpCode.VOICE_STATE_UPDATE, defaultJson.encodeToJsonElement(request)))
    }

    /**
     * Convenience overload to send an Update Voice State (Opcode 4) command over the gateway.
     */
    public suspend fun updateVoiceState(
        guildId: String,
        channelId: String?,
        selfMute: Boolean = false,
        selfDeaf: Boolean = false
    ) {
        updateVoiceState(UpdateVoiceState(guildId, channelId, selfMute, selfDeaf))
    }

    private suspend fun handleDisconnect(closeCode: WebSocketCloseCode?, rawCloseCode: Short?, failure: Throwable?) {
        heartbeatJob?.cancel()
        heartbeatJob = null

        if (closeCode?.invalidatesSession == true) {
            logger.warn { "Close code $closeCode ($rawCloseCode) invalidated session; resetting session state and gateway URL" }
            sessionId = null
            sequenceNumber = null
            socketManager.resetToInitialUrl()
        }
    }

    private suspend fun receiveGatewayMessage(gatewayMessage: GatewayMessage) {
        logger.debug { "Received OpCode ${gatewayMessage.opCode}" }
        when (gatewayMessage.opCode) {
            OpCode.DISPATCH -> {
                gatewayMessage.sequenceNumber?.let { sequenceNumber = it }
                doGatewayEventPipeline(gatewayMessage)
            }
            OpCode.HEARTBEAT -> {
                send(GatewayMessage(OpCode.HEARTBEAT, sequenceNumber?.let { JsonPrimitive(it) } ?: JsonNull, null, null))
            }
            OpCode.RECONNECT -> {
                logger.info { "Server requested a reconnect" }
                heartbeatJob?.cancel()
                heartbeatJob = null
                socketManager.restartConnection(resume = true)
            }
            OpCode.INVALID_SESSION -> {
                val canResume = gatewayMessage.dataPayload?.jsonPrimitive?.booleanOrNull ?: false
                heartbeatJob?.cancel()
                heartbeatJob = null
                if (canResume) {
                    logger.info { "Session invalidated but resumable, attempting to resume" }
                    socketManager.restartConnection(resume = true)
                } else {
                    logger.warn { "The session was invalid, falling back to new session behavior" }
                    sessionId = null
                    sequenceNumber = null
                    socketManager.resetToInitialUrl()
                    socketManager.restartConnection(resume = false)
                }
            }
            OpCode.HELLO -> {
                val payload = gatewayMessage.dataPayload
                    ?: throw DiscordCompatibilityException("Received HELLO without event data")
                initializeSession(defaultJson.decodeFromJsonElement(Hello.serializer(), payload))
            }
            OpCode.HEARTBEAT_ACK -> {
                heartbeatAcked = true
                logger.debug { "Received Heartbeat ACK" }
            }
            else -> {
                logger.warn { "Ignoring unexpected or unknown OpCode: ${gatewayMessage.opCode}" }
            }
        }
    }

    private suspend fun initializeSession(hello: Hello) {
        heartbeatJob?.cancel()
        heartbeatAcked = true
        heartbeatJob = heartbeatScope.launch {
            delay((hello.heartbeatInterval * jitterProvider()).toLong())
            while (this.isActive) {
                if (!heartbeatAcked) {
                    logger.warn { "Heartbeat ACK not received before next heartbeat interval; terminating zombied connection to resume" }
                    socketManager.restartConnection(resume = true)
                    break
                }
                heartbeatAcked = false
                send(GatewayMessage(OpCode.HEARTBEAT, sequenceNumber?.let { JsonPrimitive(it) } ?: JsonNull, null, null))
                delay(hello.heartbeatInterval)
            }
        }

        val currentSessionId = sessionId
        val currentSequence = sequenceNumber
        if (currentSessionId != null && currentSequence != null) { // RESUME
            send(
                GatewayMessage(
                    OpCode.RESUME,
                    defaultJson.encodeToJsonElement(Resume(token, currentSessionId, currentSequence)),
                    null,
                    null
                )
            )
        } else { // IDENTIFY
            val effectiveShardCount = if (shardCount > 0) shardCount else 1
            val identify = IdentifyShard(
                token = token,
                shard = listOf(shardNumber, effectiveShardCount),
                presence = initialPresence,
                intents = intents,
                properties = IdentifyProperties(platformOsName, "diskord", "diskord")
            )
            send(GatewayMessage(OpCode.IDENTIFY, omitNullsJson.encodeToJsonElement(identify), null, null))
        }
    }

    /**
     * The event pipeline
     */
    private suspend fun doGatewayEventPipeline(gatewayMessage: GatewayMessage) {
        val discordEvent = DiscordEvent.entries.find { it.name == gatewayMessage.event }
            ?: return // Ignore unknown events

        if (discordEvent == DiscordEvent.RESUMED) {
            val payload = gatewayMessage.dataPayload ?: JsonObject(emptyMap())
            dispatchQueue.trySend(GatewayDispatchEvent(discordEvent, payload, shardNumber))
            return
        }

        val dataPayload = gatewayMessage.dataPayload
            ?: throw DiscordCompatibilityException("Encountered DiscordEvent ${gatewayMessage.event} without event data")

        logger.debug { "Received Dispatch $discordEvent" }

        if (discordEvent == DiscordEvent.READY) {
            val ready = defaultJson.decodeFromJsonElement<Ready>(dataPayload)
            sessionId = ready.sessionId
            if (ready.resumeGatewayUrl.isNotEmpty()) {
                socketManager.updateUrl(ready.resumeGatewayUrl)
            }
        }

        // Enqueue in FIFO order so slow subscribers never starve incoming frames / HEARTBEAT_ACK
        dispatchQueue.trySend(GatewayDispatchEvent(discordEvent, dataPayload, shardNumber))
    }
}
