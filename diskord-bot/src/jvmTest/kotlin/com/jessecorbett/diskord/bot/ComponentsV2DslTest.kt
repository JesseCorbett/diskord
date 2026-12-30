package com.jessecorbett.diskord.bot

import com.jessecorbett.diskord.api.common.ActionRow
import com.jessecorbett.diskord.api.common.Button
import com.jessecorbett.diskord.api.common.ButtonStyle
import com.jessecorbett.diskord.api.common.ChannelSelectMenu
import com.jessecorbett.diskord.api.common.ChannelType
import com.jessecorbett.diskord.api.common.Checkbox
import com.jessecorbett.diskord.api.common.CheckboxGroup
import com.jessecorbett.diskord.api.common.Collapsible
import com.jessecorbett.diskord.api.common.ColorPicker
import com.jessecorbett.diskord.api.common.Container
import com.jessecorbett.diskord.api.common.FileComponent
import com.jessecorbett.diskord.api.common.FileData
import com.jessecorbett.diskord.api.common.FileUpload
import com.jessecorbett.diskord.api.common.Label
import com.jessecorbett.diskord.api.common.MediaGallery
import com.jessecorbett.diskord.api.common.MentionableSelectMenu
import com.jessecorbett.diskord.api.common.MenuActionItemStyle
import com.jessecorbett.diskord.api.common.OverflowMenu
import com.jessecorbett.diskord.api.common.RadioGroup
import com.jessecorbett.diskord.api.common.RoleSelectMenu
import com.jessecorbett.diskord.api.common.Section
import com.jessecorbett.diskord.api.common.SelectDefaultValue
import com.jessecorbett.diskord.api.common.Separator
import com.jessecorbett.diskord.api.common.SeparatorSpacing
import com.jessecorbett.diskord.api.common.TextDisplay
import com.jessecorbett.diskord.api.common.TextInput
import com.jessecorbett.diskord.api.common.TextInputStyle
import com.jessecorbett.diskord.api.common.TextSelectMenu
import com.jessecorbett.diskord.api.common.Thumbnail
import com.jessecorbett.diskord.api.common.ThumbnailSize
import com.jessecorbett.diskord.api.common.UserSelectMenu
import com.jessecorbett.diskord.api.interaction.callback.InteractionCommandCallbackDataFlag
import com.jessecorbett.diskord.bot.message.MessageBuilder
import com.jessecorbett.diskord.bot.message.ModalBuilder
import com.jessecorbett.diskord.util.Colors
import kotlinx.io.Buffer
import kotlinx.io.writeString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ComponentsV2DslTest {

    @Test
    fun testMessageBuilderAllV2ComponentsAndFlags() {
        val builder = MessageBuilder().apply {
            ephemeral()
            suppressNotifications()

            text("# Header")
            separator(divider = true, spacing = SeparatorSpacing.LARGE)

            section {
                text("With thumbnail accessory")
                thumbnail("https://example.com/thumb.png", description = "Thumb", size = ThumbnailSize.MEDIUM)
            }
            section {
                text("With premium button accessory")
                premiumButton(skuId = "sku-123")
            }
            section {
                text("With overflow menu accessory")
                overflowMenu {
                    group("Section Actions") {
                        action("sec:edit", "Edit")
                    }
                }
            }

            mediaGallery {
                item("https://example.com/1.png", description = "First")
                item("https://example.com/2.png", spoiler = true)
            }

            file("attachment://report.pdf", spoiler = true)

            container(accentColor = Colors.CORNFLOWERBLUE, spoiler = false) {
                text("Inside container")
                actionRow {
                    button("btn:ok", "OK", style = ButtonStyle.Success)
                    linkButton("https://example.com", "Docs")
                    premiumButton("sku-999")
                    overflowMenu {
                        group("Actions") {
                            action("act:edit", "Edit", style = MenuActionItemStyle.DEFAULT)
                            linkAction("https://example.com/help", "Help")
                        }
                    }
                }
                collapsible {
                    item("Details", description = "More info", expanded = true) {
                        text("Expanded body")
                    }
                }
            }

            actionRow {
                stringSelect("sel:str", placeholder = "Pick") {
                    option("One", "1", description = "First", default = true)
                }
            }
            actionRow {
                userSelect("sel:usr", defaultValues = listOf(SelectDefaultValue("u-1", SelectDefaultValue.USER)))
            }
            actionRow { roleSelect("sel:role") }
            actionRow { mentionableSelect("sel:ment") }
            actionRow { channelSelect("sel:chan", channelTypes = listOf(ChannelType.GUILD_TEXT)) }
        }

        val callback = builder.toCallbackData()
        assertTrue(InteractionCommandCallbackDataFlag.IS_COMPONENTS_V2 in callback.flags)
        assertTrue(InteractionCommandCallbackDataFlag.EPHEMERAL in callback.flags)
        assertTrue(InteractionCommandCallbackDataFlag.SUPPRESS_NOTIFICATIONS in callback.flags)
        assertEquals(null, callback.content)
        assertTrue(callback.embeds.isEmpty())

        val comps = callback.components
        assertIs<TextDisplay>(comps[0])
        assertIs<Separator>(comps[1])
        val thumbSection = assertIs<Section>(comps[2])
        assertIs<Thumbnail>(thumbSection.accessory)
        val premiumSection = assertIs<Section>(comps[3])
        assertEquals(ButtonStyle.Premium, assertIs<Button>(premiumSection.accessory).style)
        val overflowSection = assertIs<Section>(comps[4])
        assertIs<OverflowMenu>(overflowSection.accessory)
        assertEquals(2, assertIs<MediaGallery>(comps[5]).items.size)
        assertIs<FileComponent>(comps[6])

        val container = assertIs<Container>(comps[7])
        assertEquals(Colors.CORNFLOWERBLUE, container.accentColor)
        val row = assertIs<ActionRow>(container.components[1])
        assertIs<OverflowMenu>(row.components[3])
        assertIs<Collapsible>(container.components[2])

        assertIs<TextSelectMenu>(assertIs<ActionRow>(comps[8]).components[0])
        assertIs<UserSelectMenu>(assertIs<ActionRow>(comps[9]).components[0])
        assertIs<RoleSelectMenu>(assertIs<ActionRow>(comps[10]).components[0])
        assertIs<MentionableSelectMenu>(assertIs<ActionRow>(comps[11]).components[0])
        assertIs<ChannelSelectMenu>(assertIs<ActionRow>(comps[12]).components[0])

        // Verify all 5 output conversions carry IS_COMPONENTS_V2
        assertTrue(InteractionCommandCallbackDataFlag.IS_COMPONENTS_V2 in builder.toUpdateData().flags)
        assertTrue(InteractionCommandCallbackDataFlag.IS_COMPONENTS_V2 in builder.toPatchWebhookMessage().flags!!)
        assertTrue(InteractionCommandCallbackDataFlag.IS_COMPONENTS_V2 in builder.toFollowUpMessage().flags!!)
        assertEquals(callback.flags.value, builder.toCreateMessage().flags)
    }

    @Test
    fun testModalBuilderAllV2ComponentsWrappedInLabels() {
        val modal = ModalBuilder("modal:all", "All V2 Modal Components").apply {
            text("Intro text")
            shortText("t1", "Short")
            paragraphText("t2", "Long", description = "Details")
            stringSelect("s1", "String Select") { option("A", "a") }
            userSelect("s2", "User Select")
            roleSelect("s3", "Role Select")
            mentionableSelect("s4", "Mentionable Select")
            channelSelect("s5", "Channel Select", channelTypes = listOf(ChannelType.GUILD_TEXT))
            fileUpload("f1", "Upload", fileTypes = listOf("image/png"))
            radioGroup("r1", "Radio") { option("Yes", "yes") }
            checkboxGroup("cg1", "Checkbox Group") { option("Opt 1", "1") }
            checkbox("c1", "Checkbox", default = true)
            colorPicker("cp1", "Color", default = Colors.GREEN)
        }.build()

        assertEquals(13, modal.components.size)
        assertIs<TextDisplay>(modal.components[0])
        assertEquals(TextInputStyle.Short, assertIs<TextInput>(assertIs<Label>(modal.components[1]).component).style)
        assertEquals(TextInputStyle.Paragraph, assertIs<TextInput>(assertIs<Label>(modal.components[2]).component).style)
        assertIs<TextSelectMenu>(assertIs<Label>(modal.components[3]).component)
        assertIs<UserSelectMenu>(assertIs<Label>(modal.components[4]).component)
        assertIs<RoleSelectMenu>(assertIs<Label>(modal.components[5]).component)
        assertIs<MentionableSelectMenu>(assertIs<Label>(modal.components[6]).component)
        assertIs<ChannelSelectMenu>(assertIs<Label>(modal.components[7]).component)
        assertIs<FileUpload>(assertIs<Label>(modal.components[8]).component)
        assertIs<RadioGroup>(assertIs<Label>(modal.components[9]).component)
        assertIs<CheckboxGroup>(assertIs<Label>(modal.components[10]).component)
        assertIs<Checkbox>(assertIs<Label>(modal.components[11]).component)
        assertIs<ColorPicker>(assertIs<Label>(modal.components[12]).component)
    }

    @Test
    fun testMessageBuilderFileAttachments() {
        val report = FileData(Buffer().apply { writeString("hello") }, "report.txt", "text/plain")
        val img = FileData(Buffer().apply { writeString("png") }, "thumb.png", "image/png")

        val builder = MessageBuilder().apply {
            attach(img)
            section {
                text("Attached image")
                thumbnail("attachment://thumb.png")
            }
            file(report, spoiler = true)
        }

        assertEquals(listOf(img, report), builder.attachments)
        val fileComp = assertIs<FileComponent>(builder.buildComponents()[1])
        assertEquals("attachment://report.txt", fileComp.file.url)
        assertTrue(fileComp.spoiler)
    }
}
