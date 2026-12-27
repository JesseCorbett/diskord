package com.jessecorbett.diskord.internal

import com.jessecorbett.diskord.api.common.*
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.json.*

public object MessageComponentSerializer : JsonContentPolymorphicSerializer<MessageComponent>(MessageComponent::class) {
    override fun selectDeserializer(element: JsonElement): DeserializationStrategy<MessageComponent> {
        return when (val type = element.jsonObject["type"]?.jsonPrimitive?.intOrNull) {
            1 -> ActionRow.serializer()
            2 -> Button.serializer()
            3 -> TextSelectMenu.serializer()
            4 -> TextInput.serializer()
            5 -> UserSelectMenu.serializer()
            6 -> RoleSelectMenu.serializer()
            7 -> MentionableSelectMenu.serializer()
            8 -> ChannelSelectMenu.serializer()
            9 -> Section.serializer()
            10 -> TextDisplay.serializer()
            11 -> Thumbnail.serializer()
            12 -> MediaGallery.serializer()
            13 -> FileComponent.serializer()
            14 -> Separator.serializer()
            17 -> Container.serializer()
            18 -> Label.serializer()
            19 -> FileUpload.serializer()
            21 -> RadioGroup.serializer()
            22 -> CheckboxGroup.serializer()
            23 -> Checkbox.serializer()
            24 -> Collapsible.serializer()
            25 -> OverflowMenu.serializer()
            26 -> MenuActionItem.serializer()
            28 -> ColorPicker.serializer()
            else -> UnknownComponent.serializer()
        }
    }
}
