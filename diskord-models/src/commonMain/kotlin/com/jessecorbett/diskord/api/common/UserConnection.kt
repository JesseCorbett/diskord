package com.jessecorbett.diskord.api.common

import com.jessecorbett.diskord.internal.CodeEnum
import com.jessecorbett.diskord.internal.CodeEnumSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class UserConnection(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("type") val type: String,
    @SerialName("revoked") val revoked: Boolean? = null,
    @SerialName("integrations") val integrations: List<GuildIntegration> = emptyList(),
    @SerialName("verified") val verified: Boolean = false,
    @SerialName("friend_sync") val friendSync: Boolean = false,
    @SerialName("show_activity") val showActivity: Boolean = false,
    @SerialName("two_way_link") val twoWayLink: Boolean = false,
    @SerialName("visibility") val visibility: Int = 0
) {
    public val visibilityType: UserConnectionVisibility
        get() = UserConnectionVisibility.entries.find { it.code == visibility } ?: UserConnectionVisibility.UNKNOWN
}

@Serializable(with = UserConnectionVisibilitySerializer::class)
public enum class UserConnectionVisibility(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    NONE(0),
    EVERYONE(1)
}

public class UserConnectionVisibilitySerializer : CodeEnumSerializer<UserConnectionVisibility>(
    UserConnectionVisibility.UNKNOWN,
    UserConnectionVisibility.entries.toTypedArray()
)
