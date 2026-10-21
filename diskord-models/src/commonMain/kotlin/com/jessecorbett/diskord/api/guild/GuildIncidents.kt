package com.jessecorbett.diskord.api.guild

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class IncidentsData(
    @SerialName("invites_disabled_until") val invitesDisabledUntil: String? = null,
    @SerialName("dms_disabled_until") val dmsDisabledUntil: String? = null,
    @SerialName("dm_spam_detected_at") val dmSpamDetectedAt: String? = null,
    @SerialName("raid_detected_at") val raidDetectedAt: String? = null
)

@Serializable
public data class ModifyGuildIncidents(
    @SerialName("invites_disabled_until") val invitesDisabledUntil: String? = null,
    @SerialName("dms_disabled_until") val dmsDisabledUntil: String? = null
)
