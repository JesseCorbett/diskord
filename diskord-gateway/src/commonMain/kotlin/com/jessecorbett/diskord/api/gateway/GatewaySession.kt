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
import com.jessecorbett.diskord.util.defaultJson
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.*
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonPrimitive
import kotlin.random.Random

public class GatewaySession(
    private val token: String,
    gatewayBotUrl: GatewayBotUrl,
    private val intents: GatewayIntents,
    private val shardCount: Int = gatewayBotUrl.shards,
    private val shardNumber: Int = 0,
    private val eventDispatcher: EventDispatcher
) {
    private val logger = KotlinLogging.logger {}

    private val heartbeatScope: CoroutineScope = CoroutineScope(Dispatchers.Default)
    private val socketManager = SocketManager(gatewayBotUrl.url, ::receiveGatewayMessage)
    private var sessionId: String? = null
    private var sequenceNumber: Int? = null

    public val running: Boolean by socketManager::running
    public val alive: Boolean by socketManager::alive

    public suspend fun startSession(sessionId: String? = null, sequenceNumber: Int? = null) {
        this.sessionId = sessionId
        this.sequenceNumber = sequenceNumber
        socketManager.open()
    }

    public suspend fun closeSession() {
        socketManager.close()
    }

    public suspend fun restartConnection() {
        socketManager.restartConnection()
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
     * @param idleTime How long the user has been idle, in milliseconds.
     * @param activity The activity, if any, that the user is performing.
     */
    public suspend fun setStatus(
        status: UserStatus,
        isAfk: Boolean = false,
        idleTime: Int? = null,
        activity: UserStatusActivity? = null
    ) {
        val json = defaultJson.encodeToJsonElement(UpdateStatus(idleTime, listOfNotNull(activity), status, isAfk))
        socketManager.send(GatewayMessage(
            OpCode.STATUS_UPDATE,
            json
        ))
    }

    private suspend fun receiveGatewayMessage(gatewayMessage: GatewayMessage) = coroutineScope {
        logger.debug { "Received OpCode ${gatewayMessage.opCode}" }
        when (gatewayMessage.opCode) {
            OpCode.DISPATCH -> {
                sequenceNumber = gatewayMessage.sequenceNumber
                doGatewayEventPipeline(gatewayMessage)
            }
            OpCode.HEARTBEAT -> {
                send(GatewayMessage(OpCode.HEARTBEAT, sequenceNumber?.let { JsonPrimitive(it) } ?: JsonNull, null, null))
            }
            OpCode.RECONNECT -> {
                logger.info { "Server requested a reconnect" }
                restartConnection()
            }
            OpCode.INVALID_SESSION -> {
                val canResume = gatewayMessage.dataPayload?.jsonPrimitive?.booleanOrNull ?: false
                if (canResume) {
                    logger.info { "Session invalidated but resumable, attempting to resume" }
                    restartConnection()
                } else {
                    logger.warn { "The session was invalid, falling back to new session behavior" }
                    sessionId = null
                    sequenceNumber = null
                    restartConnection()
                }
            }
            OpCode.HELLO -> {
                initializeSession(defaultJson.decodeFromJsonElement(Hello.serializer(), gatewayMessage.dataPayload!!))
            }
            OpCode.HEARTBEAT_ACK -> {
                // Heartbeat ack received
            }
            else -> throw DiscordCompatibilityException("Reached unreachable OpCode: ${gatewayMessage.opCode}")
        }
    }


    private var heartbeatJob: Job? = null
    private suspend fun initializeSession(hello: Hello) = coroutineScope {
        if (sessionId != null && sequenceNumber != null) { // RESUME
            send(
                GatewayMessage(
                    OpCode.RESUME,
                    defaultJson.encodeToJsonElement(Resume(token, sessionId!!, sequenceNumber!!)),
                    null,
                    null
                )
            )
        } else { // IDENTIFY
            val effectiveShardCount = if (shardCount > 0) shardCount else 1
            val identify = IdentifyShard(
                token,
                listOf(shardNumber, effectiveShardCount),
                intents = intents,
                properties = IdentifyProperties.Default
            )
            send(GatewayMessage(OpCode.IDENTIFY, defaultJson.encodeToJsonElement(identify), null, null))
        }

        heartbeatJob?.cancel()
        heartbeatJob = heartbeatScope.launch {
            delay((hello.heartbeatInterval * Random.nextDouble()).toLong())
            while (this.isActive) {
                send(GatewayMessage(OpCode.HEARTBEAT, sequenceNumber?.let { JsonPrimitive(it) } ?: JsonNull, null, null))
                delay(hello.heartbeatInterval)
            }
        }
    }

    /**
     * The event pipeline
     */
    private suspend fun doGatewayEventPipeline(gatewayMessage: GatewayMessage) {
        val discordEvent = DiscordEvent.entries.find { it.name == gatewayMessage.event }
            ?: return // Ignore unknown events

        if (discordEvent == DiscordEvent.RESUMED) {
            eventDispatcher.handleEvent(discordEvent, gatewayMessage.dataPayload ?: JsonObject(emptyMap()))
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

        // Begin userspace event dispatching
        eventDispatcher.handleEvent(discordEvent, dataPayload)
    }
}
