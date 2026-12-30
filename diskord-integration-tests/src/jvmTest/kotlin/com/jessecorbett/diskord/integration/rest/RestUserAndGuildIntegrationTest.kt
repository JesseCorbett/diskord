package com.jessecorbett.diskord.integration.rest

import com.jessecorbett.diskord.integration.IntegrationTestConfig
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class RestUserAndGuildIntegrationTest {

    @BeforeEach
    fun setUp() {
        IntegrationTestConfig.ensureConfigured()
    }

    @Test
    fun testBotGateway() = runTest {
        val botGateway = IntegrationTestConfig.globalClient.getBotGateway()
        assertNotNull(botGateway.url)
        assertTrue(botGateway.url.startsWith("wss://"), "Gateway URL should use secure WebSockets")
        assertTrue(botGateway.shards >= 1, "Gateway should recommend at least 1 shard")
        assertNotNull(botGateway.sessionStartLimit)
    }

    @Test
    fun testCurrentUser() = runTest {
        val currentUser = IntegrationTestConfig.userClient.getCurrentUser()
        assertNotNull(currentUser.id)
        assertEquals(true, currentUser.isBot, "Test user must be a bot account")
        assertTrue(currentUser.username.isNotBlank(), "Username should not be blank")

        val fetchedUser = IntegrationTestConfig.userClient.getUser(currentUser.id)
        assertEquals(currentUser.id, fetchedUser.id)
        assertEquals(currentUser.username, fetchedUser.username)

        val currentApp = IntegrationTestConfig.applicationClient.getCurrentApplication()
        assertTrue(currentApp.id.isNotBlank(), "Application ID should not be blank")
    }

    @Test
    fun testCurrentUserGuildsAndMember() = runTest {
        val guilds = IntegrationTestConfig.userClient.getCurrentUserGuilds(limit = 100)
        val testGuildId = IntegrationTestConfig.guildId
        assertTrue(guilds.any { it.id == testGuildId }, "Bot should be a member of test guild $testGuildId")

        val currentUserId = IntegrationTestConfig.userClient.getCurrentUser().id
        val member = IntegrationTestConfig.guildClient.getMember(currentUserId)
        assertNotNull(member.user)
        assertEquals(currentUserId, member.user?.id)
    }

    @Test
    fun testGuildQueries() = runTest {
        val guild = IntegrationTestConfig.guildClient.getGuild()
        assertEquals(IntegrationTestConfig.guildId, guild.id)
        assertTrue(guild.name.isNotBlank(), "Guild name should not be blank")

        val channels = IntegrationTestConfig.guildClient.getChannels()
        assertTrue(
            channels.any { it.id == IntegrationTestConfig.channelId },
            "Integration test channel ${IntegrationTestConfig.channelId} must exist in guild"
        )

        val roles = IntegrationTestConfig.guildClient.getRoles()
        assertTrue(roles.isNotEmpty(), "Guild should have at least @everyone role")

        val threads = IntegrationTestConfig.guildClient.getActiveThreads()
        assertNotNull(threads.threads)
        assertNotNull(threads.members)
    }
}
