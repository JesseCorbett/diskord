package com.jessecorbett.diskord.api.interaction.command

import com.jessecorbett.diskord.internal.CodeEnum
import com.jessecorbett.diskord.internal.CodeEnumSerializer
import kotlinx.serialization.Serializable

@Serializable(with = CommandOptionTypeSerializer::class)
public enum class CommandOptionType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    SubCommand(1),
    SubCommandGroup(2),
    String(3),
    Integer(4),
    Boolean(5),
    User(6),
    Channel(7),
    Role(8),
    Mentionable(9),
    Number(10),
    Attachment(11)
}

public class CommandOptionTypeSerializer : CodeEnumSerializer<CommandOptionType>(
    CommandOptionType.UNKNOWN,
    CommandOptionType.entries.toTypedArray()
)
