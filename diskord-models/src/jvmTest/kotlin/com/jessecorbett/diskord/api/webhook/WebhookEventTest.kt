package com.jessecorbett.diskord.api.webhook

import com.jessecorbett.diskord.api.interaction.CommandIntegrationType
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class WebhookEventTest {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Test
    fun testPingPayload() {
        val raw = """{"version":1,"application_id":"123","type":0}"""
        val payload = json.decodeFromString<WebhookEventPayload>(raw)
        assertEquals(1, payload.version)
        assertEquals("123", payload.applicationId)
        assertEquals(WebhookEventPayloadType.PING, payload.type)
        assertNull(payload.event)
    }

    @Test
    fun testApplicationAuthorizedEvent() {
        val raw = """
            {
              "version": 1,
              "application_id": "123456",
              "type": 1,
              "event": {
                "type": "APPLICATION_AUTHORIZED",
                "timestamp": "2026-10-18T14:42:53.064834",
                "data": {
                  "integration_type": 1,
                  "scopes": ["applications.commands"],
                  "user": {"id": "42", "username": "alice", "discriminator": "0", "avatar": null}
                }
              }
            }
        """.trimIndent()

        val payload = json.decodeFromString<WebhookEventPayload>(raw)
        assertEquals(WebhookEventPayloadType.EVENT, payload.type)
        val event = assertNotNull(payload.event)
        assertEquals(WebhookEventType.APPLICATION_AUTHORIZED, event.type)

        val auth = assertNotNull(event.decodeApplicationAuthorized(json))
        assertEquals(CommandIntegrationType.USER, auth.integrationType)
        assertEquals(listOf("applications.commands"), auth.scopes)
        assertEquals("alice", auth.user.username)
    }

    @Test
    fun testEntitlementAndLobbyMessageDeleteEvents() {
        val entitlementRaw = """
            {
              "version": 1,
              "application_id": "123",
              "type": 1,
              "event": {
                "type": "ENTITLEMENT_CREATE",
                "timestamp": "2026-10-18T18:41:21.109604",
                "data": {
                  "id": "e1",
                  "sku_id": "sku1",
                  "application_id": "123",
                  "user_id": "u1",
                  "type": 4,
                  "deleted": false
                }
              }
            }
        """.trimIndent()
        val entPayload = json.decodeFromString<WebhookEventPayload>(entitlementRaw)
        assertEquals(WebhookEventType.ENTITLEMENT_CREATE, entPayload.event?.type)
        assertEquals("sku1", entPayload.event?.decodeEntitlement(json)?.skuId)

        val lobbyDeleteRaw = """
            {
              "version": 1,
              "application_id": "123",
              "type": 1,
              "event": {
                "type": "LOBBY_MESSAGE_DELETE",
                "timestamp": "2026-08-05T21:44:09.412957",
                "data": {"id": "m1", "lobby_id": "l1"}
              }
            }
        """.trimIndent()
        val delPayload = json.decodeFromString<WebhookEventPayload>(lobbyDeleteRaw)
        assertEquals(WebhookEventType.LOBBY_MESSAGE_DELETE, delPayload.event?.type)
        val deleted = assertNotNull(delPayload.event?.decodeLobbyMessageDelete(json))
        assertEquals("m1", deleted.id)
        assertEquals("l1", deleted.lobbyId)
    }

    @Test
    fun testUnknownEventTypeFallsBackGracefully() {
        val raw = """{"version":1,"application_id":"123","type":1,"event":{"type":"FUTURE_EVENT","timestamp":"2027-01-01T00:00:00Z"}}"""
        val payload = json.decodeFromString<WebhookEventPayload>(raw)
        assertEquals(WebhookEventType.UNKNOWN, payload.event?.type)
    }
}
