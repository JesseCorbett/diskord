package com.jessecorbett.diskord.api.global

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class ModifyUser(
    @SerialName("username") val username: String? = null,
    @SerialName("avatar") val base64AvatarData: String? = null,
    @SerialName("banner") val base64BannerData: String? = null
)
