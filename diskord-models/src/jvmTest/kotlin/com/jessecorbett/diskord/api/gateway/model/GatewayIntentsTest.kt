package com.jessecorbett.diskord.api.gateway.model

import com.jessecorbett.diskord.util.defaultJson
import kotlin.test.*

class GatewayIntentsTest {

    @Test
    fun testPredefinedIntents() {
        assertEquals(0, GatewayIntents.NONE.value)
        assertFalse(GatewayIntent.GUILDS in GatewayIntents.NONE)

        assertTrue(GatewayIntent.GUILD_MEMBERS in GatewayIntents.ALL)
        assertTrue(GatewayIntent.GUILD_PRESENCES in GatewayIntents.ALL)
        assertTrue(GatewayIntent.GUILDS in GatewayIntents.ALL)

        assertFalse(GatewayIntent.GUILD_MEMBERS in GatewayIntents.NON_PRIVILEGED)
        assertFalse(GatewayIntent.GUILD_PRESENCES in GatewayIntents.NON_PRIVILEGED)
        assertTrue(GatewayIntent.GUILDS in GatewayIntents.NON_PRIVILEGED)
        assertTrue(GatewayIntent.DIRECT_MESSAGES in GatewayIntents.NON_PRIVILEGED)
    }

    @Test
    fun testIntentsAdditionAndSubtraction() {
        val base = GatewayIntents.NONE + GatewayIntent.GUILDS + GatewayIntent.GUILD_MESSAGES
        assertTrue(GatewayIntent.GUILDS in base)
        assertTrue(GatewayIntent.GUILD_MESSAGES in base)
        assertFalse(GatewayIntent.DIRECT_MESSAGES in base)

        val subtracted = base - GatewayIntent.GUILDS
        assertFalse(GatewayIntent.GUILDS in subtracted)
        assertTrue(GatewayIntent.GUILD_MESSAGES in subtracted)

        val combined = base + GatewayIntents.of(GatewayIntent.DIRECT_MESSAGES)
        assertTrue(GatewayIntent.DIRECT_MESSAGES in combined)
        assertTrue(GatewayIntent.GUILDS in combined)
    }

    @Test
    fun testContainsSubsetIntents() {
        val subset = GatewayIntents.of(GatewayIntent.GUILDS, GatewayIntent.GUILD_MESSAGES)
        val superset = GatewayIntents.of(GatewayIntent.GUILDS, GatewayIntent.GUILD_MESSAGES, GatewayIntent.DIRECT_MESSAGES)

        assertTrue(subset in superset)
        assertFalse(superset in subset)
    }

    @Test
    fun testSerializationRoundTrip() {
        val intents = GatewayIntents.of(GatewayIntent.GUILDS, GatewayIntent.GUILD_MODERATION)
        val encoded = defaultJson.encodeToString(GatewayIntentsSerializer, intents)
        val decoded = defaultJson.decodeFromString(GatewayIntentsSerializer, encoded)

        assertEquals(intents, decoded)
        assertEquals(intents.value, decoded.value)
    }
}
