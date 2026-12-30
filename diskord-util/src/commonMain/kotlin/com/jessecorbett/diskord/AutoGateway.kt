package com.jessecorbett.diskord

import com.jessecorbett.diskord.api.common.UserStatus
import com.jessecorbett.diskord.api.gateway.GatewayDispatchEvent
import com.jessecorbett.diskord.api.gateway.GatewaySession
import com.jessecorbett.diskord.api.gateway.commands.RequestChannelInfo
import com.jessecorbett.diskord.api.gateway.commands.RequestGuildMembers
import com.jessecorbett.diskord.api.gateway.commands.RequestSoundboardSounds
import com.jessecorbett.diskord.api.gateway.commands.UpdateStatus
import com.jessecorbett.diskord.api.gateway.commands.UpdateVoiceState
import com.jessecorbett.diskord.api.gateway.model.GatewayIntents
import com.jessecorbett.diskord.api.gateway.model.UserStatusActivity
import com.jessecorbett.diskord.api.global.GatewayBotUrl
import com.jessecorbett.diskord.api.global.GlobalClient
import com.jessecorbett.diskord.internal.client.RestClient
import com.jessecorbett.diskord.util.shardIdForGuild
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * A utility class for automatically creating and managing sharded gateway sessions.
 */
public class AutoGateway(
    private val token: String,
    private val intents: GatewayIntents = GatewayIntents.NON_PRIVILEGED,
    restClient: RestClient,
    private val eventSink: MutableSharedFlow<GatewayDispatchEvent> = MutableSharedFlow(
        extraBufferCapacity = GatewaySession.DEFAULT_EVENT_BUFFER_CAPACITY
    ),
    private val sessionDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val initialPresence: UpdateStatus? = null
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
     * The number of shards currently managed by this gateway (`0` before [start] is called).
     */
    public val shardCount: Int get() = sessions.size

    /**
     * Returns the [GatewaySession] for the given 0-based [shardId], or `null` if out of range.
     */
    public fun sessionForShard(shardId: Int): GatewaySession? = sessions.getOrNull(shardId)

    /**
     * Returns the [GatewaySession] responsible for [guildId] using Discord's shard routing formula,
     * or `null` if no shards are running.
     */
    public fun sessionForGuild(guildId: String): GatewaySession? {
        val count = sessions.size
        if (count == 0) return null
        return sessions.getOrNull(shardIdForGuild(guildId, count))
    }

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
     */
    public suspend fun setStatus(
        status: UserStatus,
        isAfk: Boolean = false,
        idleTime: Long? = null,
        activity: UserStatusActivity? = null
    ) {
        sessions.forEach { it.setStatus(status, isAfk, idleTime, activity) }
    }

    /**
     * Sets a status message with zero or more activities on all gateway sessions.
     */
    public suspend fun setStatus(
        status: UserStatus,
        activities: List<UserStatusActivity>,
        isAfk: Boolean = false,
        idleTime: Long? = null
    ) {
        sessions.forEach { it.setStatus(status, activities, isAfk, idleTime) }
    }

    /**
     * Sends a Request Guild Members (Opcode 8) command to the shard responsible for [RequestGuildMembers.snowflakeId].
     */
    public suspend fun requestGuildMembers(request: RequestGuildMembers) {
        val session = requireNotNull(sessionForGuild(request.snowflakeId)) {
            "Cannot send RequestGuildMembers for guild ${request.snowflakeId}: AutoGateway has no active shards"
        }
        session.requestGuildMembers(request)
    }

    /**
     * Sends an Update Voice State (Opcode 4) command to the shard responsible for [UpdateVoiceState.guildId].
     */
    public suspend fun updateVoiceState(request: UpdateVoiceState) {
        val session = requireNotNull(sessionForGuild(request.guildId)) {
            "Cannot send UpdateVoiceState for guild ${request.guildId}: AutoGateway has no active shards"
        }
        session.updateVoiceState(request)
    }

    /**
     * Convenience overload to send an Update Voice State (Opcode 4) command to the shard for [guildId].
     */
    public suspend fun updateVoiceState(
        guildId: String,
        channelId: String?,
        selfMute: Boolean = false,
        selfDeaf: Boolean = false
    ) {
        updateVoiceState(UpdateVoiceState(guildId, channelId, selfMute, selfDeaf))
    }

    /**
     * Sends Request Soundboard Sounds (Opcode 31) partitioned across the shards owning each guild ID.
     */
    public suspend fun requestSoundboardSounds(request: RequestSoundboardSounds) {
        val count = sessions.size
        check(count > 0) { "Cannot send RequestSoundboardSounds: AutoGateway has no active shards" }
        request.guildIds
            .groupBy { shardIdForGuild(it, count) }
            .forEach { (shardId, guildIds) ->
                sessions[shardId].requestSoundboardSounds(RequestSoundboardSounds(guildIds))
            }
    }

    /**
     * Sends a Request Channel Info (Opcode 43) command to the shard responsible for [RequestChannelInfo.guildId].
     */
    public suspend fun requestChannelInfo(request: RequestChannelInfo) {
        val session = requireNotNull(sessionForGuild(request.guildId)) {
            "Cannot send RequestChannelInfo for guild ${request.guildId}: AutoGateway has no active shards"
        }
        session.requestChannelInfo(request)
    }

    private fun createSession(
        scope: CoroutineScope,
        url: GatewayBotUrl,
        shards: Int,
        shard: Int
    ): Pair<GatewaySession, Job> {
        logger.debug { "Creating new session ${shard + 1} of $shards" }

        val session = GatewaySession(token, url, intents, shards, shard, eventSink, initialPresence)
        val job = scope.launch { session.startSession() }
        return session to job
    }
}
