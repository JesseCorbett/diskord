package com.jessecorbett.diskord.api.gateway

import com.jessecorbett.diskord.api.gateway.model.GatewayMessage
import com.jessecorbett.diskord.internal.gateway.DEBUG_MODE
import com.jessecorbett.diskord.internal.gateway.websocketClient
import com.jessecorbett.diskord.util.StripBlankSWSEHeader
import com.jessecorbett.diskord.util.defaultJson
import com.jessecorbett.diskord.util.toHexDump
import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.client.*
import io.ktor.client.plugins.logging.*
import io.ktor.client.plugins.websocket.*
import io.ktor.http.*
import io.ktor.websocket.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ClosedSendChannelException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlin.concurrent.Volatile

internal interface GatewaySocket {
    val running: Boolean
    val alive: Boolean

    fun updateUrl(newUrl: String)
    fun resetToInitialUrl()
    suspend fun open()
    suspend fun close()
    suspend fun restartConnection(resume: Boolean = true)
    suspend fun send(gatewayMessage: GatewayMessage)
}

internal class SocketManager(
    initialUrl: String,
    private val emitMessage: suspend (GatewayMessage) -> Unit,
    private val onDisconnect: suspend (WebSocketCloseCode?, Short?, Throwable?) -> Unit = { _, _, _ -> }
) : GatewaySocket {
    private val logger = KotlinLogging.logger {}

    private var socketClient: HttpClient = buildWSClient()
    private val initialGatewayUrl: String = initialUrl

    @Volatile
    private var currentGatewayUrl: String = initialUrl

    @Volatile
    private var session: WebSocketSession? = null

    @Volatile
    private var outgoingMessages: Channel<GatewayMessage>? = null

    @Volatile
    override var running: Boolean = false
        private set

    override val alive: Boolean
        get() = running && session != null

    private var reconnectAttempts: Int = 0

    override fun updateUrl(newUrl: String) {
        currentGatewayUrl = newUrl
    }

    override fun resetToInitialUrl() {
        currentGatewayUrl = initialGatewayUrl
    }

    override suspend fun open() {
        running = true
        while (running) {
            initializeNewConnection()
            if (running) {
                val delayMs = minOf(1000L * (1 shl minOf(reconnectAttempts, 5)), 30000L)
                reconnectAttempts++
                logger.info { "Socket connection has closed, reconnecting in ${delayMs}ms (attempt $reconnectAttempts)" }
                delay(delayMs)
            } else {
                reconnectAttempts = 0
            }
        }
    }

    override suspend fun close() {
        running = false
        session?.close(CloseReason(WebSocketCloseCode.NORMAL_CLOSURE.code, "The bot requested the connection close"))
        outgoingMessages?.close()
        outgoingMessages = null
        socketClient.close()
    }

    override suspend fun restartConnection(resume: Boolean) {
        val closeCode = if (resume) {
            RESUME_CLOSE_CODE
        } else {
            WebSocketCloseCode.NORMAL_CLOSURE.code
        }
        val reason = if (resume) {
            "The bot requested the connection close in order to resume"
        } else {
            "The bot requested the connection close in order to restart"
        }
        session?.close(CloseReason(closeCode, reason))
    }

    override suspend fun send(gatewayMessage: GatewayMessage) {
        val channel = outgoingMessages
        if (channel == null) {
            logger.debug { "Dropping outgoing OpCode ${gatewayMessage.opCode} because no active socket channel is open" }
            return
        }
        try {
            channel.send(gatewayMessage)
        } catch (e: ClosedSendChannelException) {
            logger.debug(e) { "Socket outgoing channel closed before sending OpCode ${gatewayMessage.opCode}" }
        }
    }

    private suspend fun initializeNewConnection() {
        var closeCode: WebSocketCloseCode? = null
        var rawCloseCode: Short? = null
        var failure: Throwable? = null
        val connectionOutgoing = Channel<GatewayMessage>(Channel.BUFFERED)
        outgoingMessages = connectionOutgoing

        try {
            coroutineScope {
                val targetUrl = buildGatewayUrl(currentGatewayUrl)
                socketClient.webSocket(urlString = targetUrl.toString()) {
                    logger.debug { "Starting a new websocket connection to $targetUrl" }

                    session = this
                    reconnectAttempts = 0

                    logger.debug { "Starting incoming loop" }

                    val sendRateLimiter = GatewaySendRateLimiter()
                    val senderJob = launch {
                        for (message in connectionOutgoing) {
                            sendRateLimiter.acquire(message.opCode)
                            send(defaultJson.encodeToString(message))
                        }
                    }

                    try {
                        for (frame in incoming) {
                            logger.trace { "Incoming Message:\nInfo:\n\tframe = $frame\nData:\n${frame.data.toHexDump(rowPrefix = "\t")}" }

                            @Suppress("REDUNDANT_ELSE_IN_WHEN")
                            when (frame) {
                                is Frame.Text -> emitMessage(defaultJson.decodeFromString(GatewayMessage.serializer(), frame.readText()))
                                is Frame.Binary -> {
                                    try {
                                        val text = frame.readBytes().decodeToString()
                                        emitMessage(defaultJson.decodeFromString(GatewayMessage.serializer(), text))
                                    } catch (e: Exception) {
                                        logger.warn(e) { "Failed to decode binary frame as UTF-8 string" }
                                    }
                                }
                                is Frame.Close -> logger.info { "Close Frame sent with message: $frame" }
                                is Frame.Ping, is Frame.Pong -> logger.debug { frame }
                                else -> logger.error { "Encountered unexpected frame type " + frame::class.simpleName }
                            }
                        }
                    } finally {
                        senderJob.cancel()
                    }
                    logger.info { "Exited the incoming loop" }

                    val closeReason = this@webSocket.closeReason.await()
                    if (closeReason == null) {
                        logger.warn { "Closed with no close reason, probably a connection issue" }
                    } else {
                        rawCloseCode = closeReason.code
                        closeCode = WebSocketCloseCode.entries.find { it.code == closeReason.code }
                        val message = if (closeReason.message.isEmpty()) {
                            "Closed with code '$closeCode' (${closeReason.code}) with no reason provided"
                        } else {
                            "Closed with code '$closeCode' (${closeReason.code}) with the reason '${closeReason.message}'"
                        }
                        logger.info { message }

                        if (closeCode?.isReconnectable == false) {
                            logger.error { "Fatal close code received: $closeCode (code=${closeReason.code}). Halting reconnection loop." }
                            running = false
                        }
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failure = e
            logger.warn(e) { "WebSocket connection failed" }
            if (currentGatewayUrl != initialGatewayUrl) {
                logger.info { "Falling back from resume gateway URL to initial gateway URL" }
                resetToInitialUrl()
            }
        } finally {
            connectionOutgoing.close()
            if (outgoingMessages === connectionOutgoing) {
                outgoingMessages = null
            }
            session?.cancel()
            session = null
            onDisconnect(closeCode, rawCloseCode, failure)
            if (running) {
                logger.info { "Socket connection has closed but will restart momentarily" }
            } else {
                logger.info { "Socket connection has closed" }
            }
        }
    }

    private fun buildWSClient(): HttpClient {
        return HttpClient(websocketClient()).config {
            install(WebSockets)
            install(StripBlankSWSEHeader)

            if (DEBUG_MODE) {
                install(Logging) {
                    logger = Logger.DEFAULT
                    level = LogLevel.ALL
                }
            }
        }
    }

    internal companion object {
        internal const val RESUME_CLOSE_CODE: Short = 4000

        internal fun buildGatewayUrl(rawUrl: String): Url {
            val trimmed = rawUrl.trim()
            val normalized = if ("://" in trimmed) trimmed else "wss://$trimmed"
            return URLBuilder(normalized).apply {
                when (protocol) {
                    URLProtocol.HTTPS -> protocol = URLProtocol.WSS
                    URLProtocol.HTTP -> protocol = URLProtocol.WS
                }
                parameters["v"] = "10"
                parameters["encoding"] = "json"
            }.build()
        }
    }
}
