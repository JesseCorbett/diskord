package com.jessecorbett.diskord.api.monetization

import com.jessecorbett.diskord.internal.client.RestClient
import com.jessecorbett.diskord.util.DiskordInternals
import io.ktor.client.call.body

/**
 * A REST client for managing subscriptions for a specific SKU.
 *
 * @param skuId The SKU ID.
 * @param client The REST client implementation.
 */
@OptIn(DiskordInternals::class)
public class SubscriptionClient(public val skuId: String, client: RestClient) : RestClient by client {

    /**
     * Returns all subscriptions containing the SKU, filtered by user.
     *
     * @param before List subscriptions before this ID.
     * @param after List subscriptions after this ID.
     * @param limit Number of results to return (1-100).
     * @param userId User ID for which to return subscriptions.
     *
     * @return List of [Subscription] objects.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getSubscriptions(
        before: String? = null,
        after: String? = null,
        limit: Int? = null,
        userId: String? = null
    ): List<Subscription> {
        val params = mutableListOf<String>()
        if (before != null) params += "before=$before"
        if (after != null) params += "after=$after"
        if (limit != null) params += "limit=$limit"
        if (userId != null) params += "user_id=$userId"
        val query = if (params.isNotEmpty()) "?" + params.joinToString("&") else ""
        return GET("/skus/$skuId/subscriptions", query).body()
    }

    /**
     * Get a subscription by its ID.
     *
     * @param subscriptionId The subscription ID.
     * @return The [Subscription] object.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getSubscription(subscriptionId: String): Subscription =
        GET("/skus/$skuId/subscriptions/$subscriptionId").body()
}
