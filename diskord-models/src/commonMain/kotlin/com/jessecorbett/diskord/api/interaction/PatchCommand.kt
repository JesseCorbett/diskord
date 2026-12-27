package com.jessecorbett.diskord.api.interaction

import com.jessecorbett.diskord.api.common.Permissions
import com.jessecorbett.diskord.api.interaction.command.CommandOption
import com.jessecorbett.diskord.api.interaction.command.EntryPointCommandHandlerType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class PatchCommand(
    @SerialName("name") val name: String? = null,
    @SerialName("name_localizations") val localizedNames: Map<String, String>? = null,
    @SerialName("description") val description: String? = null,
    @SerialName("description_localizations") val localizedDescriptions: Map<String, String>? = null,
    @SerialName("options") val options: List<CommandOption>? = null,
    @SerialName("default_member_permissions") val defaultMemberPermissions: Permissions? = null,
    @SerialName("dm_permission") val allowedInDms: Boolean? = null,
    @SerialName("nsfw") val nsfw: Boolean? = null,
    @SerialName("integration_types") val integrationTypes: Set<CommandIntegrationType>? = null,
    @SerialName("contexts") val contexts: Set<InteractionContextType>? = null,
    @SerialName("handler") val handler: EntryPointCommandHandlerType? = null
)
