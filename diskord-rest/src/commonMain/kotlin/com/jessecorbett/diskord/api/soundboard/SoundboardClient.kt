package com.jessecorbett.diskord.api.soundboard

import com.jessecorbett.diskord.internal.client.RestClient
import com.jessecorbett.diskord.util.DiskordInternals
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.http.encodeURLParameter

/**
 * A REST client for Discord Soundboard endpoints.
 */
@OptIn(DiskordInternals::class)
public class SoundboardClient(client: RestClient) : RestClient by client {

    /**
     * Get a list of default soundboard sounds available to all users.
     *
     * @return List of default [SoundboardSound]s.
     */
    public suspend fun listDefaultSounds(): List<SoundboardSound> =
        GET("/soundboard-default-sounds").body()

    /**
     * Send a soundboard sound to a voice channel the user is connected to.
     *
     * @param channelId The ID of the voice channel.
     * @param sound The sound payload to play.
     */
    public suspend fun sendSound(channelId: String, sound: SendSoundboardSound) {
        POST("/channels/$channelId/send-soundboard-sound", omitNulls = true) { setBody(sound) }.body<Unit>()
    }

    /**
     * Get a list of soundboard sounds in a guild.
     *
     * @param guildId The ID of the guild.
     * @return List of [SoundboardSound]s in the guild.
     */
    public suspend fun listGuildSounds(guildId: String): List<SoundboardSound> =
        GET("/guilds/$guildId/soundboard-sounds").body<GuildSoundboardSounds>().items

    /**
     * Get a specific soundboard sound in a guild.
     *
     * @param guildId The ID of the guild.
     * @param soundId The ID of the sound.
     * @return The [SoundboardSound].
     */
    public suspend fun getGuildSound(guildId: String, soundId: String): SoundboardSound =
        GET("/guilds/$guildId/soundboard-sounds/$soundId").body()

    /**
     * Create a new soundboard sound for a guild.
     *
     * @param guildId The ID of the guild.
     * @param sound The sound data and metadata.
     * @param reason The 1-512 character audit log reason.
     * @return The created [SoundboardSound].
     */
    public suspend fun createGuildSound(
        guildId: String,
        sound: CreateGuildSoundboardSound,
        reason: String? = null
    ): SoundboardSound = POST("/guilds/$guildId/soundboard-sounds", omitNulls = true) {
        if (reason != null) header("X-Audit-Log-Reason", reason.encodeURLParameter(spaceToPlus = false))
        setBody(sound)
    }.body()

    /**
     * Modify a soundboard sound in a guild.
     *
     * @param guildId The ID of the guild.
     * @param soundId The ID of the sound.
     * @param sound The updated sound parameters.
     * @param reason The 1-512 character audit log reason.
     * @return The updated [SoundboardSound].
     */
    public suspend fun modifyGuildSound(
        guildId: String,
        soundId: String,
        sound: ModifyGuildSoundboardSound,
        reason: String? = null
    ): SoundboardSound = PATCH("/guilds/$guildId/soundboard-sounds/$soundId", omitNulls = true) {
        if (reason != null) header("X-Audit-Log-Reason", reason.encodeURLParameter(spaceToPlus = false))
        setBody(sound)
    }.body()

    /**
     * Delete a soundboard sound in a guild.
     *
     * @param guildId The ID of the guild.
     * @param soundId The ID of the sound to delete.
     * @param reason The 1-512 character audit log reason.
     */
    public suspend fun deleteGuildSound(
        guildId: String,
        soundId: String,
        reason: String? = null
    ) {
        DELETE("/guilds/$guildId/soundboard-sounds/$soundId") {
            if (reason != null) header("X-Audit-Log-Reason", reason.encodeURLParameter(spaceToPlus = false))
        }.body<Unit>()
    }
}
