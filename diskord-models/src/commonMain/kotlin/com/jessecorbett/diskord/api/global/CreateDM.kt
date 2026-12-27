package com.jessecorbett.diskord.api.global

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class CreateDM(@SerialName("recipient_id") val recipientId: String)

@Deprecated("Intended for the deprecated GameBridge SDK.")
@Serializable
public data class CreateGroupDM(
    @SerialName("access_tokens") val accessTokens: List<String>,
    @SerialName("nicks") val nicks: Map<String, String> = emptyMap()
)
