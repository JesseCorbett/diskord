package com.jessecorbett.diskord.api.monetization

import com.jessecorbett.diskord.internal.CodeEnum
import com.jessecorbett.diskord.internal.CodeEnumSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class Entitlement(
    @SerialName("id") val id: String,
    @SerialName("sku_id") val skuId: String,
    @SerialName("application_id") val applicationId: String,
    @SerialName("user_id") val userId: String? = null,
    @SerialName("type") val type: EntitlementType,
    @SerialName("deleted") val deleted: Boolean = false,
    @SerialName("starts_at") val startsAt: String? = null,
    @SerialName("ends_at") val endsAt: String? = null,
    @SerialName("guild_id") val guildId: String? = null,
    @SerialName("subscription_id") val subscriptionId: String? = null,
    @SerialName("consumed") val consumed: Boolean? = null
)

@Serializable(with = EntitlementTypeSerializer::class)
public enum class EntitlementType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    PURCHASE(1),
    PREMIUM_SUBSCRIPTION(2),
    DEVELOPER_GIFT(3),
    TEST_MODE_PURCHASE(4),
    FREE_PURCHASE(5),
    USER_GIFT(6),
    PREMIUM_PURCHASE(7),
    APPLICATION_SUBSCRIPTION(8)
}

public class EntitlementTypeSerializer : CodeEnumSerializer<EntitlementType>(
    EntitlementType.UNKNOWN,
    EntitlementType.entries.toTypedArray()
)

@Serializable(with = EntitlementOwnerTypeSerializer::class)
public enum class EntitlementOwnerType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    GUILD(1),
    USER(2)
}

public class EntitlementOwnerTypeSerializer : CodeEnumSerializer<EntitlementOwnerType>(
    EntitlementOwnerType.UNKNOWN,
    EntitlementOwnerType.entries.toTypedArray()
)

@Serializable
public data class CreateTestEntitlement(
    @SerialName("sku_id") val skuId: String,
    @SerialName("owner_id") val ownerId: String,
    @SerialName("owner_type") val ownerType: Int
) {
    public constructor(
        skuId: String,
        ownerId: String,
        ownerType: EntitlementOwnerType
    ) : this(skuId, ownerId, ownerType.code)
}

@Serializable
public data class Sku(
    @SerialName("id") val id: String,
    @SerialName("type") val type: SkuType,
    @SerialName("application_id") val applicationId: String,
    @SerialName("name") val name: String,
    @SerialName("slug") val slug: String,
    @SerialName("flags") val flags: Int = 0
)

@Serializable(with = SkuTypeSerializer::class)
public enum class SkuType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    DURABLE(2),
    CONSUMABLE(3),
    SUBSCRIPTION(5),
    SUBSCRIPTION_GROUP(6)
}

public class SkuTypeSerializer : CodeEnumSerializer<SkuType>(
    SkuType.UNKNOWN,
    SkuType.entries.toTypedArray()
)

public enum class SkuFlag(public val value: Int) {
    AVAILABLE(1 shl 2),
    GUILD_SUBSCRIPTION(1 shl 7),
    USER_SUBSCRIPTION(1 shl 8)
}
