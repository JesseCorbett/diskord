package com.jessecorbett.diskord.api.stage

import com.jessecorbett.diskord.internal.client.RestClient
import com.jessecorbett.diskord.util.DiskordInternals
import io.ktor.client.call.body
import io.ktor.client.request.header
import io.ktor.client.request.setBody
import io.ktor.http.encodeURLParameter

@OptIn(DiskordInternals::class)
public class StageInstanceClient(client: RestClient) : RestClient by client {

    /**
     * Creates a new Stage instance associated to a Stage channel.
     *
     * @param stageInstance The stage instance definition.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The created [StageInstance].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun createStageInstance(
        stageInstance: CreateStageInstance,
        reason: String? = null
    ): StageInstance =
        POST("/stage-instances", omitNulls = true) {
            if (reason != null) header("X-Audit-Log-Reason", reason.encodeURLParameter(spaceToPlus = false))
            setBody(stageInstance)
        }.body()

    /**
     * Gets the stage instance associated to the Stage channel if one exists.
     *
     * @param channelId The channel ID.
     *
     * @return The [StageInstance].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getStageInstance(channelId: String): StageInstance =
        GET("/stage-instances/$channelId").body()

    /**
     * Updates fields of an existing Stage instance.
     *
     * @param channelId The channel ID.
     * @param stageInstance The updated stage instance definition.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The updated [StageInstance].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateStageInstance(
        channelId: String,
        stageInstance: PatchStageInstance,
        reason: String? = null
    ): StageInstance =
        PATCH("/stage-instances/$channelId", omitNulls = true) {
            if (reason != null) header("X-Audit-Log-Reason", reason.encodeURLParameter(spaceToPlus = false))
            setBody(stageInstance)
        }.body()

    /**
     * Deletes the Stage instance associated to the Stage channel.
     *
     * @param channelId The channel ID.
     * @param reason The 1-512 character audit log reason.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun deleteStageInstance(channelId: String, reason: String? = null) {
        DELETE("/stage-instances/$channelId") {
            if (reason != null) header("X-Audit-Log-Reason", reason.encodeURLParameter(spaceToPlus = false))
        }.body<Unit>()
    }
}
