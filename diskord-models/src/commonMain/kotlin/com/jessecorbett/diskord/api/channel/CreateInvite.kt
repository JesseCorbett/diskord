package com.jessecorbett.diskord.api.channel

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class CreateInvite(
    @SerialName("max_age") val expiresInSeconds: Int = 86400, // 24 hours
    @SerialName("max_uses") val maxUses: Int = 0, // 0 for unlimited
    @SerialName("temporary") val temporaryMembership: Boolean = false,
    @SerialName("unique") val doNotAttemptReuse: Boolean = false,
    @SerialName("target_type") val targetType: Int? = null,
    @SerialName("target_user_id") val targetUserId: String? = null,
    @SerialName("target_application_id") val targetApplicationId: String? = null,
    @SerialName("target_user_ids") val targetUserIds: List<String>? = null,
    @SerialName("role_ids") val roleIds: List<String>? = null
)
