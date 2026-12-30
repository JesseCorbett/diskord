package com.jessecorbett.diskord.util

import kotlin.time.Instant

/**
 * Discord epoch (2015-01-01T00:00:00.000Z) in Unix milliseconds.
 */
public const val DISCORD_EPOCH_MILLIS: Long = 1_420_070_400_000L

/**
 * Extracts the creation [Instant] from a Discord snowflake ID string.
 *
 * @throws NumberFormatException if this string is not a valid unsigned 64-bit integer.
 */
public fun String.snowflakeTimestamp(): Instant =
    Instant.fromEpochMilliseconds((toULong() shr 22).toLong() + DISCORD_EPOCH_MILLIS)

/**
 * Extracts the creation [Instant] from a Discord snowflake ID.
 */
public fun Long.snowflakeTimestamp(): Instant =
    Instant.fromEpochMilliseconds((toULong() shr 22).toLong() + DISCORD_EPOCH_MILLIS)

/**
 * Converts an [Instant] into a minimum Discord snowflake ID for that millisecond timestamp,
 * useful as a `before`/`after` cursor in paginated REST endpoints.
 */
public fun Instant.toSnowflake(): String {
    val deltaMs = (toEpochMilliseconds() - DISCORD_EPOCH_MILLIS).coerceAtLeast(0L)
    return (deltaMs.toULong() shl 22).toString()
}

/**
 * Computes the 0-based shard ID responsible for [guildId] given [shardCount] shards,
 * using Discord's formula `(guild_id >> 22) % num_shards`.
 */
public fun shardIdForGuild(guildId: String, shardCount: Int): Int {
    require(shardCount > 0) { "shardCount must be positive, got $shardCount" }
    return ((guildId.toULong() shr 22) % shardCount.toULong()).toInt()
}
