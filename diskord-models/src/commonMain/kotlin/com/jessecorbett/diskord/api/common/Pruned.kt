package com.jessecorbett.diskord.api.common

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class Pruned(
    @SerialName("pruned") val prunedCount: Int? = null
)

@Serializable
public data class GuildPruneRequest(
    @SerialName("days") val days: Int = 7,
    @SerialName("compute_prune_count") val computePruneCount: Boolean = true,
    @SerialName("include_roles") val includeRoles: List<String>? = null
)
