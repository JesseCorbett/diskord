package com.jessecorbett.diskord.api.gateway.events

import com.jessecorbett.diskord.api.soundboard.SoundboardSound
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class GuildSoundboardSoundsUpdate(
    @SerialName("soundboard_sounds") val soundboardSounds: List<SoundboardSound>,
    @SerialName("guild_id") val guildId: String
)

@Serializable
public data class SoundboardSounds(
    @SerialName("soundboard_sounds") val soundboardSounds: List<SoundboardSound>,
    @SerialName("guild_id") val guildId: String
)

@Serializable
public data class GuildSoundboardSoundDelete(
    @SerialName("sound_id") val soundId: String,
    @SerialName("guild_id") val guildId: String
)
