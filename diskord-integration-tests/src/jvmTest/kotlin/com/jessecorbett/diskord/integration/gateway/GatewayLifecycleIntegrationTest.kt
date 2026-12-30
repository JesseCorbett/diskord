package com.jessecorbett.diskord.integration.gateway

import com.jessecorbett.diskord.api.common.UserStatus
import com.jessecorbett.diskord.api.gateway.events.Ready
import com.jessecorbett.diskord.api.gateway.model.ActivityType
import com.jessecorbett.diskord.api.gateway.model.UserStatusActivity
import com.jessecorbett.diskord.integration.IntegrationTestConfig
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.BeforeEach
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class GatewayLifecycleIntegrationTest {

    @BeforeEach
    fun setUp() {
        IntegrationTestConfig.ensureConfigured()
    }

    @Test
    fun testBotGatewayConnectionInitReadyAndStatus() = runBlocking {
        val botUser = IntegrationTestConfig.userClient.getCurrentUser()
        val initDeferred = CompletableDeferred<Ready>()
        val readyDeferred = CompletableDeferred<Ready>()

        val bot = IntegrationTestConfig.buildTestBot {
            events {
                on(init) { initDeferred.complete(it) }
                on(ready) { readyDeferred.complete(it) }
            }
        }

        try {
            bot.start()

            val initReady = withTimeout(20.seconds) { initDeferred.await() }
            val ready = withTimeout(20.seconds) { readyDeferred.await() }

            assertTrue(bot.isRunning, "Bot should report running after Ready")
            assertNotNull(ready.sessionId, "Gateway should provide a session ID upon Ready")
            assertEquals(initReady.sessionId, ready.sessionId, "init and ready should observe the same initial Ready")
            assertEquals(botUser.id, ready.user.id, "Ready user ID should match current bot user")
            assertTrue(
                ready.guilds.any { it.id == IntegrationTestConfig.guildId },
                "Ready event guilds should include test guild ${IntegrationTestConfig.guildId}"
            )

            // Send presence update (OpCode 3) via high-level DiskordBot API
            bot.setStatus(
                status = UserStatus.ONLINE,
                activity = UserStatusActivity(name = "Diskord Integration Tests", type = ActivityType.GAME)
            )
        } finally {
            bot.stop()
        }

        assertFalse(bot.isRunning, "Bot should no longer report running after stop()")
    }
}
