package com.jessecorbett.diskord.api.gateway

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class WebSocketCloseCodeTest {

    @Test
    fun testLookupStandardCodes() {
        val normal = WebSocketCloseCode.entries.find { it.code == 1000.toShort() }
        assertEquals(WebSocketCloseCode.NORMAL_CLOSURE, normal)

        val goingAway = WebSocketCloseCode.entries.find { it.code == 1001.toShort() }
        assertEquals(WebSocketCloseCode.SERVER_GOING_AWAY, goingAway)
    }

    @Test
    fun testLookupDiscordCodes() {
        assertEquals(
            WebSocketCloseCode.AUTHENTICATION_FAILED,
            WebSocketCloseCode.entries.find { it.code == 4004.toShort() }
        )
        assertEquals(
            WebSocketCloseCode.INVALID_SHARD,
            WebSocketCloseCode.entries.find { it.code == 4010.toShort() }
        )
        assertEquals(
            WebSocketCloseCode.SHARDING_REQUIRED,
            WebSocketCloseCode.entries.find { it.code == 4011.toShort() }
        )
        assertEquals(
            WebSocketCloseCode.INVALID_API_VERSION,
            WebSocketCloseCode.entries.find { it.code == 4012.toShort() }
        )
        assertEquals(
            WebSocketCloseCode.INVALID_INTENTS,
            WebSocketCloseCode.entries.find { it.code == 4013.toShort() }
        )
        assertEquals(
            WebSocketCloseCode.DISALLOWED_INTENTS,
            WebSocketCloseCode.entries.find { it.code == 4014.toShort() }
        )
    }

    @Test
    fun testUnrecognizedCodeReturnsNull() {
        val unknown = WebSocketCloseCode.entries.find { it.code == 9999.toShort() }
        assertNull(unknown)
    }
}
