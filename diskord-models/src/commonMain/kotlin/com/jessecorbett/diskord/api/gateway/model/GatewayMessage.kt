package com.jessecorbett.diskord.api.gateway.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonElement

/**
 * A message sent through the websocket gateway.
 *
 * @property opCode The code representing the type of message.
 * @property dataPayload The JSON payload, if one is present.
 * @property sequenceNumber The message sequence, used for tracking order of messages.
 * @property event the event name, only for [OpCode.DISPATCH].
 */
@Serializable
public data class GatewayMessage(
    @SerialName("op") val opCode: OpCode,
    @SerialName("d") val dataPayload: JsonElement? = null,
    @SerialName("s") val sequenceNumber: Int? = null,
    @SerialName("t") val event: String? = null // Not using DiscordEvent because there are undocumented events
)

/**
 * The discord gateway event.
 */
@Serializable(with = OpCodeSerializer::class)
public enum class OpCode(public val code: Int) {
    /**
     * Fallback opcode, in case discord has one they don't tell us about
     */
    UNKNOWN(-1),

    /**
     * A discord event has been sent to the client.
     */
    DISPATCH(0),

    /**
     * Connection heartbeat, sent periodically by client or immediately requested by server.
     */
    HEARTBEAT(1),

    /**
     * Called after [OpCode.HELLO] is received if this is a new session.
     */
    IDENTIFY(2),

    /**
     * Sent by client to update the client's presence or status.
     */
    STATUS_UPDATE(3),

    /**
     * Sent by client to join, leave, or move between voice channels.
     */
    VOICE_STATE_UPDATE(4),

    /**
     * Called after [OpCode.HELLO] is received if this is an existing session.
     */
    RESUME(6),

    /**
     * The server has requested the client reconnect.
     */
    RECONNECT(7),

    /**
     * Sent to the server to request guild members chunks be sent.
     */
    REQUEST_GUILD_MEMBERS(8),

    /**
     * The gateway session is invalid and should be reestablished.
     */
    INVALID_SESSION(9),

    /**
     * The gateway has acknowledged the connection and the client needs to identify itself.
     */
    HELLO(10),

    /**
     * Acknowledgement of a [OpCode.HEARTBEAT].
     */
    HEARTBEAT_ACK(11),

    /**
     * Sent to request soundboard sounds for a list of guilds.
     */
    REQUEST_SOUNDBOARD_SOUNDS(31),

    /**
     * Sent to request ephemeral channel data for channels in a guild.
     */
    REQUEST_CHANNEL_INFO(43)
}

public object OpCodeSerializer : KSerializer<OpCode> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("OpCode", PrimitiveKind.INT)

    override fun serialize(encoder: Encoder, value: OpCode): Unit = encoder.encodeInt(value.code)

    override fun deserialize(decoder: Decoder): OpCode {
        val code = decoder.decodeInt()
        return OpCode.entries.find { it.code == code } ?: OpCode.UNKNOWN
    }
}

