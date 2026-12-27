package com.jessecorbett.diskord.api.common

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.descriptors.element
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@Serializable
public data class RoleColors(
    @SerialName("primary_color") val primaryColor: Color? = null,
    @SerialName("secondary_color") val secondaryColor: Color? = null,
    @SerialName("tertiary_color") val tertiaryColor: Color? = null
)

@Serializable
public data class Role(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("color") val color: Color,
    @SerialName("colors") val colors: RoleColors? = null,
    @SerialName("hoist") val isUserListPinned: Boolean,
    @SerialName("icon") val iconHash: String? = null,
    @SerialName("unicode_emoji") val unicodeEmoji: String? = null,
    @SerialName("position") val position: Int,
    @SerialName("permissions") val permissions: Permissions,
    @SerialName("managed") val isManagedByIntegration: Boolean,
    @SerialName("mentionable") val isMentionable: Boolean,
    @SerialName("tags") val tags: RoleTags? = null,
    @SerialName("flags") val flags: Int = 0
) {
    public val roleFlags: RoleFlags
        get() = RoleFlags(flags)
}

public enum class RoleFlag(public val mask: Int) {
    IN_PROMPT(1 shl 0)
}

@Serializable(with = RoleFlagsSerializer::class)
public data class RoleFlags(val value: Int) {
    public operator fun contains(flag: RoleFlag): Boolean = (value and flag.mask) == flag.mask
    public operator fun contains(flags: RoleFlags): Boolean = (value and flags.value) == flags.value
    public operator fun plus(flags: Int): RoleFlags = RoleFlags(value or flags)
    public operator fun plus(flags: RoleFlags): RoleFlags = plus(flags.value)
    public operator fun plus(flag: RoleFlag): RoleFlags = plus(flag.mask)
    public operator fun plus(flags: Collection<RoleFlag>): RoleFlags =
        RoleFlags(flags.fold(value) { acc, flag -> acc or flag.mask })
    public operator fun minus(flags: Int): RoleFlags = RoleFlags(value and flags.inv())
    public operator fun minus(flags: RoleFlags): RoleFlags = minus(flags.value)
    public operator fun minus(flag: RoleFlag): RoleFlags = minus(flag.mask)
    public operator fun minus(flags: Collection<RoleFlag>): RoleFlags =
        RoleFlags(flags.fold(value) { acc, flag -> acc and flag.mask.inv() })

    public companion object {
        public val NONE: RoleFlags = RoleFlags(0)
        public val ALL: RoleFlags = of(*RoleFlag.entries.toTypedArray())
        public fun of(vararg flags: RoleFlag): RoleFlags =
            RoleFlags(flags.fold(0) { acc, flag -> acc or flag.mask })
    }
}

public object RoleFlagsSerializer : KSerializer<RoleFlags> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("RoleFlags", PrimitiveKind.INT)
    override fun deserialize(decoder: Decoder): RoleFlags = RoleFlags(decoder.decodeInt())
    override fun serialize(encoder: Encoder, value: RoleFlags): Unit = encoder.encodeInt(value.value)
}

@Serializable(with = RoleTagsSerializer::class)
public data class RoleTags(
    val botId: String? = null,
    val integrationId: String? = null,
    val subscriptionListingId: String? = null,
    val isPremiumSubscriber: Boolean = false,
    val isAvailableForPurchase: Boolean = false,
    val isGuildConnections: Boolean = false
)

public object RoleTagsSerializer : KSerializer<RoleTags> {
    override val descriptor: SerialDescriptor = buildClassSerialDescriptor("RoleTags") {
        element<String?>("bot_id", isOptional = true)
        element<String?>("integration_id", isOptional = true)
        element<String?>("subscription_listing_id", isOptional = true)
        element<Boolean>("premium_subscriber", isOptional = true)
        element<Boolean>("available_for_purchase", isOptional = true)
        element<Boolean>("guild_connections", isOptional = true)
    }

    override fun deserialize(decoder: Decoder): RoleTags {
        val jsonDecoder = decoder as? JsonDecoder ?: return RoleTags()
        val jsonObject = jsonDecoder.decodeJsonElement().jsonObject
        return RoleTags(
            botId = jsonObject["bot_id"]?.jsonPrimitive?.contentOrNull,
            integrationId = jsonObject["integration_id"]?.jsonPrimitive?.contentOrNull,
            subscriptionListingId = jsonObject["subscription_listing_id"]?.jsonPrimitive?.contentOrNull,
            isPremiumSubscriber = "premium_subscriber" in jsonObject,
            isAvailableForPurchase = "available_for_purchase" in jsonObject,
            isGuildConnections = "guild_connections" in jsonObject
        )
    }

    override fun serialize(encoder: Encoder, value: RoleTags) {
        val jsonEncoder = encoder as? JsonEncoder ?: return
        val map = buildJsonObject {
            value.botId?.let { put("bot_id", JsonPrimitive(it)) }
            value.integrationId?.let { put("integration_id", JsonPrimitive(it)) }
            value.subscriptionListingId?.let { put("subscription_listing_id", JsonPrimitive(it)) }
            if (value.isPremiumSubscriber) put("premium_subscriber", JsonNull)
            if (value.isAvailableForPurchase) put("available_for_purchase", JsonNull)
            if (value.isGuildConnections) put("guild_connections", JsonNull)
        }
        jsonEncoder.encodeJsonElement(map)
    }
}
