package com.jessecorbett.diskord.api.interaction

import com.jessecorbett.diskord.api.channel.AttachmentRequest
import com.jessecorbett.diskord.api.channel.CreatePoll
import com.jessecorbett.diskord.api.channel.PollAnswerRequest
import com.jessecorbett.diskord.api.common.ChannelType
import com.jessecorbett.diskord.api.common.PollMedia
import com.jessecorbett.diskord.api.common.TextDisplay
import com.jessecorbett.diskord.api.interaction.callback.*
import com.jessecorbett.diskord.api.interaction.command.*
import com.jessecorbett.diskord.util.defaultJson
import com.jessecorbett.diskord.util.omitNullsJson
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InteractionAndCommandSerializationTest {

    @Test
    fun testCommandTypeAndOptionTypeSerializeAsIntegers() {
        assertEquals("1", defaultJson.encodeToString(CommandType.serializer(), CommandType.ChatInput))
        assertEquals("4", defaultJson.encodeToString(CommandType.serializer(), CommandType.PrimaryEntryPoint))
        assertEquals(CommandType.PrimaryEntryPoint, defaultJson.decodeFromString(CommandType.serializer(), "4"))
        assertEquals(CommandType.UNKNOWN, defaultJson.decodeFromString(CommandType.serializer(), "99"))

        assertEquals("11", defaultJson.encodeToString(CommandOptionType.serializer(), CommandOptionType.Attachment))
        assertEquals(CommandOptionType.Attachment, defaultJson.decodeFromString(CommandOptionType.serializer(), "11"))
        assertEquals(CommandOptionType.UNKNOWN, defaultJson.decodeFromString(CommandOptionType.serializer(), "99"))
    }

    @Test
    fun testCommandAndPermissionsDeserialization() {
        val json = """
            {
                "id": "cmd_1",
                "type": 4,
                "application_id": "app_1",
                "name": "launch",
                "name_localized": "lancer",
                "description": "Launch Activity",
                "description_localized": "Lancer l'activité",
                "version": "1234567890123456789",
                "handler": 2
            }
        """.trimIndent()

        val cmd = defaultJson.decodeFromString(Command.serializer(), json)
        assertEquals(CommandType.PrimaryEntryPoint, cmd.type)
        assertEquals("1234567890123456789", cmd.version)
        assertEquals(EntryPointCommandHandlerType.DISCORD_LAUNCH_ACTIVITY, cmd.handler)
        assertEquals("lancer", cmd.nameLocalized)
        assertEquals("Lancer l'activité", cmd.descriptionLocalized)

        val perm = defaultJson.decodeFromString(
            CommandPermissions.serializer(),
            """{"id": "chan_1", "type": 3, "permission": false}"""
        )
        assertEquals(CommandPermissionsType.Channel, perm.type)
        assertFalse(perm.permission)
    }

    @Test
    fun testCommandOption64BitRangesFileTypesAndOmitNulls() {
        val bigInt = CommandOption.fromOption(
            CommandOption.IntegerOption(
                name = "big",
                description = "Large int",
                minValue = -9_007_199_254_740_991L,
                maxValue = 9_007_199_254_740_991L
            )
        )
        val parsedInt = assertIs<CommandOption.IntegerOption>(bigInt.parsed())
        assertEquals(-9_007_199_254_740_991L, parsedInt.minValue)
        assertEquals(9_007_199_254_740_991L, parsedInt.maxValue)

        val dbl = CommandOption.fromOption(
            CommandOption.NumberOption(
                name = "ratio",
                description = "Precise ratio",
                minValue = 0.000000123456789,
                maxValue = 1e12
            )
        )
        val parsedNum = assertIs<CommandOption.NumberOption>(dbl.parsed())
        assertEquals(0.000000123456789, parsedNum.minValue)
        assertEquals(1e12, parsedNum.maxValue)

        val att = CommandOption.fromOption(
            CommandOption.AttachmentOption(
                name = "doc",
                description = "Upload doc",
                required = true,
                fileTypes = listOf("image", ".pdf")
            )
        )
        val parsedAtt = assertIs<CommandOption.AttachmentOption>(att.parsed())
        assertEquals(listOf("image", ".pdf"), parsedAtt.fileTypes)

        val encoded = omitNullsJson.encodeToString(CommandOption.serializer(), att)
        val obj = defaultJson.parseToJsonElement(encoded).jsonObject
        assertEquals(11, obj["type"]?.jsonPrimitive?.int)
        assertNull(obj["choices"])
        assertNull(obj["options"])
        assertNull(obj["channel_types"])
        assertNotNull(obj["file_types"])

        val chanOpt = CommandOption.fromOption(
            CommandOption.ChannelOption(
                name = "ch",
                description = "Channel",
                channelTypes = listOf(ChannelType.GUILD_TEXT)
            )
        )
        val parsedChan = assertIs<CommandOption.ChannelOption>(chanOpt.parsed())
        assertEquals(listOf(ChannelType.GUILD_TEXT), parsedChan.channelTypes)
    }

    @Test
    fun testApplicationCommandInteractionGuildPrimaryEntryPointAnd64BitOptions() {
        val entryPointJson = """
            {
                "id": "int_1",
                "application_id": "app_1",
                "type": 2,
                "token": "tok_1",
                "version": 1,
                "guild": {"id": "g_1", "locale": "en-US", "features": ["COMMUNITY"]},
                "guild_id": "g_1",
                "data": {
                    "id": "cmd_ep",
                    "name": "launch",
                    "type": 4,
                    "guild_id": "g_1"
                }
            }
        """.trimIndent()

        val ep = assertIs<ApplicationCommand>(defaultJson.decodeFromString(Interaction.serializer(), entryPointJson))
        assertEquals("g_1", ep.guild?.id)
        assertEquals(listOf("COMMUNITY"), ep.guild?.features)
        val epData = assertIs<ApplicationCommand.PrimaryEntryPointData>(ep.data)
        assertEquals("launch", epData.commandName)
        assertEquals("g_1", epData.guildId)

        val chatJson = """
            {
                "id": "int_2",
                "application_id": "app_1",
                "type": 2,
                "token": "tok_2",
                "version": 1,
                "data": {
                    "id": "cmd_math",
                    "name": "math",
                    "type": 1,
                    "options": [
                        {"name": "big", "type": 4, "value": 9007199254740991, "focused": true},
                        {"name": "precise", "type": 10, "value": 3.141592653589793}
                    ]
                }
            }
        """.trimIndent()

        val chat = assertIs<ApplicationCommand>(defaultJson.decodeFromString(Interaction.serializer(), chatJson))
        val chatData = assertIs<ApplicationCommand.ChatData>(chat.data)
        val intOpt = assertIs<IntegerResponse>(chatData.options[0])
        assertEquals(9_007_199_254_740_991L, intOpt.value)
        assertTrue(intOpt.focused)
        val numOpt = assertIs<NumberResponse>(chatData.options[1])
        assertEquals(3.141592653589793, numOpt.value)
    }

    @Test
    fun testModalSubmitLegacyAndModernComponents() {
        val modernModalJson = """
            {
                "id": "modal_int_1",
                "application_id": "app_1",
                "type": 5,
                "token": "tok_m",
                "version": 1,
                "message": {
                    "id": "msg_1",
                    "channel_id": "ch_1",
                    "author": {"id": "app_1", "username": "Bot", "discriminator": "0", "avatar": null},
                    "content": "Click to open",
                    "timestamp": "2026-01-01T00:00:00Z",
                    "edited_timestamp": null,
                    "tts": false,
                    "mention_everyone": false,
                    "pinned": false,
                    "type": 0
                },
                "data": {
                    "custom_id": "survey_modal",
                    "components": [
                        {"type": 10, "id": 1},
                        {
                            "type": 18,
                            "id": 2,
                            "component": {"type": 4, "id": 3, "custom_id": "bio", "value": "Hello"}
                        },
                        {
                            "type": 18,
                            "id": 4,
                            "component": {"type": 3, "id": 5, "custom_id": "bug", "values": ["ant", "bee"]}
                        },
                        {
                            "type": 18,
                            "id": 6,
                            "component": {"type": 19, "id": 7, "custom_id": "files", "values": ["att_1"]}
                        },
                        {
                            "type": 18,
                            "id": 8,
                            "component": {"type": 21, "id": 9, "custom_id": "plan", "value": "pro"}
                        },
                        {
                            "type": 18,
                            "id": 10,
                            "component": {"type": 22, "id": 11, "custom_id": "days", "values": ["mon", "fri"]}
                        },
                        {
                            "type": 18,
                            "id": 12,
                            "component": {"type": 23, "id": 13, "custom_id": "agree", "value": true}
                        },
                        {
                            "type": 18,
                            "id": 14,
                            "component": {"type": 28, "id": 15, "custom_id": "color", "value": 5763719}
                        },
                        {
                            "components": [{"type": 4, "custom_id": "legacy_field", "value": "old"}]
                        }
                    ],
                    "resolved": {
                        "attachments": {
                            "att_1": {
                                "id": "att_1",
                                "filename": "bug.png",
                                "size": 512,
                                "url": "https://cdn.example.com/bug.png",
                                "proxy_url": "https://media.example.com/bug.png"
                            }
                        }
                    }
                }
            }
        """.trimIndent()

        val modal = assertIs<ModalSubmit>(defaultJson.decodeFromString(Interaction.serializer(), modernModalJson))
        assertEquals("msg_1", modal.message?.id)
        assertEquals("bug.png", modal.data.resolved?.attachments?.get("att_1")?.fileName)
        assertEquals(9, modal.data.componentResponses.size)

        assertIs<ModalSubmit.TextDisplayResponse>(modal.data.componentResponses[0])

        val textLabel = assertIs<ModalSubmit.LabelResponse>(modal.data.componentResponses[1])
        assertEquals("Hello", assertIs<ModalSubmit.TextInputResponse>(textLabel.component).value)

        val selectLabel = assertIs<ModalSubmit.LabelResponse>(modal.data.componentResponses[2])
        assertEquals(listOf("ant", "bee"), assertIs<ModalSubmit.StringSelectResponse>(selectLabel.component).values)

        val uploadLabel = assertIs<ModalSubmit.LabelResponse>(modal.data.componentResponses[3])
        assertEquals(listOf("att_1"), assertIs<ModalSubmit.FileUploadResponse>(uploadLabel.component).values)

        val radioLabel = assertIs<ModalSubmit.LabelResponse>(modal.data.componentResponses[4])
        assertEquals("pro", assertIs<ModalSubmit.RadioGroupResponse>(radioLabel.component).value)

        val cbGroupLabel = assertIs<ModalSubmit.LabelResponse>(modal.data.componentResponses[5])
        assertEquals(listOf("mon", "fri"), assertIs<ModalSubmit.CheckboxGroupResponse>(cbGroupLabel.component).values)

        val cbLabel = assertIs<ModalSubmit.LabelResponse>(modal.data.componentResponses[6])
        assertTrue(assertIs<ModalSubmit.CheckboxResponse>(cbLabel.component).value)

        val colorLabel = assertIs<ModalSubmit.LabelResponse>(modal.data.componentResponses[7])
        assertEquals(5763719, assertIs<ModalSubmit.ColorPickerResponse>(colorLabel.component).value)

        val legacyRow = assertIs<ModalSubmit.ActionRowResponse>(modal.data.componentResponses[8])
        assertEquals("old", assertIs<ModalSubmit.TextInputResponse>(legacyRow.components.single()).value)
    }

    @Test
    fun testInteractionCallbackFlagsAndOmitNullsSerialization() {
        assertEquals(InteractionCommandCallbackDataFlags.NONE, InteractionCommandCallbackDataFlags.of())

        val combined = InteractionCommandCallbackDataFlags.NONE + listOf(
            InteractionCommandCallbackDataFlag.EPHEMERAL,
            InteractionCommandCallbackDataFlag.IS_COMPONENTS_V2,
            InteractionCommandCallbackDataFlag.SUPPRESS_NOTIFICATIONS
        )
        assertTrue(InteractionCommandCallbackDataFlag.EPHEMERAL in combined)
        assertTrue(InteractionCommandCallbackDataFlag.IS_COMPONENTS_V2 in combined)
        assertTrue(InteractionCommandCallbackDataFlag.SUPPRESS_NOTIFICATIONS in combined)
        assertEquals((1 shl 6) or (1 shl 12) or (1 shl 15), combined.value)

        val reduced = combined - listOf(InteractionCommandCallbackDataFlag.SUPPRESS_NOTIFICATIONS)
        assertFalse(InteractionCommandCallbackDataFlag.SUPPRESS_NOTIFICATIONS in reduced)
        assertTrue(InteractionCommandCallbackDataFlag.IS_COMPONENTS_V2 in reduced)

        val v2Response: InteractionResponse = ChannelMessageWithSource(
            ChannelMessageWithSource.Data(
                flags = InteractionCommandCallbackDataFlags.IS_COMPONENTS_V2,
                components = listOf(TextDisplay("V2 reply")),
                attachments = listOf(AttachmentRequest(id = "0", filename = "doc.txt")),
                poll = CreatePoll(
                    question = PollMedia(text = "Yes or no?"),
                    answers = listOf(PollAnswerRequest(PollMedia(text = "Yes")))
                )
            )
        )
        val encoded = omitNullsJson.encodeToString(InteractionResponse.serializer(), v2Response)
        val obj = defaultJson.parseToJsonElement(encoded).jsonObject
        assertEquals(4, obj["type"]?.jsonPrimitive?.int)
        val dataObj = obj["data"]!!.jsonObject
        assertNull(dataObj["content"])
        assertNull(dataObj["embeds"])
        assertEquals(32768, dataObj["flags"]?.jsonPrimitive?.int)

        val decoded = defaultJson.decodeFromString(InteractionResponse.serializer(), encoded)
        assertEquals(v2Response, decoded)

        // Verify empty-body callback types preserve type under omitNullsJson
        val pongEncoded = omitNullsJson.encodeToString(InteractionResponse.serializer(), PingResponse)
        assertEquals(1, defaultJson.parseToJsonElement(pongEncoded).jsonObject["type"]?.jsonPrimitive?.int)

        val launchEncoded = omitNullsJson.encodeToString(InteractionResponse.serializer(), LaunchActivity)
        assertEquals(12, defaultJson.parseToJsonElement(launchEncoded).jsonObject["type"]?.jsonPrimitive?.int)

        val acEncoded = omitNullsJson.encodeToString(
            InteractionResponse.serializer(),
            ApplicationCommandAutocompleteResult(
                ApplicationCommandAutocompleteResult.Data(
                    listOf(CommandOption.CommandOptionChoice("Choice 1", JsonPrimitive("c1")))
                )
            )
        )
        assertEquals(8, defaultJson.parseToJsonElement(acEncoded).jsonObject["type"]?.jsonPrimitive?.int)
    }
}
