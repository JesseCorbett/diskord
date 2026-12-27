package com.jessecorbett.diskord.api.common

import com.jessecorbett.diskord.api.event.GuildScheduledEvent
import com.jessecorbett.diskord.api.global.PartialGuild
import com.jessecorbett.diskord.internal.CodeEnum
import com.jessecorbett.diskord.internal.CodeEnumSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class Invite(
    @SerialName("code") val code: String,
    @SerialName("guild") val guild: PartialGuild? = null,
    @SerialName("channel") val channel: InviteChannel? = null,
    @SerialName("approximate_presence_count") val approximateOnlineMembers: Int? = null,
    @SerialName("approximate_member_count") val approximateMembers: Int? = null,
    @Deprecated("Discord flattens metadata fields directly onto Invite; use uses/maxUses/maxAge/temporary/createdAt or inviteMetadata.")
    @SerialName("invite_metadata") val metadata: InviteMetadata? = null,
    @SerialName("inviter") val invitedBy: User? = null,
    @SerialName("target_user") val targetUser: User? = null,
    @Deprecated("Use targetType instead.")
    @SerialName("target_user_type") val targetUserType: Int? = null,
    @SerialName("target_type") val targetType: InviteTargetType? = null,
    @SerialName("target_application") val targetApplication: PartialApplication? = null,
    @SerialName("expires_at") val expiresAt: String? = null,
    @SerialName("type") val type: InviteType? = null,
    @SerialName("guild_scheduled_event") val guildScheduledEvent: GuildScheduledEvent? = null,
    @SerialName("flags") val flags: Int? = null,
    @SerialName("roles") val roles: List<PartialInviteRole>? = null,
    @Deprecated("Deprecated by Discord.")
    @Suppress("DEPRECATION")
    @SerialName("stage_instance") val stageInstance: InviteStageInstance? = null,
    @SerialName("uses") val uses: Int? = null,
    @SerialName("max_uses") val maxUses: Int? = null,
    @SerialName("max_age") val maxAge: Int? = null,
    @SerialName("temporary") val temporary: Boolean? = null,
    @SerialName("created_at") val createdAt: String? = null
) {
    /**
     * Convenience view combining flattened invite metadata fields if all are present.
     */
    public val inviteMetadata: InviteMetadata?
        get() = if (uses != null && maxUses != null && maxAge != null && temporary != null && createdAt != null) {
            InviteMetadata(uses, maxUses, maxAge, temporary, createdAt)
        } else {
            @Suppress("DEPRECATION")
            metadata
        }
}

@Serializable
public data class InviteChannel(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String? = null,
    @SerialName("type") val type: ChannelType
)

@Serializable
public data class PartialInviteRole(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("position") val position: Int,
    @SerialName("color") val color: Color,
    @SerialName("colors") val colors: RoleColors? = null,
    @SerialName("icon") val iconHash: String? = null,
    @SerialName("unicode_emoji") val unicodeEmoji: String? = null
)

@Serializable(with = InviteTypeSerializer::class)
public enum class InviteType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    GUILD(0),
    GROUP_DM(1),
    FRIEND(2)
}

public class InviteTypeSerializer : CodeEnumSerializer<InviteType>(
    InviteType.UNKNOWN,
    InviteType.entries.toTypedArray()
)

@Serializable(with = InviteTargetTypeSerializer::class)
public enum class InviteTargetType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    STREAM(1),
    EMBEDDED_APPLICATION(2)
}

public class InviteTargetTypeSerializer : CodeEnumSerializer<InviteTargetType>(
    InviteTargetType.UNKNOWN,
    InviteTargetType.entries.toTypedArray()
)

public enum class GuildInviteFlag(public val mask: Int) {
    IS_GUEST_INVITE(1 shl 0)
}

@Serializable
public data class InviteMetadata(
    @SerialName("uses") val useCount: Int,
    @SerialName("max_uses") val maxUses: Int,
    @SerialName("max_age") val expiresAfterSeconds: Int,
    @SerialName("temporary") val grantsTemporaryMembership: Boolean,
    @SerialName("created_at") val createdAt: String
)

@Deprecated("Deprecated by Discord.")
@Serializable
public data class InviteStageInstance(
    @SerialName("members") val members: List<GuildMember> = emptyList(),
    @SerialName("participant_count") val participantCount: Int,
    @SerialName("speaker_count") val speakerCount: Int,
    @SerialName("topic") val topic: String
)
