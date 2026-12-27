package com.jessecorbett.diskord.api.guild

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class UpdateTemplate(
    @SerialName("name") val name: String? = null,
    @SerialName("description") val description: String? = null
)
