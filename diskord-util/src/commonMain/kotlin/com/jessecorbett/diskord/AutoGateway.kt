package com.jessecorbett.diskord

import com.jessecorbett.diskord.api.common.UserStatus
import com.jessecorbett.diskord.api.gateway.GatewayDispatchEvent
import com.jessecorbett.diskord.api.gateway.GatewaySession
import com.jessecorbett.diskord.api.gateway.model.GatewayIntents
import com.jessecorbett.diskord.api.gateway.model.UserStatusActivity
import com.jessecorbett.diskord.api.global.GatewayBotUrl
import com.jessecorbett.diskord.api.global.GlobalClient
import com.jessecorbett.diskord.internal.client.RestClient
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * A utility class for automatically creating and managing sharded gateway sessions
 */
public class AutoGateway(
    private val token: String,
    private val intents: GatewayIntents = GatewayIntents.NON_PRIVILEGED,
    restClient: RestClient,
    private val eventSink: MutableSharedFlow<GatewayDispatchEvent> = MutableSharedFlow(
        extraBufferCapacity = GatewaySession.DEFAULT_EVENT_BUFFER_CAPACITY
    ),
    private val sessionDispatcher: CoroutineDispatcher = Dispatchers.Default
) {

    /**
     * Hot stream of raw Discord dispatch events aggregated from all managed shards (no replay).
     */
    public val events: SharedFlow<GatewayDispatchEvent> = eventSink.asSharedFlow()

    private companion object {
        private const val SHARD_BUCKET_DELAY_MS = 5_000L
    }

    private val logger = KotlinLogging.logger {}
    private val globalClient = GlobalClient(restClient)
    private var sessions: List<GatewaySession> = emptyList()
    private var sessionJobs: List<Job> = emptyList()
    private var sessionScope: CoroutineScope? = null

    /**
     * Whether this gateway has at least one active session.
     */
    public val isRunning: Boolean get() = sessions.isNotEmpty() && sessions.any { it.running }

    /**
     * Starts the gateway sessions if they aren't already running, staggering shard startup
     * into buckets respecting Discord's `session_start_limit.max_concurrency`.
     */
    public suspend fun start(): AutoGateway {
        if (sessions.isNotEmpty()) {
            logger.warn { "Attempted to start an AutoGateway that had already started" }
            return this
        }
        val botUrl = globalClient.getBotGateway()
        val totalShards = botUrl.shards.coerceAtLeast(1)
        val maxConcurrency = botUrl.sessionStartLimit.maxConcurrency.coerceAtLeast(1)
        if (botUrl.sessionStartLimit.remainingSessions < totalShards) {
            logger.warn {
                "Starting $totalShards shard(s), but only ${botUrl.sessionStartLimit.remainingSessions} " +
                    "session starts remain (resets in ${botUrl.sessionStartLimit.sessionLimitResetsIn}ms)"
            }
        }

        val scope = CoroutineScope(SupervisorJob() + sessionDispatcher)
        sessionScope = scope

        val createdSessions = mutableListOf<GatewaySession>()
        val createdJobs = mutableListOf<Job>()
        val shardBuckets = (0 until totalShards).chunked(maxConcurrency)

        shardBuckets.forEachIndexed { bucketIndex, bucket ->
            for (shard in bucket) {
                val (session, job) = createSession(scope, botUrl, totalShards, shard)
                createdSessions += session
                createdJobs += job
            }
            sessions = createdSessions.toList()
            sessionJobs = createdJobs.toList()
            if (bucketIndex < shardBuckets.lastIndex) {
                logger.debug {
                    "Started shard bucket ${bucketIndex + 1} of ${shardBuckets.size}; " +
                        "waiting ${SHARD_BUCKET_DELAY_MS}ms before next bucket"
                }
                delay(SHARD_BUCKET_DELAY_MS)
            }
        }

        logger.debug { "Now tracking ${sessions.size} session(s)" }

        return this
    }

    /**
     * Suspends until all gateway sessions have stopped.
     */
    public suspend fun block() {
        sessionJobs.joinAll()
    }

    /**
     * Closes all the gateway sessions and cancels the internal coroutine scope.
     */
    public suspend fun stop() {
        logger.debug { "Tracking ${sessions.size} session(s) to close" }
        if (sessions.isEmpty()) {
            logger.warn { "Attempted to stop an AutoGateway that was not running" }
            return
        }
        val currentSessions = sessions
        val currentScope = sessionScope
        sessions = emptyList()
        sessionJobs = emptyList()
        sessionScope = null

        currentSessions.forEach { it.closeSession() }
        currentScope?.cancel()
    }

    /**
     * Sets a status message on all gateway sessions.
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
        sessions.forEach { it.setStatus(status, isAfk, idleTime, activity) }
    }

    private fun createSession(
        scope: CoroutineScope,
        url: GatewayBotUrl,
        shards: Int,
        shard: Int
    ): Pair<GatewaySession, Job> {
        logger.debug { "Creating new session ${shard + 1} of $shards" }

        val session = GatewaySession(token, url, intents, shards, shard, eventSink)
        val job = scope.launch { session.startSession() }
        return session to job
    }
}
