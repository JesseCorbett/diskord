package com.jessecorbett.diskord.api.application

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Request body for creating an application-owned emoji.
 */
@Serializable
public data class CreateApplicationEmoji(
    @SerialName("name") val name: String,
    @SerialName("image") val base64ImageData: String
)

/**
 * Request body for modifying an application-owned emoji.
 */
@Serializable
public data class PatchApplicationEmoji(
    @SerialName("name") val name: String
)
