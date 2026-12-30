package com.jessecorbett.diskord.api.webhook

import com.jessecorbett.diskord.api.common.Attachment
import com.jessecorbett.diskord.api.common.Channel
import com.jessecorbett.diskord.api.common.Guild
import com.jessecorbett.diskord.api.common.MessageActivity
import com.jessecorbett.diskord.api.common.MessageComponent
import com.jessecorbett.diskord.api.common.PartialApplication
import com.jessecorbett.diskord.api.common.User
import com.jessecorbett.diskord.api.interaction.CommandIntegrationType
import com.jessecorbett.diskord.api.monetization.Entitlement
import com.jessecorbett.diskord.internal.CodeEnum
import com.jessecorbett.diskord.internal.CodeEnumSerializer
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement

/**
 * Outer payload delivered by Discord to an application's Webhook Events URL.
 *
 * When [type] is [WebhookEventPayloadType.PING], endpoints must respond with HTTP `204 No Content`.
 * When [type] is [WebhookEventPayloadType.EVENT], [event] contains the event body.
 *
 * Note: Applications receiving Webhook Events over HTTP must still validate the
 * `X-Signature-Ed25519` and `X-Signature-Timestamp` headers using an Ed25519 implementation.
 */
@Serializable
public data class WebhookEventPayload(
    @SerialName("version") val version: Int,
    @SerialName("application_id") val applicationId: String,
    @SerialName("type") val type: WebhookEventPayloadType,
    @SerialName("event") val event: WebhookEventBody? = null
)

@Serializable(with = WebhookEventPayloadTypeSerializer::class)
public enum class WebhookEventPayloadType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    PING(0),
    EVENT(1)
}

public class WebhookEventPayloadTypeSerializer : CodeEnumSerializer<WebhookEventPayloadType>(
    WebhookEventPayloadType.UNKNOWN,
    WebhookEventPayloadType.entries.toTypedArray()
)

@Serializable(with = WebhookEventTypeSerializer::class)
public enum class WebhookEventType(public val wireName: String) {
    APPLICATION_AUTHORIZED("APPLICATION_AUTHORIZED"),
    APPLICATION_DEAUTHORIZED("APPLICATION_DEAUTHORIZED"),
    ENTITLEMENT_CREATE("ENTITLEMENT_CREATE"),
    ENTITLEMENT_UPDATE("ENTITLEMENT_UPDATE"),
    ENTITLEMENT_DELETE("ENTITLEMENT_DELETE"),
    QUEST_USER_ENROLLMENT("QUEST_USER_ENROLLMENT"),
    LOBBY_MESSAGE_CREATE("LOBBY_MESSAGE_CREATE"),
    LOBBY_MESSAGE_UPDATE("LOBBY_MESSAGE_UPDATE"),
    LOBBY_MESSAGE_DELETE("LOBBY_MESSAGE_DELETE"),
    GAME_DIRECT_MESSAGE_CREATE("GAME_DIRECT_MESSAGE_CREATE"),
    GAME_DIRECT_MESSAGE_UPDATE("GAME_DIRECT_MESSAGE_UPDATE"),
    GAME_DIRECT_MESSAGE_DELETE("GAME_DIRECT_MESSAGE_DELETE"),
    UNKNOWN("UNKNOWN")
}

public object WebhookEventTypeSerializer : KSerializer<WebhookEventType> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("WebhookEventType", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): WebhookEventType {
        val raw = decoder.decodeString()
        return WebhookEventType.entries.firstOrNull { it.wireName == raw } ?: WebhookEventType.UNKNOWN
    }

    override fun serialize(encoder: Encoder, value: WebhookEventType) {
        encoder.encodeString(value.wireName)
    }
}

/**
 * Inner `event` object of a [WebhookEventPayload].
 */
