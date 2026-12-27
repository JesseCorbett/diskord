package com.jessecorbett.diskord.api.common

import com.jessecorbett.diskord.util.defaultJson
import com.jessecorbett.diskord.util.omitNullsJson
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MessageComponentSerializerTest {

    @Test
    fun testDeserializeButton() {
        val json = """
            {
                "type": 2,
                "id": 10,
                "style": 1,
                "label": "Click me",
                "custom_id": "btn_1",
                "disabled": false
            }
        """.trimIndent()

        val component = defaultJson.decodeFromString(MessageComponent.serializer(), json)
        assertIs<Button>(component)
        assertEquals(2, component.type)
        assertEquals(10, component.id)
        assertEquals(ButtonStyle.Primary, component.style)
        assertEquals("Click me", component.label)
        assertEquals("btn_1", component.customId)
        assertEquals(false, component.disabled)
    }

    @Test
    fun testDeserializePremiumButtonWithSkuId() {
        val json = """
            {
                "type": 2,
                "style": 6,
                "sku_id": "sku_999"
            }
        """.trimIndent()

        val component = defaultJson.decodeFromString(MessageComponent.serializer(), json)
        assertIs<Button>(component)
        assertEquals(ButtonStyle.Premium, component.style)
        assertEquals("sku_999", component.skuId)
        assertNull(component.customId)
    }

    @Test
    fun testDeserializeActionRowWithButton() {
        val json = """
            {
                "type": 1,
                "id": 1,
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
        assertEquals(1, component.id)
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
                "id": 2,
                "custom_id": "select_menu_1",
                "placeholder": "Choose an option",
                "min_values": 1,
                "max_values": 2,
                "required": true,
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
        assertEquals(2, component.id)
        assertEquals("select_menu_1", component.customId)
        assertEquals("Choose an option", component.placeholder)
        assertEquals(1, component.minValues)
        assertEquals(2, component.maxValues)
        assertEquals(true, component.required)
        assertNull(component.disabled)
        assertEquals(1, component.options.size)
        assertEquals("opt_1", component.options[0].value)
        assertEquals(true, component.options[0].default)
    }

    @Test
    fun testDeserializeTextInputWithAndWithoutLabel() {
        val legacyJson = """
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

        val legacy = defaultJson.decodeFromString(MessageComponent.serializer(), legacyJson)
        assertIs<TextInput>(legacy)
        assertEquals(4, legacy.type)
        assertEquals("text_input_1", legacy.customId)
        assertEquals("Name", legacy.label)
        assertEquals(TextInputStyle.Short, legacy.style)
        assertEquals("Enter your name", legacy.placeholder)
        assertEquals(2, legacy.minLength)
        assertEquals(100, legacy.maxLength)
        assertTrue(legacy.required)
        assertEquals("Initial", legacy.presetValue)

        val modernJson = """
            {
                "type": 4,
                "id": 4,
                "custom_id": "feedback",
                "style": 2,
                "required": false
            }
        """.trimIndent()
        val modern = defaultJson.decodeFromString(MessageComponent.serializer(), modernJson)
        assertIs<TextInput>(modern)
        assertNull(modern.label)
        assertEquals(4, modern.id)
        assertEquals(TextInputStyle.Paragraph, modern.style)
        assertFalse(modern.required)
    }

    @Test
    fun testDeserializeAutoPopulatedSelectMenusWithDefaultValues() {
        val userJson = """
            {
                "type": 5,
                "custom_id": "user_select_1",
                "placeholder": "Pick users",
                "min_values": 1,
                "max_values": 5,
                "required": true,
                "default_values": [{"id": "u_1", "type": "user"}]
            }
        """.trimIndent()

        val userSelect = defaultJson.decodeFromString(MessageComponent.serializer(), userJson)
        assertIs<UserSelectMenu>(userSelect)
        assertEquals(5, userSelect.type)
        assertEquals(listOf(SelectDefaultValue("u_1", SelectDefaultValue.USER)), userSelect.defaultValues)
        assertEquals(true, userSelect.required)

        val roleSelect = defaultJson.decodeFromString(
            MessageComponent.serializer(),
            """{"type": 6, "custom_id": "role_select_1", "placeholder": "Pick roles"}"""
        )
        assertIs<RoleSelectMenu>(roleSelect)
        assertEquals(6, roleSelect.type)

        val mentionSelect = defaultJson.decodeFromString(
            MessageComponent.serializer(),
            """{"type": 7, "custom_id": "mention_select_1", "placeholder": "Pick mentionable"}"""
        )
        assertIs<MentionableSelectMenu>(mentionSelect)
        assertEquals(7, mentionSelect.type)

        val channelSelect = defaultJson.decodeFromString(
            MessageComponent.serializer(),
            """{"type": 8, "custom_id": "channel_select_1", "channel_types": [0, 2]}"""
        )
        assertIs<ChannelSelectMenu>(channelSelect)
        assertEquals(8, channelSelect.type)
        assertEquals(listOf(ChannelType.GUILD_TEXT, ChannelType.GUILD_VOICE), channelSelect.channelTypes)

        // Default channelTypes must be null (not include ChannelType.UNKNOWN)
        val defaultChannelSelect = ChannelSelectMenu(customId = "chan_any")
        assertNull(defaultChannelSelect.channelTypes)
    }

    @Test
    fun testDeserializeComponentsV2MessageComponents() {
        val containerJson = """
            {
                "type": 17,
                "id": 100,
                "accent_color": 703487,
                "spoiler": true,
                "components": [
                    {
                        "type": 9,
                        "id": 101,
                        "components": [
                            {"type": 10, "id": 102, "content": "# Header"}
                        ],
                        "accessory": {
                            "type": 11,
                            "id": 103,
                            "media": {
                                "url": "https://example.com/thumb.png",
                                "proxy_url": "https://media.example.com/thumb.png",
                                "width": 128,
                                "height": 128,
                                "flags": 1,
                                "content_scan_metadata": {"flags": 1},
                                "attachment_id": "att_1"
                            },
                            "description": "Preview",
                            "spoiler": true,
                            "size": 3
                        }
                    },
                    {
                        "type": 12,
                        "id": 104,
                        "items": [
                            {"media": {"url": "https://example.com/1.webp"}, "description": "Shot 1", "spoiler": false}
                        ]
                    },
                    {
                        "type": 13,
                        "id": 105,
                        "file": {"url": "attachment://manual.pdf"},
                        "spoiler": false,
                        "name": "manual.pdf",
                        "size": 2048
                    },
                    {
                        "type": 14,
                        "id": 106,
                        "divider": true,
                        "spacing": 2
                    },
                    {
                        "type": 24,
                        "id": 107,
                        "items": [
                            {
                                "label": "Release Notes",
                                "description": "v2.0",
                                "expanded": true,
                                "components": [
                                    {"type": 10, "content": "Details"}
                                ]
                            }
                        ]
                    },
                    {
                        "type": 1,
                        "id": 108,
                        "components": [
                            {
                                "type": 25,
                                "id": 109,
                                "groups": [
                                    {
                                        "label": "Actions",
                                        "components": [
                                            {"type": 26, "id": 110, "custom_id": "kick", "label": "Kick", "style": 1},
                                            {"type": 26, "id": 111, "custom_id": "ban", "label": "Ban", "style": 2},
                                            {"type": 26, "id": 112, "label": "Docs", "style": 3, "url": "https://discord.com"}
                                        ]
                                    }
                                ]
                            }
                        ]
                    }
                ]
            }
        """.trimIndent()

        val component = defaultJson.decodeFromString(MessageComponent.serializer(), containerJson)
        assertIs<Container>(component)
        assertEquals(17, component.type)
        assertEquals(100, component.id)
        assertEquals(703487, component.accentColor)
        assertTrue(component.spoiler)
        assertEquals(6, component.components.size)

        val section = assertIs<Section>(component.components[0])
        val text = assertIs<TextDisplay>(section.components.single())
        assertEquals("# Header", text.content)
        val thumb = assertIs<Thumbnail>(section.accessory)
        assertEquals(ThumbnailSize.MEDIUM, thumb.size)
        assertEquals(ContentScanMetadata.IS_EXPLICIT_CONTENT, thumb.media.contentScanMetadata?.flags)
        assertEquals("att_1", thumb.media.attachmentId)

        val gallery = assertIs<MediaGallery>(component.components[1])
        assertEquals("Shot 1", gallery.items.single().description)

        val file = assertIs<FileComponent>(component.components[2])
        assertEquals("attachment://manual.pdf", file.file.url)
        assertEquals("manual.pdf", file.name)
        assertEquals(2048, file.size)

        val sep = assertIs<Separator>(component.components[3])
        assertTrue(sep.divider)
        assertEquals(SeparatorSpacing.LARGE, sep.spacing)

        val collapsible = assertIs<Collapsible>(component.components[4])
        assertEquals("Release Notes", collapsible.items.single().label)
        assertTrue(collapsible.items.single().expanded)

        val row = assertIs<ActionRow>(component.components[5])
        val overflow = assertIs<OverflowMenu>(row.components.single())
        val items = overflow.groups.single().components
        assertEquals(3, items.size)
        assertEquals(MenuActionItemStyle.DEFAULT, items[0].style)
        assertEquals(MenuActionItemStyle.DANGER, items[1].style)
        assertEquals(MenuActionItemStyle.LINK, items[2].style)
        assertEquals("https://discord.com", items[2].url)
    }

    @Test
    fun testDeserializeModernModalComponents() {
        val labelFileUpload = defaultJson.decodeFromString(
            MessageComponent.serializer(),
            """
            {
                "type": 18,
                "id": 1,
                "label": "Screenshot",
                "description": "Attach PNG or image",
                "component": {
                    "type": 19,
                    "id": 2,
                    "custom_id": "upload_1",
                    "min_values": 1,
                    "max_values": 3,
                    "required": true,
                    "file_types": ["image", ".pdf"]
                }
            }
            """.trimIndent()
        )
        assertIs<Label>(labelFileUpload)
        assertEquals("Screenshot", labelFileUpload.label)
        val upload = assertIs<FileUpload>(labelFileUpload.component)
        assertEquals(listOf("image", ".pdf"), upload.fileTypes)
        assertEquals(3, upload.maxValues)

        val radio = defaultJson.decodeFromString(
            MessageComponent.serializer(),
            """
            {
                "type": 21,
                "custom_id": "class_radio",
                "required": true,
                "options": [
                    {"value": "warrior", "label": "Warrior", "default": true},
                    {"value": "wizard", "label": "Wizard"}
                ]
            }
            """.trimIndent()
        )
        assertIs<RadioGroup>(radio)
        assertEquals(2, radio.options.size)
        assertTrue(radio.options[0].default)

        val checkboxGroup = defaultJson.decodeFromString(
            MessageComponent.serializer(),
            """
            {
                "type": 22,
                "custom_id": "days_cb",
                "min_values": 1,
                "max_values": 2,
                "required": false,
                "options": [{"value": "mon", "label": "Monday"}]
            }
            """.trimIndent()
        )
        assertIs<CheckboxGroup>(checkboxGroup)
        assertEquals(1, checkboxGroup.minValues)
        assertEquals(false, checkboxGroup.required)

        val checkbox = defaultJson.decodeFromString(
            MessageComponent.serializer(),
            """{"type": 23, "custom_id": "agree", "default": true}"""
        )
        assertIs<Checkbox>(checkbox)
        assertTrue(checkbox.default)

        val colorPicker = defaultJson.decodeFromString(
            MessageComponent.serializer(),
            """{"type": 28, "custom_id": "accent", "required": false, "default": 5793266}"""
        )
        assertIs<ColorPicker>(colorPicker)
        assertEquals(5793266, colorPicker.default)
        assertEquals(false, colorPicker.required)
    }

    @Test
    fun testUnknownComponentTypeDeserializesGracefully() {
        val json = """
            {
                "type": 99,
                "id": 7,
                "custom_id": "unknown"
            }
        """.trimIndent()

        val component = defaultJson.decodeFromString(MessageComponent.serializer(), json)
        assertIs<UnknownComponent>(component)
        assertEquals(99, component.type)
        assertEquals(7, component.id)
    }

    @Test
    fun testRoundTripAndOmitNullsPreservesTypeDiscriminator() {
        val components: List<MessageComponent> = listOf(
            ActionRow(listOf(Button(customId = "btn_submit", style = ButtonStyle.Success, label = "Submit"))),
            TextDisplay("Hello V2"),
            Separator(spacing = SeparatorSpacing.LARGE),
            Label(label = "Color", component = ColorPicker(customId = "c1", default = 0x5865F2))
        )

        for (original in components) {
            val encoded = omitNullsJson.encodeToString(MessageComponent.serializer(), original)
            val parsedJson = defaultJson.parseToJsonElement(encoded).jsonObject
            assertEquals(original.type, parsedJson["type"]?.jsonPrimitive?.int)

            val decoded = defaultJson.decodeFromString(MessageComponent.serializer(), encoded)
            assertEquals(original, decoded)
        }
    }
}
