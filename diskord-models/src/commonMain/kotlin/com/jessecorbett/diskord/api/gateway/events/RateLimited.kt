package com.jessecorbett.diskord.api.gateway.events

import com.jessecorbett.diskord.api.gateway.model.OpCode
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

@Serializable
public data class RateLimited(
    @SerialName("opcode") val opcode: OpCode,
    @SerialName("retry_after") val retryAfter: Double,
    @SerialName("meta") val meta: JsonObject = JsonObject(emptyMap())
) {
    /**
     * Guild ID from Request Guild Members (opcode 8) rate limit metadata, if present.
     */
    public val guildId: String?
        get() = meta["guild_id"]?.jsonPrimitive?.contentOrNull

    /**
     * Nonce from Request Guild Members (opcode 8) rate limit metadata, if present.
     */
    public val nonce: String?
        get() = meta["nonce"]?.jsonPrimitive?.contentOrNull
}
