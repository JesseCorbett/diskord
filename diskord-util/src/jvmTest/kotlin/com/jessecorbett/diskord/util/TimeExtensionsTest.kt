package com.jessecorbett.diskord.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class TimeExtensionsTest {

    @Test
    fun testAllTimestampFormats() {
        val instant = Instant.fromEpochSeconds(1700000000)

        assertEquals("<t:1700000000:R>", instant.toTimestamp(TimestampFormat.RELATIVE))
        assertEquals("<t:1700000000:D>", instant.toTimestamp(TimestampFormat.LONG_DATE))
        assertEquals("<t:1700000000:d>", instant.toTimestamp(TimestampFormat.SHORT_DATE))
        assertEquals("<t:1700000000:T>", instant.toTimestamp(TimestampFormat.LONG_TIME))
        assertEquals("<t:1700000000:t>", instant.toTimestamp(TimestampFormat.SHORT_TIME))
        assertEquals("<t:1700000000:F>", instant.toTimestamp(TimestampFormat.LONG_DATE_TIME))
        assertEquals("<t:1700000000:f>", instant.toTimestamp(TimestampFormat.SHORT_DATE_TIME))
    }

    @Test
    fun testDefaultFormatIsRelative() {
        val instant = Instant.fromEpochSeconds(1700000000)
        assertEquals("<t:1700000000:R>", instant.toTimestamp())
    }
}
