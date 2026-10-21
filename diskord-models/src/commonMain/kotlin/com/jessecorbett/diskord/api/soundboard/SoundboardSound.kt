package com.jessecorbett.diskord.api.soundboard

import com.jessecorbett.diskord.api.common.User
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class SoundboardSound(
    @SerialName("name") val name: String,
    @SerialName("sound_id") val soundId: String,
    @SerialName("volume") val volume: Double,
    @SerialName("emoji_id") val emojiId: String? = null,
    @SerialName("emoji_name") val emojiName: String? = null,
    @SerialName("guild_id") val guildId: String? = null,
    @SerialName("available") val available: Boolean,
    @SerialName("user") val user: User? = null
)

@Serializable
public data class SendSoundboardSound(
    @SerialName("sound_id") val soundId: String,
    @SerialName("source_guild_id") val sourceGuildId: String? = null
)

@Serializable
public data class CreateSoundboardSound(
    @SerialName("name") val name: String,
    @SerialName("sound") val soundData: String,
    @SerialName("volume") val volume: Double? = null,
    @SerialName("emoji_id") val emojiId: String? = null,
    @SerialName("emoji_name") val emojiName: String? = null
)

@Serializable
public data class PatchSoundboardSound(
    @SerialName("name") val name: String? = null,
    @SerialName("volume") val volume: Double? = null,
    @SerialName("emoji_id") val emojiId: String? = null,
    @SerialName("emoji_name") val emojiName: String? = null
)

@Serializable
public data class GuildSoundboardSounds(
    @SerialName("items") val items: List<SoundboardSound>
)

public typealias CreateGuildSoundboardSound = CreateSoundboardSound
public typealias ModifyGuildSoundboardSound = PatchSoundboardSound
