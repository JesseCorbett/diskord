package com.jessecorbett.diskord.api.interaction

import com.jessecorbett.diskord.api.common.Permissions
import com.jessecorbett.diskord.api.interaction.command.CommandOption
import com.jessecorbett.diskord.api.interaction.command.CommandType
import com.jessecorbett.diskord.api.interaction.command.EntryPointCommandHandlerType
import com.jessecorbett.diskord.internal.CodeEnum
import com.jessecorbett.diskord.internal.CodeEnumSerializer
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class CreateCommand(
    @SerialName("name") val name: String,
    @SerialName("name_localizations") val localizedNames: Map<String, String>? = null,
    @SerialName("description") val description: String? = null,
    @SerialName("description_localizations") val localizedDescriptions: Map<String, String>? = null,
    @SerialName("options") val options: List<CommandOption>? = null,
    @SerialName("default_member_permissions") val defaultPermission: Permissions? = null,
    @SerialName("dm_permission") val allowedInDms: Boolean = true,
    @SerialName("nsfw") val nsfw: Boolean = false,
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("type") val type: CommandType = CommandType.ChatInput,
    @SerialName("integration_types") val integrationTypes: Set<CommandIntegrationType>? = null,
    @SerialName("contexts") val contexts: Set<InteractionContextType>? = null,
    @SerialName("handler") val handler: EntryPointCommandHandlerType? = null,
    @SerialName("id") val id: String? = null
)

@Serializable(with = CommandIntegrationTypeSerializer::class)
public enum class CommandIntegrationType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    GUILD(0),
    USER(1)
}

public class CommandIntegrationTypeSerializer : CodeEnumSerializer<CommandIntegrationType>(
    CommandIntegrationType.UNKNOWN,
    CommandIntegrationType.entries.toTypedArray()
)

@Serializable(with = InteractionContextTypeSerializer::class)
public enum class InteractionContextType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    GUILD(0),
    BOT_DM(1),
    PRIVATE_CHANNEL(2)
}

public class InteractionContextTypeSerializer : CodeEnumSerializer<InteractionContextType>(
    InteractionContextType.UNKNOWN,
    InteractionContextType.entries.toTypedArray()
)
