package com.jessecorbett.diskord.api.gateway.model

import com.jessecorbett.diskord.api.common.Emoji
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.descriptors.element
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

@Serializable
public data class UserStatusActivity(
    @SerialName("name") val name: String,
    @SerialName("type") val type: ActivityType,
    @SerialName("url") val streamUrl: String? = null,
    @SerialName("created_at") val createdAt: Long? = null,
    @SerialName("timestamps") val timestamps: Timestamps? = null,
    @SerialName("application_id") val applicationId: String? = null,
    @SerialName("details") val details: String? = null,
    @SerialName("details_url") val detailsUrl: String? = null,
    @SerialName("state") val partyStatus: String? = null,
    @SerialName("state_url") val stateUrl: String? = null,
    @SerialName("emoji") val emoji: Emoji? = null,
    @SerialName("party") val party: ActivityParty? = null,
    @SerialName("assets") val assets: Assets? = null,
    @SerialName("secrets") val secrets: RichPresenceSecrets? = null,
    @SerialName("instance") val activityIsInstanced: Boolean? = null,
    @SerialName("flags") val activityFlags: Int? = null,
    @SerialName("buttons") val buttons: List<ActivityButton>? = null,
    @SerialName("status_display_type") val statusDisplayType: Int? = null
)

@Serializable(with = ActivityButtonSerializer::class)
public data class ActivityButton(
    @SerialName("label") val label: String,
    @SerialName("url") val url: String? = null
)

public object ActivityButtonSerializer : KSerializer<ActivityButton> {
    override val descriptor: SerialDescriptor = buildClassSerialDescriptor("ActivityButton") {
        element<String>("label")
        element<String?>("url", isOptional = true)
    }

    override fun deserialize(decoder: Decoder): ActivityButton {
        val jsonDecoder = decoder as? JsonDecoder
            ?: throw SerializationException("ActivityButton can only be deserialized from JSON")
        return when (val element = jsonDecoder.decodeJsonElement()) {
            is JsonPrimitive -> ActivityButton(label = element.content, url = null)
            is JsonObject -> ActivityButton(
                label = element["label"]?.jsonPrimitive?.content ?: "",
                url = element["url"]?.jsonPrimitive?.contentOrNull
            )
            else -> throw SerializationException("Unexpected JSON element for ActivityButton: $element")
        }
    }

    override fun serialize(encoder: Encoder, value: ActivityButton) {
        val jsonEncoder = encoder as? JsonEncoder
            ?: throw SerializationException("ActivityButton can only be serialized to JSON")
        if (value.url != null) {
            jsonEncoder.encodeJsonElement(
                JsonObject(
                    mapOf(
                        "label" to JsonPrimitive(value.label),
                        "url" to JsonPrimitive(value.url)
                    )
                )
            )
        } else {
            jsonEncoder.encodeJsonElement(JsonPrimitive(value.label))
        }
    }
}

@Serializable
public data class Timestamps(
    @SerialName("start") val startEpochMilli: Long? = null,
    @SerialName("end") val endEpochMilli: Long? = null
)

@Serializable
public data class ActivityParty(
    @SerialName("id") val id: String? = null,
    @SerialName("size") val size: List<Int>? = null
)

@Serializable
public data class Assets(
    @SerialName("large_image") val largeImage: String? = null,
    @SerialName("large_text") val largeImageText: String? = null,
    @SerialName("large_url") val largeUrl: String? = null,
    @SerialName("small_image") val smallImage: String? = null,
    @SerialName("small_text") val smallImageText: String? = null,
    @SerialName("small_url") val smallUrl: String? = null,
    @SerialName("invite_cover_image") val inviteCoverImage: String? = null
)

@Serializable
public data class RichPresenceSecrets(
    @SerialName("join") val joinParty: String? = null,
    @SerialName("spectate") val spectate: String? = null,
    @SerialName("match") val joinInstance: String? = null
)

@Serializable(with = ActivityTypeSerializer::class)
public enum class ActivityType(public val code: Int) {
    UNKNOWN(-1),
    GAME(0),
    STREAMING(1),
    LISTENING(2),
    WATCHING(3),
    CUSTOM_STATUS(4),
    COMPETING(5)
}

public object ActivityTypeSerializer : KSerializer<ActivityType> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("ActivityType", PrimitiveKind.INT)

    override fun deserialize(decoder: Decoder): ActivityType {
        val value = decoder.decodeInt()
        return ActivityType.entries.find { it.code == value } ?: ActivityType.UNKNOWN
    }

    override fun serialize(encoder: Encoder, value: ActivityType) {
        encoder.encodeInt(value.code)
    }
}

public enum class StatusDisplayType(public val code: Int) {
    NAME(0),
    STATE(1),
    DETAILS(2)
}

public enum class ActivityFlag(public val mask: Int) {
    INSTANCE(1 shl 0),
    JOIN(1 shl 1),
    SPECTATE(1 shl 2),
    JOIN_REQUEST(1 shl 3),
    SYNC(1 shl 4),
    PLAY(1 shl 5),
    PARTY_PRIVACY_FRIENDS(1 shl 6),
    PARTY_PRIVACY_VOICE_CHANNEL(1 shl 7),
    EMBEDDED(1 shl 8)
}
