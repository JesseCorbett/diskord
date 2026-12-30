package com.jessecorbett.diskord.api.webhook

import com.jessecorbett.diskord.api.common.FileData
import com.jessecorbett.diskord.api.common.Message
import com.jessecorbett.diskord.api.common.Webhook
import com.jessecorbett.diskord.internal.client.RestClient
import com.jessecorbett.diskord.util.DiskordInternals
import com.jessecorbett.diskord.util.omitNullsJson
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.encodeURLParameter
import kotlinx.serialization.json.JsonElement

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
        return GET("/webhooks/$webhookId", "/$webhookToken", rateKey = "/webhooks/$webhookId/token").body()
    }

    /**
     * Update this webhook, optionally using its secure token.
     *
     * When [webhookToken] is provided, authentication is not required, `channel_id` is not accepted,
     * and the returned [Webhook] omits the [com.jessecorbett.diskord.api.common.User].
     *
     * @param webhook The patched webhook.
     * @param webhookToken Optional secure token of the webhook.
     * @param reason The 1-512 character audit log reason (only applied when [webhookToken] is null).
     *
     * @return The updated webhook.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun update(
        webhook: PatchWebhook,
        webhookToken: String? = null,
        reason: String? = null
    ): Webhook {
        return if (webhookToken != null) {
            PATCH("/webhooks/$webhookId", "/$webhookToken", rateKey = "/webhooks/$webhookId/token", omitNulls = true) { setBody(webhook) }.body()
        } else {
            PATCH("/webhooks/$webhookId", omitNulls = true) {
                if (reason != null) header("X-Audit-Log-Reason", reason.encodeURLParameter(spaceToPlus = false))
                setBody(webhook)
            }.body()
        }
    }

    /**
     * Delete this webhook, optionally using its secure token.
     *
     * @param webhookToken Optional secure token of the webhook (does not require authentication when provided).
     * @param reason The 1-512 character audit log reason (only applied when [webhookToken] is null).
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun deleteWebhook(webhookToken: String? = null, reason: String? = null) {
        if (webhookToken != null) {
            DELETE("/webhooks/$webhookId", "/$webhookToken", rateKey = "/webhooks/$webhookId/token").body<Unit>()
        } else {
            DELETE("/webhooks/$webhookId") {
                if (reason != null) header("X-Audit-Log-Reason", reason.encodeURLParameter(spaceToPlus = false))
            }.body<Unit>()
        }
    }

    /**
     * Execute the webhook.
     *
     * @param webhookToken The webhook's secure token.
     * @param message The post the webhook will make.
     * @param waitForValidation Wait for the message to be posted before the call returns. Defaults to true.
     * @param threadId Optional thread ID to send message to.
     * @param withComponents Whether to respect the `components` field for non-owned webhooks.
     *
     * @return The created [Message] when `waitForValidation` is true, or `null` when Discord returns `204 No Content`.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun execute(
        webhookToken: String,
        message: CreateWebhookMessage,
        waitForValidation: Boolean = true,
        threadId: String? = null,
        withComponents: Boolean = false
    ): Message? {
        val query = buildExecuteQuery(waitForValidation, threadId, withComponents)
        val response = POST("/webhooks/$webhookId", "/$webhookToken$query", rateKey = "/webhooks/$webhookId/execute", omitNulls = true) {
            setBody(message)
        }
        return if (response.status == HttpStatusCode.NoContent) null else response.body()
    }

    /**
     * Execute the webhook with a single file attachment.
     */
    public suspend fun execute(
        webhookToken: String,
        message: CreateWebhookMessage,
        attachment: FileData,
        waitForValidation: Boolean = true,
        threadId: String? = null,
        withComponents: Boolean = false
    ): Message? = execute(webhookToken, message, listOf(attachment), waitForValidation, threadId, withComponents)

    /**
     * Execute the webhook with file attachments using `multipart/form-data`.
     */
    public suspend fun execute(
        webhookToken: String,
        message: CreateWebhookMessage,
        attachments: List<FileData>,
        waitForValidation: Boolean = true,
        threadId: String? = null,
        withComponents: Boolean = false
    ): Message? {
        val query = buildExecuteQuery(waitForValidation, threadId, withComponents)
        val response = POST("/webhooks/$webhookId", "/$webhookToken$query", rateKey = "/webhooks/$webhookId/execute") {
            setBody(MultiPartFormDataContent(formData {
                append("payload_json", omitNullsJson.encodeToString(CreateWebhookMessage.serializer(), message), Headers.build {
                    append(HttpHeaders.ContentType, "application/json")
                })
                attachments.forEachIndexed { index, attachment ->
                    append("files[$index]", attachment.readBytesReplayable(), Headers.build {
                        attachment.contentType?.let { append(HttpHeaders.ContentType, it) }
                        append(
                            HttpHeaders.ContentDisposition,
                            """form-data; name="files[$index]"; filename="${attachment.filename}""""
                        )
                    })
                }
            }))
        }
        return if (response.status == HttpStatusCode.NoContent) null else response.body()
    }

    /**
     * Execute a Slack-compatible webhook.
     *
     * @param webhookToken The webhook's secure token.
     * @param payload Slack-formatted JSON payload.
     * @param wait Wait for server confirmation before responding (defaults to true).
     * @param threadId Optional thread ID to send the message in.
     * @return Response text, or `null` on `204 No Content`.
     */
    public suspend fun executeSlack(
        webhookToken: String,
        payload: JsonElement,
        wait: Boolean = true,
        threadId: String? = null
    ): String? {
        val query = buildString {
            append("?wait=").append(wait)
            if (threadId != null) append("&thread_id=").append(threadId)
        }
        val response = POST("/webhooks/$webhookId", "/$webhookToken/slack$query", rateKey = "/webhooks/$webhookId/slack") {
            setBody(payload)
        }
        return if (response.status == HttpStatusCode.NoContent) null else response.bodyAsText()
    }

    /**
     * Execute a GitHub-compatible webhook.
     *
     * @param webhookToken The webhook's secure token.
     * @param payload GitHub-formatted JSON payload.
     * @param wait Wait for server confirmation before responding (defaults to true).
     * @param threadId Optional thread ID to send the message in.
     * @return Response text, or `null` on `204 No Content`.
     */
    public suspend fun executeGithub(
        webhookToken: String,
        payload: JsonElement,
        wait: Boolean = true,
        threadId: String? = null
    ): String? {
        val query = buildString {
            append("?wait=").append(wait)
            if (threadId != null) append("&thread_id=").append(threadId)
        }
        val response = POST("/webhooks/$webhookId", "/$webhookToken/github$query", rateKey = "/webhooks/$webhookId/github") {
            setBody(payload)
        }
        return if (response.status == HttpStatusCode.NoContent) null else response.bodyAsText()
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
        return GET("/webhooks/$webhookId", "/$webhookToken/messages/$messageId$query", rateKey = "/webhooks/$webhookId/messages").body()
    }

    /**
     * Edit a message created by this webhook.
     *
     * @param webhookToken The webhook's secure token.
     * @param messageId The message this webhook created to edit.
     * @param messageEdit The message edit.
     * @param threadId Optional thread ID if the message is in a thread.
     * @param withComponents Whether to respect the `components` field for non-owned webhooks.
     *
     * @return The edited message
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateWebhookMessage(
        webhookToken: String,
        messageId: String,
        messageEdit: PatchWebhookMessage,
        threadId: String? = null,
        withComponents: Boolean = false
    ): Message {
        val query = buildEditQuery(threadId, withComponents)
        return PATCH("/webhooks/$webhookId", "/$webhookToken/messages/$messageId$query", rateKey = "/webhooks/$webhookId/messages", omitNulls = true) {
            setBody(messageEdit)
        }.body()
    }

    /**
     * Edit a message created by this webhook with a single new file attachment.
     */
    public suspend fun updateWebhookMessage(
        webhookToken: String,
        messageId: String,
        messageEdit: PatchWebhookMessage,
        attachment: FileData,
        threadId: String? = null,
        withComponents: Boolean = false
    ): Message = updateWebhookMessage(webhookToken, messageId, messageEdit, listOf(attachment), threadId, withComponents)

    /**
     * Edit a message created by this webhook with new file attachments using `multipart/form-data`.
     */
    public suspend fun updateWebhookMessage(
        webhookToken: String,
        messageId: String,
        messageEdit: PatchWebhookMessage,
        attachments: List<FileData>,
        threadId: String? = null,
        withComponents: Boolean = false
    ): Message {
        val query = buildEditQuery(threadId, withComponents)
        return PATCH("/webhooks/$webhookId", "/$webhookToken/messages/$messageId$query", rateKey = "/webhooks/$webhookId/messages") {
            setBody(MultiPartFormDataContent(formData {
                append("payload_json", omitNullsJson.encodeToString(PatchWebhookMessage.serializer(), messageEdit), Headers.build {
                    append(HttpHeaders.ContentType, "application/json")
                })
                attachments.forEachIndexed { index, attachment ->
                    append("files[$index]", attachment.readBytesReplayable(), Headers.build {
                        attachment.contentType?.let { append(HttpHeaders.ContentType, it) }
                        append(
                            HttpHeaders.ContentDisposition,
                            """form-data; name="files[$index]"; filename="${attachment.filename}""""
                        )
                    })
                }
            }))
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
        DELETE("/webhooks/$webhookId", "/$webhookToken/messages/$messageId$query", rateKey = "/webhooks/$webhookId/messages").body<Unit>()
    }

    private fun buildExecuteQuery(waitForValidation: Boolean, threadId: String?, withComponents: Boolean): String =
        buildString {
            append("?wait=").append(waitForValidation)
            if (threadId != null) append("&thread_id=").append(threadId)
            if (withComponents) append("&with_components=true")
        }

    private fun buildEditQuery(threadId: String?, withComponents: Boolean): String {
        val params = mutableListOf<String>()
        if (threadId != null) params += "thread_id=$threadId"
        if (withComponents) params += "with_components=true"
        return if (params.isNotEmpty()) "?" + params.joinToString("&") else ""
    }
}
