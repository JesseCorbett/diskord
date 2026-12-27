package com.jessecorbett.diskord.api.common

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@Serializable
public data class GuildMember(
    @SerialName("user") val user: User? = null,
    @SerialName("nick") val nickname: String? = null,
    @SerialName("avatar") val avatar: String? = null,
    @SerialName("banner") val banner: String? = null,
    @SerialName("roles") val roleIds: List<String>,
    @SerialName("joined_at") val joinedAt: String? = null,
    @SerialName("premium_since") val premiumSince: String? = null,
    @SerialName("deaf") val isDeaf: Boolean = false,
    @SerialName("mute") val isMute: Boolean = false,
    @SerialName("flags") val flags: Int = 0,
    @SerialName("pending") val pending: Boolean? = null,
    @SerialName("permissions") val permissions: Permissions? = null,
    @SerialName("communication_disabled_until") val communicationDisabledUntil: String? = null,
    @SerialName("avatar_decoration_data") val avatarDecorationData: AvatarDecorationData? = null,
    @SerialName("collectibles") val collectibles: UserCollectibles? = null
) {
    public val memberFlags: GuildMemberFlags
        get() = GuildMemberFlags(flags)
}

public enum class GuildMemberFlag(public val mask: Int) {
    DID_REJOIN(1 shl 0),
    COMPLETED_ONBOARDING(1 shl 1),
    BYPASSES_VERIFICATION(1 shl 2),
    STARTED_ONBOARDING(1 shl 3),
    IS_GUEST(1 shl 4),
    STARTED_HOME_ACTIONS(1 shl 5),
    COMPLETED_HOME_ACTIONS(1 shl 6),
    AUTOMOD_QUARANTINED_USERNAME(1 shl 7),
    DM_SETTINGS_UPSELL_ACKNOWLEDGED(1 shl 9),
    AUTOMOD_QUARANTINED_GUILD_TAG(1 shl 10)
}

@Serializable(with = GuildMemberFlagsSerializer::class)
public data class GuildMemberFlags(val value: Int) {
    public operator fun contains(flag: GuildMemberFlag): Boolean = (value and flag.mask) == flag.mask
    public operator fun contains(flags: GuildMemberFlags): Boolean = (value and flags.value) == flags.value
    public operator fun plus(flags: Int): GuildMemberFlags = GuildMemberFlags(value or flags)
    public operator fun plus(flags: GuildMemberFlags): GuildMemberFlags = plus(flags.value)
    public operator fun plus(flag: GuildMemberFlag): GuildMemberFlags = plus(flag.mask)
    public operator fun plus(flags: Collection<GuildMemberFlag>): GuildMemberFlags =
        GuildMemberFlags(flags.fold(value) { acc, flag -> acc or flag.mask })
    public operator fun minus(flags: Int): GuildMemberFlags = GuildMemberFlags(value and flags.inv())
    public operator fun minus(flags: GuildMemberFlags): GuildMemberFlags = minus(flags.value)
    public operator fun minus(flag: GuildMemberFlag): GuildMemberFlags = minus(flag.mask)
    public operator fun minus(flags: Collection<GuildMemberFlag>): GuildMemberFlags =
        GuildMemberFlags(flags.fold(value) { acc, flag -> acc and flag.mask.inv() })

    public companion object {
        public val NONE: GuildMemberFlags = GuildMemberFlags(0)
        public val ALL: GuildMemberFlags = of(*GuildMemberFlag.entries.toTypedArray())
        public fun of(vararg flags: GuildMemberFlag): GuildMemberFlags =
            GuildMemberFlags(flags.fold(0) { acc, flag -> acc or flag.mask })
    }
}

public object GuildMemberFlagsSerializer : KSerializer<GuildMemberFlags> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("GuildMemberFlags", PrimitiveKind.INT)
    override fun deserialize(decoder: Decoder): GuildMemberFlags = GuildMemberFlags(decoder.decodeInt())
    override fun serialize(encoder: Encoder, value: GuildMemberFlags): Unit = encoder.encodeInt(value.value)
}

@Serializable
public data class PartialMember(
    @SerialName("nick") val nickname: String? = null,
    @SerialName("avatar") val avatar: String? = null,
    @SerialName("banner") val banner: String? = null,
    @SerialName("roles") val roleIds: List<String>,
    @SerialName("joined_at") val joinedAt: String? = null,
    @SerialName("premium_since") val premiumSince: String? = null,
    @SerialName("deaf") val isDeaf: Boolean? = null,
    @SerialName("mute") val isMute: Boolean? = null,
    @SerialName("flags") val flags: Int = 0,
    @SerialName("pending") val pending: Boolean? = null,
    @SerialName("permissions") val permissions: Permissions? = null,
    @SerialName("communication_disabled_until") val communicationDisabledUntil: String? = null,
    @SerialName("avatar_decoration_data") val avatarDecorationData: AvatarDecorationData? = null,
    @SerialName("collectibles") val collectibles: UserCollectibles? = null
)
