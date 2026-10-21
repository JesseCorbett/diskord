package com.jessecorbett.diskord.api.common

import com.jessecorbett.diskord.internal.CodeEnum
import com.jessecorbett.diskord.internal.CodeEnumSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class ApplicationRoleConnection(
    @SerialName("platform_name") val platformName: String? = null,
    @SerialName("platform_username") val platformUsername: String? = null,
    @SerialName("metadata") val metadata: Map<String, String> = emptyMap()
)

@Serializable
public data class ApplicationRoleConnectionMetadata(
    @SerialName("type") val type: ApplicationRoleConnectionMetadataType,
    @SerialName("key") val key: String,
    @SerialName("name") val name: String,
    @SerialName("name_localizations") val nameLocalizations: Map<String, String>? = null,
    @SerialName("description") val description: String,
    @SerialName("description_localizations") val descriptionLocalizations: Map<String, String>? = null
)

@Serializable(with = ApplicationRoleConnectionMetadataTypeSerializer::class)
public enum class ApplicationRoleConnectionMetadataType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    INTEGER_LESS_THAN_OR_EQUAL(1),
    INTEGER_GREATER_THAN_OR_EQUAL(2),
    INTEGER_EQUAL(3),
    INTEGER_NOT_EQUAL(4),
    DATETIME_LESS_THAN_OR_EQUAL(5),
    DATETIME_GREATER_THAN_OR_EQUAL(6),
    BOOLEAN_EQUAL(7),
    BOOLEAN_NOT_EQUAL(8)
}

public class ApplicationRoleConnectionMetadataTypeSerializer : CodeEnumSerializer<ApplicationRoleConnectionMetadataType>(
    ApplicationRoleConnectionMetadataType.UNKNOWN,
    ApplicationRoleConnectionMetadataType.entries.toTypedArray()
)
