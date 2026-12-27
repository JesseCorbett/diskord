package com.jessecorbett.diskord.api.exceptions

import com.jessecorbett.diskord.util.defaultJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RateLimitExceededSerializationTest {

    @Test
    fun testDeserializeRateLimitExceeded() {
        val json = """
            {
                "message": "You are being rate limited.",
                "retry_after": 2.5,
                "global": false
            }
        """.trimIndent()

        val decoded = defaultJson.decodeFromString(RateLimitExceeded.serializer(), json)
        assertEquals("You are being rate limited.", decoded.message)
        assertEquals(2.5, decoded.retryAfterSeconds)
        assertFalse(decoded.isGlobal)
    }

    @Test
    fun testDeserializeGlobalRateLimitExceeded() {
        val json = """
            {
                "message": "Global rate limit hit",
                "retry_after": 10.0,
                "global": true
            }
        """.trimIndent()

        val decoded = defaultJson.decodeFromString(RateLimitExceeded.serializer(), json)
        assertEquals("Global rate limit hit", decoded.message)
        assertEquals(10.0, decoded.retryAfterSeconds)
        assertTrue(decoded.isGlobal)
    }

    @Test
    fun testRoundTripRateLimitExceeded() {
        val original = RateLimitExceeded("Slow down", 0.75, false, code = 20028)
        val encoded = defaultJson.encodeToString(RateLimitExceeded.serializer(), original)
        val decoded = defaultJson.decodeFromString(RateLimitExceeded.serializer(), encoded)

        assertEquals(original.message, decoded.message)
        assertEquals(original.retryAfterSeconds, decoded.retryAfterSeconds)
        assertEquals(original.isGlobal, decoded.isGlobal)
        assertEquals(20028, decoded.code)
    }
}
