package com.jessecorbett.diskord.api.application

import com.jessecorbett.diskord.api.common.ActivityInstance
import com.jessecorbett.diskord.api.common.Application
import com.jessecorbett.diskord.api.common.ApplicationEmojis
import com.jessecorbett.diskord.api.common.ApplicationRoleConnectionMetadata
import com.jessecorbett.diskord.api.common.Emoji
import com.jessecorbett.diskord.api.common.PatchApplication
import com.jessecorbett.diskord.api.guild.CreateEmoji
import com.jessecorbett.diskord.api.guild.PatchEmoji
import com.jessecorbett.diskord.internal.client.RestClient
import com.jessecorbett.diskord.util.DiskordInternals
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.http.encodeURLQueryComponent

/**
 * A REST client for Discord Application endpoints.
 *
 * @param applicationId The ID of the application (defaults to "@me").
 * @param client The underlying REST client implementation.
 */
@OptIn(DiskordInternals::class)
public class ApplicationClient(
    public val applicationId: String = "@me",
    client: RestClient
) : RestClient by client {

    /**
     * Get the application object associated with the requesting bot user.
     *
     * @return The [Application].
     */
    public suspend fun getCurrentApplication(): Application = GET("/applications/@me").body()

    /**
     * Get the bot's application object via the OAuth2 endpoint.
     *
     * @return The [Application].
     */
    public suspend fun getCurrentBotApplicationInformation(): Application =
        GET("/oauth2/applications/@me").body()

    /**
     * Get info about the current OAuth2 authorization (requires Bearer token).
     *
     * @return The [AuthorizationInformation].
     */
    public suspend fun getCurrentAuthorizationInformation(): AuthorizationInformation =
        GET("/oauth2/@me").body()

    /**
     * Edit properties of the application associated with the requesting bot user.
     *
     * @param patch The application properties to update.
     * @return The updated [Application].
     */
    public suspend fun editCurrentApplication(patch: PatchApplication): Application =
        PATCH("/applications/@me", omitNulls = true) { setBody(patch) }.body()

    /**
     * Get an activity instance for this application.
     *
     * @param instanceId The instance ID of the activity.
     * @return The [ActivityInstance].
     */
    public suspend fun getActivityInstance(instanceId: String): ActivityInstance =
        GET("/applications/$applicationId/activity-instances/$instanceId").body()

    /**
     * Get the role connection metadata records for this application.
     *
     * @return List of [ApplicationRoleConnectionMetadata].
     */
    public suspend fun getRoleConnectionMetadata(): List<ApplicationRoleConnectionMetadata> =
        GET("/applications/$applicationId/role-connections/metadata").body()

    /**
     * Update the role connection metadata records for this application.
     *
     * @param metadata The list of role connection metadata records.
     * @return The updated list of [ApplicationRoleConnectionMetadata].
     */
    public suspend fun updateRoleConnectionMetadata(
        metadata: List<ApplicationRoleConnectionMetadata>
    ): List<ApplicationRoleConnectionMetadata> =
        PUT("/applications/$applicationId/role-connections/metadata", omitNulls = true) { setBody(metadata) }.body()

    /**
     * Get all emojis for this application.
     *
     * @return List of [Emoji].
     */
    public suspend fun getEmojis(): List<Emoji> =
        GET("/applications/$applicationId/emojis").body<ApplicationEmojis>().items

    /**
     * Get a specific emoji for this application.
     *
     * @param emojiId The ID of the emoji.
     * @return The [Emoji].
     */
    public suspend fun getEmoji(emojiId: String): Emoji =
        GET("/applications/$applicationId/emojis/$emojiId").body()

    /**
     * Create an emoji for this application.
     *
     * @param emoji The application emoji creation parameters.
     * @return The created [Emoji].
     */
    public suspend fun createEmoji(emoji: CreateApplicationEmoji): Emoji =
        POST("/applications/$applicationId/emojis") { setBody(emoji) }.body()

    /**
     * Create an emoji for this application.
     *
     * @param emoji The emoji creation parameters (roles are ignored for application emojis).
     * @return The created [Emoji].
     */
    @Deprecated(
        "Use CreateApplicationEmoji instead; application emojis do not support roles.",
        ReplaceWith("createEmoji(CreateApplicationEmoji(emoji.name, emoji.base64imageData))")
    )
    public suspend fun createEmoji(emoji: CreateEmoji): Emoji =
        createEmoji(CreateApplicationEmoji(emoji.name, emoji.base64imageData))

    /**
     * Update an emoji for this application.
     *
     * @param emojiId The ID of the emoji to update.
     * @param emoji The application emoji updates.
     * @return The updated [Emoji].
     */
    public suspend fun updateEmoji(emojiId: String, emoji: PatchApplicationEmoji): Emoji =
        PATCH("/applications/$applicationId/emojis/$emojiId") { setBody(emoji) }.body()

    /**
     * Update an emoji for this application.
     *
     * @param emojiId The ID of the emoji to update.
     * @param emoji The emoji updates (roles are ignored for application emojis).
     * @return The updated [Emoji].
     */
    @Deprecated(
        "Use PatchApplicationEmoji instead; application emojis only support updating name.",
        ReplaceWith("updateEmoji(emojiId, PatchApplicationEmoji(requireNotNull(emoji.name)))")
    )
    public suspend fun updateEmoji(emojiId: String, emoji: PatchEmoji): Emoji =
        updateEmoji(emojiId, PatchApplicationEmoji(requireNotNull(emoji.name) { "Application emoji name is required" }))

    /**
     * Delete an emoji for this application.
     *
     * @param emojiId The ID of the emoji to delete.
     */
    public suspend fun deleteEmoji(emojiId: String) {
        DELETE("/applications/$applicationId/emojis/$emojiId").body<Unit>()
    }

    /**
     * Updates the profile data on the user's matching Application Identity record.
     *
     * @param userId The Discord user ID.
     * @param providerIssuedUserId The user's ID in your system.
     * @param profile The profile data to update.
     */
    public suspend fun updateApplicationIdentityProfile(
        userId: String,
        providerIssuedUserId: String,
        profile: UpdateApplicationIdentityProfile
    ) {
        PATCH("/applications/$applicationId/users/$userId/identities/$providerIssuedUserId/profile", omitNulls = true) {
            setBody(profile)
        }.body<Unit>()
    }

    /**
     * Returns the Application Identity Profile object stored on the matching Application Identity.
     *
     * @param userId The Discord user ID.
     * @param providerIssuedUserId The user's ID in your system.
     * @return The [ApplicationIdentityProfile].
     */
    public suspend fun getApplicationIdentityProfile(
        userId: String,
        providerIssuedUserId: String
    ): ApplicationIdentityProfile =
        GET("/applications/$applicationId/users/$userId/identities/$providerIssuedUserId/profile").body()

    /**
     * Returns the application identities for the specified user and application.
     *
     * @param userId The Discord user ID.
     * @return List of [ApplicationIdentity] objects.
     */
    public suspend fun getApplicationIdentities(userId: String): List<ApplicationIdentity> =
        GET("/users/$userId/application-identities/$applicationId")
            .body<ApplicationIdentitiesResponse>()
            .identities

    /**
     * Returns the application identities for the user currently associated with the specified external ID.
     *
     * @param providerType The external account provider type.
     * @param providerIssuedUserId The user's ID in the external system.
     * @param providerId Optional provider-specific identifier to disambiguate.
     * @return List of [ApplicationIdentity] objects.
     */
    public suspend fun getApplicationIdentitiesByExternalId(
        providerType: String,
        providerIssuedUserId: String,
        providerId: String? = null
    ): List<ApplicationIdentity> {
        val query = if (providerId != null) "?provider_id=${providerId.encodeURLQueryComponent()}" else ""
        return GET("/applications/$applicationId/application-identities/$providerType/$providerIssuedUserId", query)
            .body<ApplicationIdentitiesResponse>()
            .identities
    }

    /**
     * Deletes one Application Identity and its associated profile data for the specified user.
     *
     * @param userId The Discord user ID.
     * @param providerType The external account provider type.
     * @param providerIssuedUserId The user's ID in the external system.
     * @param providerId Optional provider-specific identifier to disambiguate.
     */
    public suspend fun deleteApplicationIdentity(
        userId: String,
        providerType: String,
        providerIssuedUserId: String,
        providerId: String? = null
    ) {
        POST("/users/$userId/application-identities/$applicationId/$providerType/$providerIssuedUserId/delete", omitNulls = true) {
            if (providerId != null) {
                setBody(DeleteApplicationIdentityRequest(providerId))
            }
        }.body<Unit>()
    }
}
