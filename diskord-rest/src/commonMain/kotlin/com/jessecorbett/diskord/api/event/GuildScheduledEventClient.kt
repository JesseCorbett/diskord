package com.jessecorbett.diskord.api.event

import com.jessecorbett.diskord.internal.client.RestClient
import com.jessecorbett.diskord.internal.client.auditLogReason
import com.jessecorbett.diskord.util.DiskordInternals
import io.ktor.client.call.body
import io.ktor.client.request.setBody

@OptIn(DiskordInternals::class)
public class GuildScheduledEventClient(public val guildId: String, client: RestClient) : RestClient by client {

    /**
     * Get a list of scheduled events for a guild.
     *
     * @param withUserCount Whether to include number of users subscribed to each event.
     *
     * @return List of [GuildScheduledEvent]s.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getEvents(withUserCount: Boolean = false): List<GuildScheduledEvent> =
        GET("/guilds/$guildId/scheduled-events", "?with_user_count=$withUserCount").body()

    /**
     * Get a scheduled event.
     *
     * @param eventId The ID of the event.
     * @param withUserCount Whether to include number of users subscribed to the event.
     *
     * @return The [GuildScheduledEvent].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getEvent(eventId: String, withUserCount: Boolean = false): GuildScheduledEvent =
        GET("/guilds/$guildId/scheduled-events/$eventId", "?with_user_count=$withUserCount").body()

    /**
     * Create a scheduled event for a guild.
     *
     * @param event The event definition.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The created [GuildScheduledEvent].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun createEvent(
        event: CreateGuildScheduledEvent,
        reason: String? = null
    ): GuildScheduledEvent =
        POST("/guilds/$guildId/scheduled-events", omitNulls = true) {
            auditLogReason(reason)
            setBody(event)
        }.body()

    /**
     * Modify a scheduled event.
     *
     * @param eventId The ID of the event.
     * @param event The updated event definition.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The updated [GuildScheduledEvent].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateEvent(
        eventId: String,
        event: PatchGuildScheduledEvent,
        reason: String? = null
    ): GuildScheduledEvent =
        PATCH("/guilds/$guildId/scheduled-events", "/$eventId", omitNulls = true) {
            auditLogReason(reason)
            setBody(event)
        }.body()

    /**
     * Delete a scheduled event.
     *
     * @param eventId The ID of the event.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun deleteEvent(eventId: String) {
        DELETE("/guilds/$guildId/scheduled-events", "/$eventId").body<Unit>()
    }

    /**
     * Get a list of users subscribed to a scheduled event.
     *
     * @param eventId The ID of the event.
     * @param limit Max number of users to return (1-100).
     * @param withMember Whether to include guild member data.
     * @param before Consider only users before this user ID.
     * @param after Consider only users after this user ID.
     *
     * @return List of [GuildScheduledEventUser]s.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getEventUsers(
        eventId: String,
        limit: Int = 100,
        withMember: Boolean = false,
        before: String? = null,
        after: String? = null
    ): List<GuildScheduledEventUser> {
        val params = mutableListOf<String>()
        params += "limit=$limit"
        if (withMember) params += "with_member=true"
        if (before != null) params += "before=$before"
        if (after != null) params += "after=$after"
        val query = "?" + params.joinToString("&")
        return GET("/guilds/$guildId/scheduled-events/$eventId/users", query).body()
    }
}
