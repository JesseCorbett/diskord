package com.jessecorbett.diskord.api.common

import com.jessecorbett.diskord.util.defaultJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

class MessageComponentSerializerTest {

    @Test
    fun testDeserializeButton() {
        val json = """
            {
                "type": 2,
                "style": 1,
                "label": "Click me",
                "custom_id": "btn_1",
                "disabled": false
            }
        """.trimIndent()

        val component = defaultJson.decodeFromString(MessageComponent.serializer(), json)
        assertIs<Button>(component)
        assertEquals(2, component.type)
        assertEquals(ButtonStyle.Primary, component.style)
        assertEquals("Click me", component.label)
        assertEquals("btn_1", component.customId)
        assertEquals(false, component.disabled)
    }

    @Test
    fun testDeserializeActionRowWithButton() {
        val json = """
            {
                "type": 1,
                "components": [
                    {
                        "type": 2,
                        "style": 2,
                        "label": "Secondary",
                        "custom_id": "btn_2"
                    }
                ]
            }
        """.trimIndent()

        val component = defaultJson.decodeFromString(MessageComponent.serializer(), json)
        assertIs<ActionRow>(component)
        assertEquals(1, component.type)
        assertEquals(1, component.components.size)
        val button = component.components.first()
        assertIs<Button>(button)
        assertEquals(ButtonStyle.Secondary, button.style)
        assertEquals("Secondary", button.label)
    }

    @Test
    fun testDeserializeTextSelectMenu() {
        val json = """
            {
                "type": 3,
                "custom_id": "select_menu_1",
                "placeholder": "Choose an option",
                "min_values": 1,
                "max_values": 2,
                "options": [
                    {
                        "label": "Option 1",
                        "value": "opt_1",
                        "description": "First option",
                        "default": true
                    }
                ]
            }
        """.trimIndent()

        val component = defaultJson.decodeFromString(MessageComponent.serializer(), json)
        assertIs<TextSelectMenu>(component)
        assertEquals(3, component.type)
        assertEquals("select_menu_1", component.customId)
        assertEquals("Choose an option", component.placeholder)
        assertEquals(1, component.minValues)
        assertEquals(2, component.maxValues)
        assertEquals(1, component.options.size)
        assertEquals("opt_1", component.options[0].value)
        assertEquals(true, component.options[0].default)
    }

    @Test
    fun testDeserializeTextInput() {
        val json = """
            {
                "type": 4,
                "custom_id": "text_input_1",
                "label": "Name",
                "style": 1,
                "placeholder": "Enter your name",
                "min_length": 2,
                "max_length": 100,
                "required": true,
                "value": "Initial"
            }
        """.trimIndent()

        val component = defaultJson.decodeFromString(MessageComponent.serializer(), json)
        assertIs<TextInput>(component)
        assertEquals(4, component.type)
        assertEquals("text_input_1", component.customId)
        assertEquals("Name", component.label)
        assertEquals(TextInputStyle.Short, component.style)
        assertEquals("Enter your name", component.placeholder)
        assertEquals(2, component.mindLength)
        assertEquals(100, component.maxLength)
        assertTrue(component.required)
        assertEquals("Initial", component.presetValue)
    }

    @Test
    fun testDeserializeUserSelectMenu() {
        val json = """
            {
                "type": 5,
                "custom_id": "user_select_1",
                "placeholder": "Pick users",
                "min_values": 1,
                "max_values": 5
            }
        """.trimIndent()

        val component = defaultJson.decodeFromString(MessageComponent.serializer(), json)
        assertIs<UserSelectMenu>(component)
        assertEquals(5, component.type)
        assertEquals("user_select_1", component.customId)
        assertEquals("Pick users", component.placeholder)
        assertEquals(1, component.minValues)
        assertEquals(5, component.maxValues)
    }

    @Test
    fun testDeserializeRoleSelectMenu() {
        val json = """
            {
                "type": 6,
                "custom_id": "role_select_1",
                "placeholder": "Pick roles"
            }
        """.trimIndent()

        val component = defaultJson.decodeFromString(MessageComponent.serializer(), json)
        assertIs<RoleSelectMenu>(component)
        assertEquals(6, component.type)
        assertEquals("role_select_1", component.customId)
        assertEquals("Pick roles", component.placeholder)
    }

    @Test
    fun testDeserializeMentionableSelectMenu() {
        val json = """
            {
                "type": 7,
                "custom_id": "mention_select_1",
                "placeholder": "Pick mentionable"
            }
        """.trimIndent()

        val component = defaultJson.decodeFromString(MessageComponent.serializer(), json)
        assertIs<MentionableSelectMenu>(component)
        assertEquals(7, component.type)
        assertEquals("mention_select_1", component.customId)
        assertEquals("Pick mentionable", component.placeholder)
    }

    @Test
    fun testDeserializeChannelSelectMenu() {
        val json = """
            {
                "type": 8,
                "custom_id": "channel_select_1",
                "placeholder": "Pick channel",
                "channel_types": [0, 2]
            }
        """.trimIndent()

        val component = defaultJson.decodeFromString(MessageComponent.serializer(), json)
        assertIs<ChannelSelectMenu>(component)
        assertEquals(8, component.type)
        assertEquals("channel_select_1", component.customId)
        assertEquals(listOf(ChannelType.GUILD_TEXT, ChannelType.GUILD_VOICE), component.channelTypes)
    }

    @Test
    fun testUnknownComponentTypeDeserializesGracefully() {
        val json = """
            {
                "type": 99,
                "custom_id": "unknown"
            }
        """.trimIndent()

        val component = defaultJson.decodeFromString(MessageComponent.serializer(), json)
        assertIs<UnknownComponent>(component)
        assertEquals(99, component.type)
    }

    @Test
    fun testRoundTripActionRowSerialization() {
        val button = Button(
            customId = "btn_submit",
            disabled = false,
            style = ButtonStyle.Success,
            label = "Submit"
        )
        val actionRow = ActionRow(listOf(button))

        val encoded = defaultJson.encodeToString(MessageComponent.serializer(), actionRow)
        val decoded = defaultJson.decodeFromString(MessageComponent.serializer(), encoded)

        assertIs<ActionRow>(decoded)
        assertEquals(1, decoded.components.size)
        val decodedButton = decoded.components.first()
        assertIs<Button>(decodedButton)
        assertEquals("btn_submit", decodedButton.customId)
        assertEquals(ButtonStyle.Success, decodedButton.style)
        assertEquals("Submit", decodedButton.label)
    }
}
