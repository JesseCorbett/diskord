package com.jessecorbett.diskord.api.webhook

import com.jessecorbett.diskord.api.channel.MessageEdit
import com.jessecorbett.diskord.api.common.Message
import com.jessecorbett.diskord.api.common.Webhook
import com.jessecorbett.diskord.internal.client.RestClient
import com.jessecorbett.diskord.util.DiskordInternals
import io.ktor.client.call.*
import io.ktor.client.request.*

/**
 * A REST client for a specific webhook
 *
 * @param webhookId The id of the webhook
 * @param client The REST client implementation
 */
@OptIn(DiskordInternals::class)
public class WebhookClient(public val webhookId: String, client: RestClient) : RestClient by client {

    /**
     * Get this webhook.
     *
     * @return This webhook.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getWebhook(): Webhook = GET("/webhooks/$webhookId").body()

    /**
     * Get this webhook using the secure token.
     *
     * Does not require authentication and does not include the [com.jessecorbett.diskord.api.common.User].
     *
     * @param webhookToken The webhook's secure token.
     *
     * @return This webhook, minus the user.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getWebhook(webhookToken: String): Webhook {
        return GET("/webhooks/$webhookId", "/$webhookToken").body()
    }

    /**
     * Update this webhook.
     *
     * @param webhook The patched webhook.
     *
     * @return The updated webhook.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun update(webhook: PatchWebhook): Webhook {
        return PATCH("/webhooks/$webhookId") { setBody(webhook) }.body()
    }

    /**
     * Update this webhook using the secure token.
     *
     * Does not require authentication and does not include the [com.jessecorbett.diskord.api.common.User].
     *
     * @param webhook The patched webhook.
     *
     * @return The updated webhook, minus the user.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun update(webhook: PatchWebhook, webhookToken: String): Webhook {
        return PATCH("/webhooks/$webhookId", "/$webhookToken") { setBody(webhook) }.body()
    }

    /**
     * Delete this webhook.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun deleteWebhook(): Unit = DELETE("/webhooks/$webhookId").body()

    /**
     * Delete this webhook using the secure token.
     *
     * Does not require authentication.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun deleteWebhook(webhookToken: String) {
        DELETE("/webhooks/$webhookId", "/$webhookToken").body<Unit>()
    }

    /**
     * Execute the webhook.
     *
     * @param webhookToken The webhook's secure token.
     * @param message The post the webhook will make.
     * @param waitForValidation Wait for the message to be posted before the call returns. Defaults to true.
     * @param threadId Optional thread ID to send message to.
     *
     * @return The created message
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun execute(
        webhookToken: String,
        message: CreateWebhookMessage,
        waitForValidation: Boolean = true,
        threadId: String? = null,
        withComponents: Boolean = false
    ): Message {
        val query = buildString {
            append("?wait=").append(waitForValidation)
            if (threadId != null) append("&thread_id=").append(threadId)
            if (withComponents) append("&with_components=true")
        }
        return POST("/webhooks/$webhookId", "/$webhookToken$query") {
            setBody(message)
        }.body()
    }

    /**
     * Get a message previously sent by this webhook.
     *
     * @param webhookToken The webhook's secure token.
     * @param messageId The ID of the message.
     * @param threadId Optional thread ID if the message is in a thread.
     *
     * @return The [Message].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getWebhookMessage(
        webhookToken: String,
        messageId: String,
        threadId: String? = null
    ): Message {
        val query = if (threadId != null) "?thread_id=$threadId" else ""
        return GET("/webhooks/$webhookId", "/$webhookToken/messages/$messageId$query").body()
    }

    /**
     * Edit a message created by this webhook.
     *
     * @param webhookToken The webhook's secure token.
     * @param messageId The message this webhook created to edit.
     * @param messageEdit The message edit.
     * @param threadId Optional thread ID if the message is in a thread.
     *
     * @return The edited message
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateWebhookMessage(
        webhookToken: String,
        messageId: String,
        messageEdit: PatchWebhookMessage,
        threadId: String? = null
    ): Message {
        val query = if (threadId != null) "?thread_id=$threadId" else ""
        return PATCH("/webhooks/$webhookId", "/$webhookToken/messages/$messageId$query") {
            setBody(messageEdit)
        }.body()
    }

    /**
     * Deletes a message created by this webhook.
     *
     * @param webhookToken The webhook's secure token.
     * @param messageId The message this webhook created to delete.
     * @param threadId Optional thread ID if the message is in a thread.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun deleteWebhookMessage(
        webhookToken: String,
        messageId: String,
        threadId: String? = null
    ) {
        val query = if (threadId != null) "?thread_id=$threadId" else ""
        DELETE("/webhooks/$webhookId", "/$webhookToken/messages/$messageId$query").body<Unit>()
    }
}
