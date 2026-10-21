package com.jessecorbett.diskord.api.monetization

import com.jessecorbett.diskord.internal.CodeEnum
import com.jessecorbett.diskord.internal.CodeEnumSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class Subscription(
    @SerialName("id") val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("sku_ids") val skuIds: List<String>,
    @SerialName("entitlement_ids") val entitlementIds: List<String>,
    @SerialName("renewal_sku_ids") val renewalSkuIds: List<String>? = null,
    @SerialName("current_period_start") val currentPeriodStart: String,
    @SerialName("current_period_end") val currentPeriodEnd: String,
    @SerialName("status") val status: SubscriptionStatus,
    @SerialName("canceled_at") val canceledAt: String? = null,
    @SerialName("country") val country: String? = null
)

@Serializable(with = SubscriptionStatusSerializer::class)
public enum class SubscriptionStatus(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    ACTIVE(0),
    INACTIVE(1),
    ENDING(2)
}

public class SubscriptionStatusSerializer : CodeEnumSerializer<SubscriptionStatus>(
    SubscriptionStatus.UNKNOWN,
    SubscriptionStatus.entries.toTypedArray()
)