@Serializable
public data class WebhookEventBody(
    @SerialName("type") val type: WebhookEventType,
    @SerialName("timestamp") val timestamp: String,
    @SerialName("data") val data: JsonObject? = null
) {
    public fun decodeApplicationAuthorized(json: Json): ApplicationAuthorizedEvent? =
        data?.let { json.decodeFromJsonElement<ApplicationAuthorizedEvent>(it) }

    public fun decodeApplicationDeauthorized(json: Json): ApplicationDeauthorizedEvent? =
        data?.let { json.decodeFromJsonElement<ApplicationDeauthorizedEvent>(it) }

    public fun decodeEntitlement(json: Json): Entitlement? =
        data?.let { json.decodeFromJsonElement<Entitlement>(it) }

    public fun decodeLobbyMessage(json: Json): LobbyMessageEvent? =
        data?.let { json.decodeFromJsonElement<LobbyMessageEvent>(it) }

    public fun decodeLobbyMessageDelete(json: Json): LobbyMessageDeleteEvent? =
        data?.let { json.decodeFromJsonElement<LobbyMessageDeleteEvent>(it) }

    public fun decodeGameDirectMessage(json: Json): GameDirectMessageEvent? =
        data?.let { json.decodeFromJsonElement<GameDirectMessageEvent>(it) }
}

/**
 * Payload for `APPLICATION_AUTHORIZED` webhook events.
 */
@Serializable
public data class ApplicationAuthorizedEvent(
    @SerialName("integration_type") val integrationType: CommandIntegrationType? = null,
    @SerialName("user") val user: User,
    @SerialName("scopes") val scopes: List<String> = emptyList(),
    @SerialName("guild") val guild: Guild? = null
)

/**
 * Payload for `APPLICATION_DEAUTHORIZED` webhook events.
 */
@Serializable
public data class ApplicationDeauthorizedEvent(
    @SerialName("user") val user: User
)

/**
 * Payload for `LOBBY_MESSAGE_CREATE` and `LOBBY_MESSAGE_UPDATE` webhook events.
 */
@Serializable
public data class LobbyMessageEvent(
    @SerialName("id") val id: String,
    @SerialName("type") val type: Int = 0,
    @SerialName("content") val content: String = "",
    @SerialName("lobby_id") val lobbyId: String,
    @SerialName("channel_id") val channelId: String,
    @SerialName("author") val author: User,
    @SerialName("metadata") val metadata: Map<String, String>? = null,
    @SerialName("flags") val flags: Int = 0,
    @SerialName("application_id") val applicationId: String? = null,
    @SerialName("timestamp") val timestamp: String? = null,
    @SerialName("edited_timestamp") val editedTimestamp: String? = null
)

/**
 * Payload for `LOBBY_MESSAGE_DELETE` webhook events.
 */
@Serializable
public data class LobbyMessageDeleteEvent(
    @SerialName("id") val id: String,
    @SerialName("lobby_id") val lobbyId: String
)

/**
 * Payload for `GAME_DIRECT_MESSAGE_CREATE`, `GAME_DIRECT_MESSAGE_UPDATE`, and `GAME_DIRECT_MESSAGE_DELETE`
 * webhook events (covers both standard messages and Social SDK provisional-account DM messages).
 */
@Serializable
public data class GameDirectMessageEvent(
    @SerialName("id") val id: String,
    @SerialName("type") val type: Int? = null,
    @SerialName("content") val content: String = "",
    @SerialName("channel_id") val channelId: String? = null,
    @SerialName("author") val author: User,
    @SerialName("recipient_id") val recipientId: String? = null,
    @SerialName("flags") val flags: Int = 0,
    @SerialName("application_id") val applicationId: String? = null,
    @SerialName("lobby_id") val lobbyId: String? = null,
    @SerialName("channel") val channel: Channel? = null,
    @SerialName("timestamp") val timestamp: String? = null,
    @SerialName("edited_timestamp") val editedTimestamp: String? = null,
    @SerialName("attachments") val attachments: List<Attachment> = emptyList(),
    @SerialName("components") val components: List<MessageComponent> = emptyList(),
    @SerialName("activity") val activity: MessageActivity? = null,
    @SerialName("application") val application: PartialApplication? = null
)
