package com.jessecorbett.diskord.util

import com.jessecorbett.diskord.api.common.audit.AuditLogChange
import com.jessecorbett.diskord.api.common.audit.AuditLogEntry
import com.jessecorbett.diskord.api.common.audit.UnknownAuditLogChange
import com.jessecorbett.diskord.api.common.audit.UnknownAuditLogEntry
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

/**
 * Our base [Json] configuration
 */
@DiskordInternals
public val defaultJson: Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = true
    coerceInputValues = true
    serializersModule = SerializersModule {
        polymorphic(AuditLogEntry::class) {
            defaultDeserializer { UnknownAuditLogEntry.serializer() }
        }
        polymorphic(AuditLogChange::class) {
            defaultDeserializer { UnknownAuditLogChange.serializer() }
        }
    }
}

/**
 * Relaxed [Json] instance that omits null values from (de-)serialized objects
 */
@DiskordInternals
public val omitNullsJson: Json = Json(defaultJson) {
    encodeDefaults = false
}
