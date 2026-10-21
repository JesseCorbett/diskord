package com.jessecorbett.diskord.integration

import com.jessecorbett.diskord.api.channel.ChannelClient
import com.jessecorbett.diskord.api.global.GlobalClient
import com.jessecorbett.diskord.api.guild.GuildClient
import com.jessecorbett.diskord.api.interaction.CommandClient
import com.jessecorbett.diskord.api.user.UserClient
import com.jessecorbett.diskord.api.webhook.WebhookClient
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

    val restClient: RestClient by lazy {
        RestClient.default(token!!)
    }

    val globalClient: GlobalClient
        get() = GlobalClient(restClient)

    val userClient: UserClient
        get() = UserClient("@me", restClient)

    val guildClient: GuildClient
        get() = GuildClient(guildId, restClient)

    val channelClient: ChannelClient
        get() = ChannelClient(channelId, restClient)

    suspend fun getCommandClient(): CommandClient {
        val botUser = userClient.getCurrentUser()
        return CommandClient(botUser.id, restClient)
    }

    fun getWebhookClient(webhookId: String): WebhookClient {
        return WebhookClient(webhookId, restClient)
    }
}
