package com.jessecorbett.diskord.api.global

import com.jessecorbett.diskord.api.common.*
import com.jessecorbett.diskord.internal.client.RestClient
import com.jessecorbett.diskord.util.DiskordInternals
import com.jessecorbett.diskord.util.defaultJson
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.http.encodeURLParameter
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonObject

/**
 * A REST client for a user and their discord-wide content
 *
 * @param client The REST client implementation
 */
@OptIn(DiskordInternals::class)
public class GlobalClient(client: RestClient) : RestClient by client {

    /**
     * Get the gateway url from the API.
     *
     * @return The gateway url.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getApiGateway(): GatewayUrl = GET("/gateway").body()

    /**
     * Get the bot specific gateway information from the API.
     *
     * @return The gateway url with bot specific data.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getBotGateway(): GatewayBotUrl = GET("/gateway/bot").body()

    /**
     * Create a guild.
     *
     * @param guild The guild to create.
     *
     * @return The created guild.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    @Deprecated("Discord removed the Create Guild endpoint from API v10.")
    public suspend fun createGuild(guild: CreateGuild): Guild =
        POST("/guilds", omitNulls = true) { setBody(guild) }.body()

    /**
     * Get an invite.
     *
     * @param inviteCode The invite's code.
     * @param withCounts Whether to include approximate member counts.
     * @param guildScheduledEventId The scheduled event to include with the invite.
     *
     * @return The invite.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getInvite(
        inviteCode: String,
        withCounts: Boolean = false,
        guildScheduledEventId: String? = null
    ): Invite {
        val params = mutableListOf<String>()
        if (withCounts) params += "with_counts=true"
        if (guildScheduledEventId != null) params += "guild_scheduled_event_id=$guildScheduledEventId"
        val query = if (params.isNotEmpty()) "?" + params.joinToString("&") else ""
        return GET("/invites", "/$inviteCode$query").body()
    }

    /**
     * Delete an invite.
     *
     * @param inviteCode The invite's code.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The deleted [Invite].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun deleteInvite(inviteCode: String, reason: String? = null): Invite =
        DELETE("/invites", "/$inviteCode") {
            if (reason != null) header("X-Audit-Log-Reason", reason.encodeURLParameter(spaceToPlus = false))
        }.body()

    /**
     * Get a user.
     *
     * @param userId The user's id. Defaults to the current user.
     *
     * @return The requested user.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getUser(userId: String = "@me"): User = GET("/users", "/$userId").body()

    /**
     * Modify the current user.
     *
     * @param user The modifications to make to the user.
     *
     * @return The updated user.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun modifyUser(user: ModifyUser): User {
        return PATCH("/users", "/@me", omitNulls = true) { setBody(user) }.body()
    }

    /**
     * Get a list of guilds that the current user is in.
     *
     * @param limit The max number of guilds to return (1-200). Defaults to 200.
     * @param before Specifies the query to only return guilds before this one.
     * @param after Specifies the query to only return guilds after this one.
     * @param withCounts Whether to include approximate member and presence counts.
     * @param shard Only return guilds in this shard (0 to max_concurrency - 1; required for large bot sharding).
     *
     * @return A list of partial guilds matching the query.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getGuilds(
        limit: Int = 200,
        before: String? = null,
        after: String? = null,
        withCounts: Boolean = false,
        shard: Int? = null
    ): List<PartialGuild> {
        val params = mutableListOf("limit=$limit")
        if (before != null) params += "before=$before"
        if (after != null) params += "after=$after"
        if (shard != null) params += "shard=$shard"
        if (withCounts) params += "with_counts=true"
        return GET("/users/@me/guilds", "?" + params.joinToString("&")).body()
    }

    /**
     * Get the DM channels this user is in.
     *
     * @return List of DM channels for the current user.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    @Deprecated("This endpoint no longer works for bots. Instead messages in DMs fire the CHANNEL_CREATE event and you can get a specific DM channel using createDM()")
    public suspend fun getDMs(): List<Channel> = GET("/users/@me/channels").body()

    /**
     * Open a DM channel between the current user and another.
     *
     * Does not create a brand new [Channel] if existing DMs already exist between these two users.
     *
     * Should be used primarily in response to a user action, abuse of this API can lead to a bot being blocked
     * from creating new DMs.
     *
     * @param createDM The user to create a DM with.
     *
     * @return The DM channel.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun createDM(createDM: CreateDM): Channel {
        return POST("/users/@me/channels") { setBody(createDM) }.body()
    }

    /**
     * Get all connections to a given user.
     *
     * Only relevant to real users, not bots.
     *
     * @return The user's connections.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getUserConnections(): List<UserConnection> = GET("/users/@me/connections").body()

    /**
     * Get current user guild member.
     *
     * @param guildId The guild ID.
     * @return The guild member object for the current user.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getCurrentUserGuildMember(guildId: String): GuildMember =
        GET("/users/@me/guilds/$guildId/member").body()

    /**
     * Get the voice regions available for creating a guild.
     *
     * @return The list of voice regions.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getVoiceRegions(): List<VoiceRegion> = GET("/voice/regions").body()

    /**
     * Get a list of all sticker packs available to Nitro users.
     *
     * @return The list of sticker packs.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getStickerPacks(): List<StickerPack> = defaultJson.decodeFromJsonElement(
        ListSerializer(StickerPack.serializer()),
        GET("/sticker-packs").body<JsonObject>().getValue("sticker_packs")
    )

    /**
     * Get a specific sticker by sticker ID.
     *
     * @param stickerId the sticker ID
     * @return The sticker.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getSticker(stickerId: String): Sticker = GET("/stickers/$stickerId").body()

    /**
     * Get a sticker pack by its ID.
     *
     * @param packId The sticker pack ID.
     * @return The [StickerPack].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getStickerPack(packId: String): StickerPack = GET("/sticker-packs/$packId").body()
}
