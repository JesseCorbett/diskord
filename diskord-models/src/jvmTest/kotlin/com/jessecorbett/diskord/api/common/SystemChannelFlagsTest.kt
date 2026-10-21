package com.jessecorbett.diskord.api.common

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class SystemChannelFlagsTest {
    @Test
    fun `should handle flags which contain certain flags`() {
        val flags = SystemChannelFlags.of(SystemChannelFlag.SUPPRESS_JOIN_NOTIFICATIONS)

        assertTrue(SystemChannelFlag.SUPPRESS_JOIN_NOTIFICATIONS in flags)
        assertFalse(SystemChannelFlag.SUPPRESS_PREMIUM_SUBSCRIPTIONS in flags)
    }

    @Test
    fun `should handle adding flags`() {
        var flags = SystemChannelFlags.NONE + SystemChannelFlags.of(SystemChannelFlag.SUPPRESS_PREMIUM_SUBSCRIPTIONS)
        assertFalse(SystemChannelFlag.SUPPRESS_JOIN_NOTIFICATIONS in flags)
        assertTrue(SystemChannelFlag.SUPPRESS_PREMIUM_SUBSCRIPTIONS in flags)

        flags += SystemChannelFlag.SUPPRESS_JOIN_NOTIFICATIONS
        assertTrue(SystemChannelFlag.SUPPRESS_JOIN_NOTIFICATIONS in flags)
    }

    @Test
    fun `should handle removing flags`() {
        val flags = SystemChannelFlags.ALL - SystemChannelFlag.SUPPRESS_PREMIUM_SUBSCRIPTIONS
        assertFalse(SystemChannelFlag.SUPPRESS_PREMIUM_SUBSCRIPTIONS in flags)
    }
}
