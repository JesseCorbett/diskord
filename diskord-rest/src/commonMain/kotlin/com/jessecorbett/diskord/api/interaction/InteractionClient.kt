package com.jessecorbett.diskord.api.interaction

import com.jessecorbett.diskord.api.common.FileData
import com.jessecorbett.diskord.api.common.Message
import com.jessecorbett.diskord.api.interaction.callback.InteractionCallbackResponse
import com.jessecorbett.diskord.api.interaction.callback.InteractionResponse
import com.jessecorbett.diskord.api.webhook.CreateWebhookMessage
import com.jessecorbett.diskord.api.webhook.PatchWebhookMessage
import com.jessecorbett.diskord.internal.client.RestClient
import com.jessecorbett.diskord.util.DiskordInternals
import com.jessecorbett.diskord.util.omitNullsJson
import io.ktor.client.call.*
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.setBody
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders

@OptIn(DiskordInternals::class)
public class InteractionClient(
    public val applicationId: String,
    public val interactionToken: String,
    client: RestClient
) : RestClient by client {

    private fun buildQuery(threadId: String? = null, withComponents: Boolean = false): String {
        val params = buildList {
            if (threadId != null) add("thread_id=$threadId")
            if (withComponents) add("with_components=true")
        }
        return if (params.isEmpty()) "" else "?${params.joinToString("&")}"
    }

    private fun buildMultipartBody(payloadJson: String, files: List<FileData>): MultiPartFormDataContent {
        return MultiPartFormDataContent(formData {
            append("payload_json", payloadJson, Headers.build {
                append(HttpHeaders.ContentType, "application/json")
            })
            files.forEachIndexed { index, file ->
                append("files[$index]", file.readBytesReplayable(), Headers.build {
                    file.contentType?.let { append(HttpHeaders.ContentType, it) }
                    append(
                        HttpHeaders.ContentDisposition,
                        """form-data; name="files[$index]"; filename="${file.filename}""""
                    )
                })
            }
        })
    }

    /**
     * Create a response to an Interaction.
     *
     * @param interactionId The interaction ID.
     * @param interactionResponse The interaction response payload.
     */
    public suspend fun createInteractionResponse(
        interactionId: String,
        interactionResponse: InteractionResponse
    ) {
        POST(
            majorPath = "/interactions",
            minorPath = "/$interactionId/$interactionToken/callback",
            rateKey = "/interactions/callback",
            omitNulls = true
        ) {
            setBody(interactionResponse)
        }.body<Unit>()
    }

    /**
     * Create a response to an Interaction, optionally returning the callback response.
     *
     * @param interactionId The interaction ID.
     * @param interactionResponse The interaction response payload.
     * @param withResponse Whether to include an interaction callback object as the response.
     * @return The [InteractionCallbackResponse] if [withResponse] is true, null otherwise.
     */
    public suspend fun createInteractionResponse(
        interactionId: String,
        interactionResponse: InteractionResponse,
        withResponse: Boolean
    ): InteractionCallbackResponse? {
        if (!withResponse) {
            createInteractionResponse(interactionId, interactionResponse)
            return null
        }
        return POST(
            majorPath = "/interactions",
            minorPath = "/$interactionId/$interactionToken/callback?with_response=true",
            rateKey = "/interactions/callback",
            omitNulls = true
        ) {
            setBody(interactionResponse)
        }.body()
    }

    /**
     * Create a response to an Interaction with file attachments using `multipart/form-data`.
     *
     * @param interactionId The interaction ID.
     * @param interactionResponse The interaction response payload.
     * @param files The files to attach.
     * @param withResponse Whether to include an interaction callback object as the response.
     * @return The [InteractionCallbackResponse] if [withResponse] is true, null otherwise.
     */
    public suspend fun createInteractionResponse(
        interactionId: String,
        interactionResponse: InteractionResponse,
        files: List<FileData>,
        withResponse: Boolean = false
    ): InteractionCallbackResponse? {
        val query = if (withResponse) "?with_response=true" else ""
        val payloadJson = omitNullsJson.encodeToString(InteractionResponse.serializer(), interactionResponse)
        val response = POST(
            majorPath = "/interactions",
            minorPath = "/$interactionId/$interactionToken/callback$query",
            rateKey = "/interactions/callback"
        ) {
            setBody(buildMultipartBody(payloadJson, files))
        }
        return if (withResponse) response.body() else {
            response.body<Unit>()
            null
        }
    }

    /**
     * Create a response to an Interaction with a single file attachment.
     */
    public suspend fun createInteractionResponse(
        interactionId: String,
        interactionResponse: InteractionResponse,
        file: FileData,
        withResponse: Boolean = false
    ): InteractionCallbackResponse? = createInteractionResponse(interactionId, interactionResponse, listOf(file), withResponse)

    /**
     * Returns the initial Interaction response.
     *
     * @param threadId Optional thread ID if the message is in a thread.
     * @return The original [Message].
     */
    public suspend fun getOriginalInteractionResponse(threadId: String? = null): Message {
        val query = buildQuery(threadId = threadId)
        return GET(
            majorPath = "/webhooks/$applicationId",
            minorPath = "/$interactionToken/messages/@original$query",
            rateKey = "/webhooks/$applicationId/messages"
        ).body()
    }

    /**
     * Edits the initial Interaction response.
     *
     * @param message The edited message payload.
     * @param threadId Optional thread ID if the message is in a thread.
     * @param withComponents Whether to respect the `components` field for non-application-owned webhooks.
     * @return The updated [Message].
     */
    public suspend fun updateOriginalInteractionResponse(
        message: PatchWebhookMessage,
        threadId: String? = null,
        withComponents: Boolean = false
    ): Message {
        val query = buildQuery(threadId = threadId, withComponents = withComponents)
        return PATCH(
            majorPath = "/webhooks/$applicationId",
            minorPath = "/$interactionToken/messages/@original$query",
            rateKey = "/webhooks/$applicationId/messages",
            omitNulls = true
        ) {
            setBody(message)
        }.body()
    }

    /**
     * Edits the initial Interaction response with file attachments using `multipart/form-data`.
     */
    public suspend fun updateOriginalInteractionResponse(
        message: PatchWebhookMessage,
        files: List<FileData>,
        threadId: String? = null,
        withComponents: Boolean = false
    ): Message {
        val query = buildQuery(threadId = threadId, withComponents = withComponents)
        val payloadJson = omitNullsJson.encodeToString(PatchWebhookMessage.serializer(), message)
        return PATCH(
            majorPath = "/webhooks/$applicationId",
            minorPath = "/$interactionToken/messages/@original$query",
            rateKey = "/webhooks/$applicationId/messages"
        ) {
            setBody(buildMultipartBody(payloadJson, files))
        }.body()
    }

    /**
     * Edits the initial Interaction response with a single file attachment.
     */
    public suspend fun updateOriginalInteractionResponse(
        message: PatchWebhookMessage,
        file: FileData,
        threadId: String? = null,
        withComponents: Boolean = false
    ): Message = updateOriginalInteractionResponse(message, listOf(file), threadId, withComponents)

    /**
     * Deletes the initial Interaction response.
     *
     * @param threadId Optional thread ID if the message is in a thread.
     */
    public suspend fun deleteOriginalInteractionResponse(threadId: String? = null) {
        val query = buildQuery(threadId = threadId)
        DELETE(
            majorPath = "/webhooks/$applicationId",
            minorPath = "/$interactionToken/messages/@original$query",
            rateKey = "/webhooks/$applicationId/messages"
        ).body<Unit>()
    }

    /**
     * Creates a followup message for an Interaction.
     *
     * @param message The followup message payload.
     * @return The created [Message].
     */
    public suspend fun createFollowupMessage(
        message: CreateWebhookMessage,
        threadId: String? = null,
        withComponents: Boolean = false
    ): Message {
        val query = buildQuery(threadId = threadId, withComponents = withComponents)
        return POST(
            majorPath = "/webhooks/$applicationId",
            minorPath = "/$interactionToken$query",
            rateKey = "/webhooks/$applicationId",
            omitNulls = true
        ) {
            setBody(message)
        }.body()
    }

    /**
     * Creates a followup message for an Interaction with file attachments using `multipart/form-data`.
     */
    public suspend fun createFollowupMessage(
        message: CreateWebhookMessage,
        files: List<FileData>,
        threadId: String? = null,
        withComponents: Boolean = false
    ): Message {
        val query = buildQuery(threadId = threadId, withComponents = withComponents)
        val payloadJson = omitNullsJson.encodeToString(CreateWebhookMessage.serializer(), message)
        return POST(
            majorPath = "/webhooks/$applicationId",
            minorPath = "/$interactionToken$query",
            rateKey = "/webhooks/$applicationId"
        ) {
            setBody(buildMultipartBody(payloadJson, files))
        }.body()
    }

    /**
     * Creates a followup message for an Interaction with a single file attachment.
     */
    public suspend fun createFollowupMessage(
        message: CreateWebhookMessage,
        file: FileData,
        threadId: String? = null,
        withComponents: Boolean = false
    ): Message = createFollowupMessage(message, listOf(file), threadId, withComponents)

    /**
     * Returns a followup message for an Interaction.
     *
     * @param messageId The ID of the followup message.
     * @param threadId Optional thread ID if the message is in a thread.
     * @return The followup [Message].
     */
    public suspend fun getFollowupMessage(messageId: String, threadId: String? = null): Message {
        val query = buildQuery(threadId = threadId)
        return GET(
            majorPath = "/webhooks/$applicationId",
            minorPath = "/$interactionToken/messages/$messageId$query",
            rateKey = "/webhooks/$applicationId/messages"
        ).body()
    }

    /**
     * Edits a followup message for an Interaction.
     *
     * @param messageId The ID of the followup message.
     * @param message The edited message payload.
     * @param threadId Optional thread ID if the message is in a thread.
     * @param withComponents Whether to respect the `components` field for non-application-owned webhooks.
     * @return The updated [Message].
     */
    public suspend fun updateFollowupMessage(
        messageId: String,
        message: PatchWebhookMessage,
        threadId: String? = null,
        withComponents: Boolean = false
    ): Message {
        val query = buildQuery(threadId = threadId, withComponents = withComponents)
        return PATCH(
            majorPath = "/webhooks/$applicationId",
            minorPath = "/$interactionToken/messages/$messageId$query",
            rateKey = "/webhooks/$applicationId/messages",
            omitNulls = true
        ) {
            setBody(message)
        }.body()
    }

    /**
     * Edits a followup message for an Interaction with file attachments using `multipart/form-data`.
     */
    public suspend fun updateFollowupMessage(
        messageId: String,
        message: PatchWebhookMessage,
        files: List<FileData>,
        threadId: String? = null,
        withComponents: Boolean = false
    ): Message {
        val query = buildQuery(threadId = threadId, withComponents = withComponents)
        val payloadJson = omitNullsJson.encodeToString(PatchWebhookMessage.serializer(), message)
        return PATCH(
            majorPath = "/webhooks/$applicationId",
            minorPath = "/$interactionToken/messages/$messageId$query",
            rateKey = "/webhooks/$applicationId/messages"
        ) {
            setBody(buildMultipartBody(payloadJson, files))
        }.body()
    }

    /**
     * Edits a followup message for an Interaction with a single file attachment.
     */
    public suspend fun updateFollowupMessage(
        messageId: String,
        message: PatchWebhookMessage,
        file: FileData,
        threadId: String? = null,
        withComponents: Boolean = false
    ): Message = updateFollowupMessage(messageId, message, listOf(file), threadId, withComponents)

    /**
     * Deletes a followup message for an Interaction.
     *
     * @param messageId The ID of the followup message.
     * @param threadId Optional thread ID if the message is in a thread.
     */
    public suspend fun deleteFollowupMessage(messageId: String, threadId: String? = null) {
        val query = buildQuery(threadId = threadId)
        DELETE(
            majorPath = "/webhooks/$applicationId",
            minorPath = "/$interactionToken/messages/$messageId$query",
            rateKey = "/webhooks/$applicationId/messages"
        ).body<Unit>()
    }
}
