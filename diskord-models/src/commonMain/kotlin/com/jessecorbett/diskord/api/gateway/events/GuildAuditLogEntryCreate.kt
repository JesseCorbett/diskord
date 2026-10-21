package com.jessecorbett.diskord.api.gateway.events

import com.jessecorbett.diskord.api.common.audit.AuditLogEntry
import com.jessecorbett.diskord.util.defaultJson
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonPrimitive

@Serializable(with = GuildAuditLogEntryCreateSerializer::class)
public data class GuildAuditLogEntryCreate(
    val guildId: String,
    val entry: AuditLogEntry
)

public object GuildAuditLogEntryCreateSerializer : KSerializer<GuildAuditLogEntryCreate> {
    override val descriptor: SerialDescriptor = JsonElement.serializer().descriptor

    override fun deserialize(decoder: Decoder): GuildAuditLogEntryCreate {
        val json = decoder.decodeSerializableValue(JsonElement.serializer()) as JsonObject
        val guildId = json["guild_id"]?.jsonPrimitive?.content ?: ""
        val entry = defaultJson.decodeFromJsonElement<AuditLogEntry>(json)
        return GuildAuditLogEntryCreate(guildId, entry)
    }

    override fun serialize(encoder: Encoder, value: GuildAuditLogEntryCreate) {
        val json = defaultJson.encodeToJsonElement(value.entry) as JsonObject
        val map = json.toMutableMap()
        map["guild_id"] = JsonPrimitive(value.guildId)
        encoder.encodeSerializableValue(JsonElement.serializer(), JsonObject(map))
    }
}
