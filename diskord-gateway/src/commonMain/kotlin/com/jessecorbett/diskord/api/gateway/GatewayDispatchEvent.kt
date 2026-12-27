package com.jessecorbett.diskord.api.gateway

import com.jessecorbett.diskord.api.gateway.events.DiscordEvent
import kotlinx.serialization.json.JsonElement

/**
 * A raw Discord Gateway dispatch event emitted by a [GatewaySession].
 *
 * Consumers can filter by [event] and lazily deserialize [payload] only for event types they care about.
 *
 * @property event The Discord dispatch event type.
 * @property payload The raw JSON payload for this event.
 * @property shardId The zero-based shard ID that received this event.
 */
public data class GatewayDispatchEvent(
    public val event: DiscordEvent,
    public val payload: JsonElement,
    public val shardId: Int = 0
)
