package com.jessecorbett.diskord.api.monetization

import com.jessecorbett.diskord.internal.client.RestClient
import com.jessecorbett.diskord.util.DiskordInternals
import io.ktor.client.call.body
import io.ktor.client.request.setBody

@OptIn(DiskordInternals::class)
public class EntitlementClient(public val applicationId: String, client: RestClient) : RestClient by client {

    /**
     * Get all entitlements for an application.
     *
     * @param userId Filter entitlements by user ID.
     * @param skuIds Filter entitlements by SKU IDs.
     * @param guildId Filter entitlements by guild ID.
     * @param excludeEnded Whether to exclude ended entitlements.
     * @param before Retrieve entitlements before this entitlement ID.
     * @param after Retrieve entitlements after this entitlement ID.
     * @param limit Max number of entitlements to return (1-100).
     * @param excludeDeleted Whether to exclude deleted entitlements (Discord defaults to true).
     *
     * @return List of [Entitlement]s.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getEntitlements(
        userId: String? = null,
        skuIds: List<String>? = null,
        guildId: String? = null,
        excludeEnded: Boolean = false,
        before: String? = null,
        after: String? = null,
        limit: Int? = null,
        excludeDeleted: Boolean? = null
    ): List<Entitlement> {
        val params = mutableListOf<String>()
        if (userId != null) params += "user_id=$userId"
        if (skuIds != null && skuIds.isNotEmpty()) params += "sku_ids=${skuIds.joinToString(",")}"
        if (guildId != null) params += "guild_id=$guildId"
        if (excludeEnded) params += "exclude_ended=true"
        if (excludeDeleted != null) params += "exclude_deleted=$excludeDeleted"
        if (before != null) params += "before=$before"
        if (after != null) params += "after=$after"
        if (limit != null) params += "limit=$limit"
        val query = if (params.isNotEmpty()) "?" + params.joinToString("&") else ""
        return GET("/applications/$applicationId/entitlements", query).body()
    }

    /**
     * Get a single entitlement by ID.
     *
     * @param entitlementId The ID of the entitlement.
     * @return The [Entitlement].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getEntitlement(entitlementId: String): Entitlement =
        GET("/applications/$applicationId/entitlements/$entitlementId").body()

    /**
     * Marks a given entitlement for the user as consumed.
     *
     * Only available for consumable SKUs.
     *
     * @param entitlementId The ID of the entitlement to consume.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun consumeEntitlement(entitlementId: String) {
        POST("/applications/$applicationId/entitlements/$entitlementId/consume").body<Unit>()
    }

    /**
     * Creates a test entitlement for a given SKU for a given guild or user.
     *
     * @param entitlement The test entitlement definition.
     * @return The created [Entitlement].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun createTestEntitlement(entitlement: CreateTestEntitlement): Entitlement =
        POST("/applications/$applicationId/entitlements") {
            setBody(entitlement)
        }.body()

    /**
     * Deletes a currently-active test entitlement.
     *
     * @param entitlementId The ID of the test entitlement to delete.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun deleteTestEntitlement(entitlementId: String) {
        DELETE("/applications/$applicationId/entitlements/$entitlementId").body<Unit>()
    }

    /**
     * Get all SKUs for an application.
     *
     * @return List of [Sku]s.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getSkus(): List<Sku> =
        GET("/applications/$applicationId/skus").body()

    /**
     * Creates a [SubscriptionClient] for a specific SKU.
     *
     * @param skuId The SKU ID.
     * @return A [SubscriptionClient] for the SKU.
     */
    public fun subscriptions(skuId: String): SubscriptionClient = SubscriptionClient(skuId, this)

    /**
     * Returns all subscriptions containing the SKU, filtered by user.
     *
     * @param skuId The SKU ID.
     * @param before List subscriptions before this ID.
     * @param after List subscriptions after this ID.
     * @param limit Number of results to return (1-100).
     * @param userId User ID for which to return subscriptions.
     *
     * @return List of [Subscription] objects.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getSkuSubscriptions(
        skuId: String,
        before: String? = null,
        after: String? = null,
        limit: Int? = null,
        userId: String? = null
    ): List<Subscription> = subscriptions(skuId).getSubscriptions(before, after, limit, userId)

    /**
     * Get a subscription by its ID.
     *
     * @param skuId The SKU ID.
     * @param subscriptionId The subscription ID.
     * @return The [Subscription] object.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getSkuSubscription(skuId: String, subscriptionId: String): Subscription =
        subscriptions(skuId).getSubscription(subscriptionId)
}
