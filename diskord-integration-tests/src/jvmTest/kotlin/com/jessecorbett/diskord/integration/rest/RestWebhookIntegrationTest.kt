package com.jessecorbett.diskord.integration.rest

import com.jessecorbett.diskord.api.channel.CreateWebhook
import com.jessecorbett.diskord.api.webhook.CreateWebhookMessage
import com.jessecorbett.diskord.api.webhook.PatchWebhookMessage
import com.jessecorbett.diskord.integration.IntegrationTestConfig
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class RestWebhookIntegrationTest {

    @BeforeEach
    fun setUp() {
        IntegrationTestConfig.ensureConfigured()
    }

    @Test
    fun testWebhookLifecycle() = runTest {
        val runId = Random.nextInt(100000, 999999)
        val channel = IntegrationTestConfig.channelClient

        // 1. Create a webhook in the test channel
        val webhook = channel.createWebhook(CreateWebhook(name = "it-webhook-$runId"))
        assertNotNull(webhook.id)
        assertNotNull(webhook.token, "Webhook created by bot should have a token")
        assertEquals("it-webhook-$runId", webhook.defaultName)

        val webhookClient = IntegrationTestConfig.getWebhookClient(webhook.id)
        var messageId: String? = null

        try {
            // 2. Verify webhook exists in channel webhooks list
            val webhooks = channel.getWebhooks()
            assertTrue(webhooks.any { it.id == webhook.id }, "Created webhook should be listed in channel webhooks")

            // 3. Execute webhook to post a message
            val postContent = "Message sent via webhook #$runId"
            val postedMessage = webhookClient.execute(
                webhookToken = webhook.token!!,
                message = CreateWebhookMessage(content = postContent),
                waitForValidation = true
            )!!
            messageId = postedMessage.id
            assertEquals(postContent, postedMessage.content)

            // 4. Edit webhook message
            val editedContent = "Edited webhook message #$runId"
            val editedMessage = webhookClient.updateWebhookMessage(
                webhookToken = webhook.token!!,
                messageId = messageId,
                messageEdit = PatchWebhookMessage(content = editedContent)
            )
            assertEquals(editedContent, editedMessage.content)

            // 5. Delete webhook message
            webhookClient.deleteWebhookMessage(webhookToken = webhook.token!!, messageId = messageId)
            messageId = null
        } finally {
            // Clean up message if not deleted
            if (messageId != null && webhook.token != null) {
                try {
                    webhookClient.deleteWebhookMessage(webhook.token!!, messageId)
                } catch (e: Exception) {
                    // Ignore cleanup error
                }
            }
            // Clean up webhook
            try {
                webhookClient.deleteWebhook()
            } catch (e: Exception) {
                // Ignore cleanup error
            }
        }
    }
}
