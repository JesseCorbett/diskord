package com.jessecorbett.diskord.bot

import com.jessecorbett.diskord.api.gateway.model.GatewayIntent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MultiplatformBotSmokeTest {

    @Test
    fun testBuildBotWorksAcrossTargets() {
        val bot = buildBot("test-token") {
            +GatewayIntent.MESSAGE_CONTENT
            events {
                on(guildDelete) { }
                on(channelInfo) { }
                on(soundboardSounds) { }
                on(voiceChannelStatusUpdate) { }
                on(voiceChannelStartTimeUpdate) { }
            }
            interactions {
                autoSync = false
                slashCommand("ping", "Ping") {
                    handle { respond("pong") }
                }
            }
        }

        assertTrue(GatewayIntent.GUILDS in bot.intents)
        assertTrue(GatewayIntent.MESSAGE_CONTENT in bot.intents)
        assertEquals(1, bot.interactions.declaration.globalCommands.size)
    }
}
