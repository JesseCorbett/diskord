package com.jessecorbett.diskord.api.common

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class UserFlagsTest {
    @Test
    fun `should be equal to none if empty`() {
        val flags = UserFlags(0)

        assertEquals(UserFlags.NONE, flags)
    }

    @Test
    fun `should handle detecting a flag in flags (our values)`() {
        val flags = UserFlags(UserFlag.HYPESQUAD_EVENTS.mask + UserFlag.HOUSE_BRAVERY.mask)

        assertTrue(UserFlag.HYPESQUAD_EVENTS in flags)
        assertTrue(UserFlag.HOUSE_BRAVERY in flags)
        assertFalse(UserFlag.HOUSE_BALANCE in flags)
        assertFalse(UserFlag.HOUSE_BRILLIANCE in flags)
    }

    @Test
    fun `should handle detecting a flag in flags (real values)`() {
        val flags = UserFlags(640) // HOUSE_BRILLIANCE, EARLY_SUPPORTER

        assertTrue(UserFlag.EARLY_SUPPORTER in flags)
        assertTrue(UserFlag.HOUSE_BRILLIANCE in flags)
        assertFalse(UserFlag.HOUSE_BRAVERY in flags)
        assertFalse(UserFlag.HOUSE_BALANCE in flags)
    }
}
