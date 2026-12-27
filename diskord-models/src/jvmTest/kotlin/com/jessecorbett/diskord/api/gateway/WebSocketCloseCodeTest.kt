package com.jessecorbett.diskord.api.gateway

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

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

    @Test
    fun testReconnectableAndSessionInvalidationFlags() {
        val fatalCodes = setOf(
            WebSocketCloseCode.AUTHENTICATION_FAILED,
            WebSocketCloseCode.INVALID_SHARD,
            WebSocketCloseCode.SHARDING_REQUIRED,
            WebSocketCloseCode.INVALID_API_VERSION,
            WebSocketCloseCode.INVALID_INTENTS,
            WebSocketCloseCode.DISALLOWED_INTENTS
        )
        for (code in fatalCodes) {
            assertFalse(code.isReconnectable, "$code should not be reconnectable")
            assertTrue(code.invalidatesSession, "$code should invalidate session")
        }

        val sessionResetCodes = setOf(
            WebSocketCloseCode.NOT_AUTHENTICATED,
            WebSocketCloseCode.INVALID_SEQUENCE_NUMBER,
            WebSocketCloseCode.SESSION_TIMEOUT
        )
        for (code in sessionResetCodes) {
            assertTrue(code.isReconnectable, "$code should be reconnectable")
            assertTrue(code.invalidatesSession, "$code should invalidate session")
        }

        val resumableCodes = setOf(
            WebSocketCloseCode.UNKNOWN_ERROR,
            WebSocketCloseCode.UNKNOWN_OP_CODE,
            WebSocketCloseCode.PAYLOAD_DECODE_ERROR,
            WebSocketCloseCode.ALREADY_AUTHENTICATED,
            WebSocketCloseCode.PAYLOAD_RATE_LIMITED
        )
        for (code in resumableCodes) {
            assertTrue(code.isReconnectable, "$code should be reconnectable")
            assertFalse(code.invalidatesSession, "$code should allow resuming")
        }
    }
}
