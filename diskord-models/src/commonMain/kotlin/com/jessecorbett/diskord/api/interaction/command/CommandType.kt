package com.jessecorbett.diskord.api.interaction.command

import com.jessecorbett.diskord.internal.CodeEnum
import com.jessecorbett.diskord.internal.CodeEnumSerializer
import kotlinx.serialization.Serializable

@Serializable(with = CommandTypeSerializer::class)
public enum class CommandType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    ChatInput(1),
    User(2),
    Message(3),
    PrimaryEntryPoint(4)
}

public class CommandTypeSerializer : CodeEnumSerializer<CommandType>(
    CommandType.UNKNOWN,
    CommandType.entries.toTypedArray()
)
