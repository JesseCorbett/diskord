package com.jessecorbett.diskord.api.guild

import com.jessecorbett.diskord.api.common.Color
import com.jessecorbett.diskord.api.common.Permissions
import com.jessecorbett.diskord.api.common.RoleColors
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class CreateGuildRole(
    @SerialName("name") val name: String? = null,
    @SerialName("permissions") val permissions: Permissions? = null,
    @SerialName("color") val color: Color? = null,
    @SerialName("colors") val colors: RoleColors? = null,
    @SerialName("hoist") val displayedSeparately: Boolean? = null,
    @SerialName("icon") val icon: String? = null,
    @SerialName("unicode_emoji") val unicodeEmoji: String? = null,
    @SerialName("mentionable") val mentionable: Boolean? = null
)
