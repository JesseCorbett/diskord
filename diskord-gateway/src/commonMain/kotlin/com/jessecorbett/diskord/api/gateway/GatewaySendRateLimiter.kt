package com.jessecorbett.diskord.api.gateway

import com.jessecorbett.diskord.api.gateway.model.OpCode
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * Client-side sliding-window rate limiter for outbound Discord Gateway frames.
 *
 * Discord enforces a hard limit of 120 gateway events per 60 seconds per shard connection.
 * Control frames ([OpCode.HEARTBEAT], [OpCode.IDENTIFY], [OpCode.RESUME]) bypass waiting so
 * heartbeats are never starved, while still being accounted for in the sliding window alongside
 * [reservedControlSlots] of headroom.
 */
internal class GatewaySendRateLimiter(
    private val maxEventsPerWindow: Int = DEFAULT_MAX_EVENTS,
    private val reservedControlSlots: Int = DEFAULT_RESERVED_CONTROL_SLOTS,
    private val window: Duration = DEFAULT_WINDOW,
    private val timeSource: TimeSource.WithComparableMarks = TimeSource.Monotonic,
    private val delayFn: suspend (Duration) -> Unit = { delay(it) }
) {
    private val mutex = Mutex()
    private val timestamps = ArrayDeque<ComparableTimeMark>()

    private val normalEventLimit: Int = (maxEventsPerWindow - reservedControlSlots).coerceAtLeast(1)

    suspend fun acquire(opCode: OpCode) {
        val isControlFrame = opCode == OpCode.HEARTBEAT || opCode == OpCode.IDENTIFY || opCode == OpCode.RESUME
        while (true) {
            val waitDuration: Duration? = mutex.withLock {
                val now = timeSource.markNow()
                pruneExpired(now)
                if (isControlFrame || timestamps.size < normalEventLimit) {
                    timestamps.addLast(now)
                    null
                } else {
                    val oldest = timestamps.first()
                    val remaining = window - (now - oldest)
                    if (remaining > Duration.ZERO) remaining else Duration.ZERO
                }
            }
            if (waitDuration == null) return
            if (waitDuration > Duration.ZERO) {
                delayFn(waitDuration)
            }
        }
    }

    private fun pruneExpired(now: ComparableTimeMark) {
        while (timestamps.isNotEmpty() && (now - timestamps.first()) >= window) {
            timestamps.removeFirst()
        }
    }

    companion object {
        const val DEFAULT_MAX_EVENTS: Int = 120
        const val DEFAULT_RESERVED_CONTROL_SLOTS: Int = 5
        val DEFAULT_WINDOW: Duration = 60.seconds
    }
}
