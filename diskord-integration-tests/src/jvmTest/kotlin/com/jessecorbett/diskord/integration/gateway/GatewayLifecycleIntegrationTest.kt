package com.jessecorbett.diskord.integration.gateway

import com.jessecorbett.diskord.api.common.UserStatus
import com.jessecorbett.diskord.api.gateway.EventDispatcher
import com.jessecorbett.diskord.api.gateway.GatewaySession
import com.jessecorbett.diskord.api.gateway.events.Ready
import com.jessecorbett.diskord.api.gateway.model.ActivityType
import com.jessecorbett.diskord.api.gateway.model.GatewayIntents
import com.jessecorbett.diskord.api.gateway.model.UserStatusActivity
import com.jessecorbett.diskord.integration.IntegrationTestConfig
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.BeforeEach
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class GatewayLifecycleIntegrationTest {

    @BeforeEach
    fun setUp() {
        IntegrationTestConfig.ensureConfigured()
    }

    @Test
    fun testGatewayConnectionAndReady() = runBlocking {
        val botGateway = IntegrationTestConfig.globalClient.getBotGateway()
        val botUser = IntegrationTestConfig.userClient.getCurrentUser()

        val gatewayScope = CoroutineScope(Dispatchers.Default)
        val dispatcher = EventDispatcher.build(gatewayScope)

        val readyDeferred = CompletableDeferred<Ready>()
        dispatcher.onReady { ready ->
            readyDeferred.complete(ready)
        }

        val session = GatewaySession(
            token = IntegrationTestConfig.token!!,
            gatewayBotUrl = botGateway,
            intents = GatewayIntents.ALL,
            eventDispatcher = dispatcher
        )

        val sessionJob = gatewayScope.launch {
            session.startSession()
        }

        try {
            // Await Ready event with timeout
            val ready = withTimeout(20.seconds) {
                readyDeferred.await()
            }

            assertNotNull(ready.sessionId, "Gateway should provide a session ID upon Ready")
            assertEquals(botUser.id, ready.user.id, "Ready user ID should match current bot user")
            assertTrue(
                ready.guilds.any { it.id == IntegrationTestConfig.guildId },
                "Ready event guilds should include test guild ${IntegrationTestConfig.guildId}"
            )

            // Send presence update (OpCode 3)
            session.setStatus(
                status = UserStatus.ONLINE,
                activity = UserStatusActivity(name = "Diskord Integration Tests", type = ActivityType.GAME)
            )
        } finally {
            session.closeSession()
            sessionJob.cancel()
            gatewayScope.cancel()
        }
    }
}
