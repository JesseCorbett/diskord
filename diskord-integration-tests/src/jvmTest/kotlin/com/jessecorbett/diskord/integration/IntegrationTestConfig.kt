package com.jessecorbett.diskord.integration

import com.jessecorbett.diskord.api.application.ApplicationClient
import com.jessecorbett.diskord.api.channel.ChannelClient
import com.jessecorbett.diskord.api.global.GlobalClient
import com.jessecorbett.diskord.api.guild.GuildClient
import com.jessecorbett.diskord.api.interaction.CommandClient
import com.jessecorbett.diskord.api.user.UserClient
import com.jessecorbett.diskord.api.webhook.WebhookClient
import com.jessecorbett.diskord.bot.BotBuilder
import com.jessecorbett.diskord.bot.DiskordBot
import com.jessecorbett.diskord.bot.buildBot
import com.jessecorbett.diskord.internal.client.RestClient
import org.junit.jupiter.api.Assumptions

object IntegrationTestConfig {
    val token: String? = System.getenv("TEST_BOT_TOKEN")
        ?: System.getProperty("TEST_BOT_TOKEN")
        ?: System.getProperty("test.bot.token")

    val guildId: String = System.getenv("TEST_GUILD_ID")
        ?: System.getProperty("TEST_GUILD_ID")
        ?: "424046347428167688"

    val channelId: String = System.getenv("TEST_CHANNEL_ID")
        ?: System.getProperty("TEST_CHANNEL_ID")
        ?: "424046633253339136"

    fun ensureConfigured() {
        Assumptions.assumeTrue(
            !token.isNullOrBlank(),
            "TEST_BOT_TOKEN environment variable or system property not provided; skipping live integration tests."
        )
    }

    /**
     * Shared unstarted [DiskordBot] instance for REST-only integration tests, exercising
     * `diskord-bot`'s client factories and underlying `diskord-rest` / `diskord-models` stack.
     */
    val restBot: DiskordBot by lazy {
        buildBot(token!!) {}
    }

    val restClient: RestClient
        get() = restBot.rest

    val globalClient: GlobalClient
        get() = GlobalClient(restBot.rest)

    val userClient: UserClient
        get() = restBot.user()

    val applicationClient: ApplicationClient
        get() = restBot.application("@me")

    val guildClient: GuildClient
        get() = restBot.guild(guildId)

    val channelClient: ChannelClient
        get() = restBot.channel(channelId)

    suspend fun getCommandClient(): CommandClient {
        val app = applicationClient.getCurrentApplication()
        return restBot.commands(app.id)
    }

    fun getWebhookClient(webhookId: String): WebhookClient {
        return restBot.webhook(webhookId)
    }

    /**
     * Builds a dedicated [DiskordBot] configured for live gateway / interaction integration tests.
     */
    fun buildTestBot(configure: BotBuilder.() -> Unit): DiskordBot {
        return buildBot(token!!, configure)
    }
}
