package com.jessecorbett.diskord.internal.client

import com.jessecorbett.diskord.api.DiscordUserType
import com.jessecorbett.diskord.api.monetization.EntitlementClient
import com.jessecorbett.diskord.api.monetization.SubscriptionClient
import com.jessecorbett.diskord.api.monetization.SubscriptionStatus
import io.ktor.client.engine.mock.*
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SubscriptionClientMockTest {

    private val sampleSubscriptionJson = """
        {
            "id": "sub_123",
            "user_id": "user_456",
            "sku_ids": ["sku_789"],
            "entitlement_ids": [],
            "renewal_sku_ids": null,
            "current_period_start": "2024-01-01T00:00:00Z",
            "current_period_end": "2024-02-01T00:00:00Z",
            "status": 0,
            "canceled_at": null
        }
    """.trimIndent()

    private val sampleSkuJson = """
        {
            "id": "sku_789",
            "type": 5,
            "application_id": "app_001",
            "name": "Pro Tier",
            "slug": "pro-tier",
            "flags": 128
        }
    """.trimIndent()

    @Test
    fun testGetSubscriptions() = runTest {
        var requestedPath: String? = null

        val engine = MockEngine { request ->
            requestedPath = request.url.fullPath
            respond(
                content = "[$sampleSubscriptionJson]",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val subscriptionClient = SubscriptionClient("sku_789", restClient)

        val subs = subscriptionClient.getSubscriptions(userId = "user_456", limit = 10)
        assertEquals("/api/v10/skus/sku_789/subscriptions?limit=10&user_id=user_456", requestedPath)
        assertEquals(1, subs.size)
        assertEquals("sub_123", subs[0].id)
        assertEquals(SubscriptionStatus.ACTIVE, subs[0].status)
    }

    @Test
    fun testGetSubscriptionById() = runTest {
        var requestedPath: String? = null

        val engine = MockEngine { request ->
            requestedPath = request.url.fullPath
            respond(
                content = sampleSubscriptionJson,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val subscriptionClient = SubscriptionClient("sku_789", restClient)

        val sub = subscriptionClient.getSubscription("sub_123")
        assertEquals("/api/v10/skus/sku_789/subscriptions/sub_123", requestedPath)
        assertEquals("sub_123", sub.id)
    }

    @Test
    fun testEntitlementClientSubscriptionsHelper() = runTest {
        var requestedPath: String? = null

        val engine = MockEngine { request ->
            requestedPath = request.url.fullPath
            if (request.url.fullPath.contains("/skus/sku_789/subscriptions")) {
                respond(
                    content = "[$sampleSubscriptionJson]",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            } else {
                respond(
                    content = "[$sampleSkuJson]",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            }
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val entitlementClient = EntitlementClient("app_001", restClient)

        val skus = entitlementClient.getSkus()
        assertEquals("/api/v10/applications/app_001/skus", requestedPath)
        assertEquals(1, skus.size)

        val subs = entitlementClient.getSkuSubscriptions("sku_789")
        assertEquals("/api/v10/skus/sku_789/subscriptions", requestedPath)
        assertEquals(1, subs.size)
    }

    @Test
    fun testGetEntitlementAndExcludeDeletedQuery() = runTest {
        val sampleEntitlementJson = """
            {
                "id": "ent_1",
                "sku_id": "sku_789",
                "application_id": "app_001",
                "type": 8,
                "deleted": false
            }
        """.trimIndent()
        var requestedPath: String? = null

        val engine = MockEngine { request ->
            requestedPath = request.url.fullPath
            val body = if (request.url.encodedPath.endsWith("/ent_1")) sampleEntitlementJson else "[$sampleEntitlementJson]"
            respond(
                content = body,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val entitlementClient = EntitlementClient("app_001", restClient)

        val single = entitlementClient.getEntitlement("ent_1")
        assertEquals("/api/v10/applications/app_001/entitlements/ent_1", requestedPath)
        assertEquals("ent_1", single.id)

        val list = entitlementClient.getEntitlements(excludeEnded = true, excludeDeleted = false)
        assertEquals("/api/v10/applications/app_001/entitlements?exclude_ended=true&exclude_deleted=false", requestedPath)
        assertEquals(1, list.size)
    }
}
