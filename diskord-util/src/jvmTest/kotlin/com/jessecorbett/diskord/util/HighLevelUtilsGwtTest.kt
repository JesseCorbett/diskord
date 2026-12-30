package com.jessecorbett.diskord.util

import com.jessecorbett.diskord.api.DiscordUserType
import com.jessecorbett.diskord.api.channel.ChannelClient
import com.jessecorbett.diskord.api.common.GuildMember
import com.jessecorbett.diskord.api.common.GuildTextChannel
import com.jessecorbett.diskord.api.common.Message
import com.jessecorbett.diskord.api.common.User
import com.jessecorbett.diskord.api.guild.GuildClient
import com.jessecorbett.diskord.api.interaction.CreateCommand
import com.jessecorbett.diskord.api.interaction.command.Command
import com.jessecorbett.diskord.api.interaction.command.CommandOption
import com.jessecorbett.diskord.api.interaction.command.CommandType
import com.jessecorbett.diskord.api.interaction.command.EntryPointCommandHandlerType
import com.jessecorbett.diskord.internal.client.DefaultRestClient
import com.jessecorbett.diskord.util.interaction.InteractionDeclarationBuilder
import com.jessecorbett.diskord.util.interaction.matches
import com.jessecorbett.diskord.util.interaction.toPatch
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class HighLevelUtilsGwtTest {

    @Test
    fun givenDiscordSnowflake_whenExtractingTimestampAndShard_thenValuesMatchDiscordFormula() {
        // Given
        val snowflake = "175928847299117063" // 2016-04-30T11:18:25.796Z
        val instant = Instant.fromEpochMilliseconds(1_462_015_105_796L)

        // When
        val extractedFromString = snowflake.snowflakeTimestamp()
        val extractedFromLong = snowflake.toLong().snowflakeTimestamp()
        val roundTripped = instant.toSnowflake().snowflakeTimestamp()
        val shardId = shardIdForGuild(snowflake, shardCount = 4)

        // Then
        assertEquals(instant, extractedFromString)
        assertEquals(instant, extractedFromLong)
        assertEquals(instant, roundTripped)
        assertEquals(((snowflake.toULong() shr 22) % 4uL).toInt(), shardId)
    }

    @Test
    fun givenMarkdownAndEntityInputs_whenUsingFormattingHelpers_thenValidDiscordSyntaxIsReturned() {
        // Given
        val user = User(id = "10", username = "jesse", discriminator = "0", displayName = "Jesse C.")
        val member = GuildMember(user = user, nickname = "Admin Jesse", roleIds = emptyList())
        val channel = GuildTextChannel(id = "20", guildId = "30", position = 0, name = "general", lastMessageId = null)
        val guildMsg = Message(id = "40", channelId = "20", guildId = "30", author = user, content = "hi", sentAt = "2026-01-01T00:00:00Z", isTTS = false, mentionsEveryone = false, isPinned = false, type = com.jessecorbett.diskord.api.common.MessageType.DEFAULT)
        val dmMsg = guildMsg.copy(guildId = null)

        // When / Then
        assertEquals("<#20>", "20".toChannelMention())
        assertEquals("<#20>", channel.mention)
        assertEquals("</ping:99>", toSlashCommandMention("ping", "99"))
        assertEquals("[Docs](https://example.com)", "Docs".toMaskedLink("https://example.com"))
        assertEquals("> line1\n> line2", "line1\nline2".withQuote())
        assertEquals(">>> multi\nline", "multi\nline".withBlockQuote())
        assertEquals("-# small note", "small note".withSubtext())
        assertEquals("""\*bold\* \_under\_""", "*bold* _under_".escapeMarkdown())
        assertEquals("https://discord.com/channels/30/20/40", guildMsg.jumpUrl)
        assertEquals("https://discord.com/channels/@me/20/40", dmMsg.jumpUrl)
        assertEquals("Jesse C.", user.effectiveName)
        assertEquals("Admin Jesse", member.effectiveName)
    }

    @Test
    fun givenInstant_whenFormattingTimestampsWithDefaultAndShortFormats_thenExpectedDiscordTagsReturned() {
        // Given
        val instant = Instant.fromEpochSeconds(1_700_000_000L)

        // When / Then
        assertEquals("<t:1700000000:R>", timestamp(instant))
        assertEquals("<t:1700000000:s>", instant.toTimestamp(TimestampFormat.SHORT_DATE_SHORT_TIME))
        assertEquals("<t:1700000000:S>", instant.toTimestamp(TimestampFormat.SHORT_DATE_MEDIUM_TIME))
    }

    @Test
    fun givenStringAndTempFile_whenConvertedToFileData_thenReplayableBytesMatch() {
        // Given
        val temp = File.createTempFile("diskord-test-", ".txt").apply {
            writeText("file-body")
            deleteOnExit()
        }

        // When
        val fromString = "inline-text".toFileData("note.txt")
        val fromFile = temp.toFileData("text/plain")

        // Then
        assertEquals("note.txt", fromString.filename)
        assertEquals("text/plain; charset=utf-8", fromString.contentType)
        assertEquals("inline-text", fromString.readBytesReplayable().decodeToString())
        assertEquals("inline-text", fromString.readBytesReplayable().decodeToString())
        assertEquals("file-body", fromFile.readBytesReplayable().decodeToString())
    }

    @Test
    fun givenLocalizedAndPrimaryEntryPointCommands_whenComparing_thenReadOnlyFieldsIgnoredAndHandlerCompared() {
        // Given
        val declaredOption = CommandOption.fromOption(
            CommandOption.StringOption(
                name = "query",
                localizedNames = mapOf("es-ES" to "consulta"),
                description = "Search",
                localizedDescriptions = mapOf("es-ES" to "Buscar")
            )
        )
        val existingOption = declaredOption.copy(nameLocalized = "consulta", descriptionLocalized = "Buscar")
        val declared = CreateCommand(
            name = "launch",
            description = "Launch activity",
            type = CommandType.PrimaryEntryPoint,
            handler = EntryPointCommandHandlerType.APP_HANDLER,
            options = listOf(declaredOption)
        )
        val existing = Command(
            id = "c1",
            applicationId = "a1",
            name = "launch",
            description = "Launch activity",
            type = CommandType.PrimaryEntryPoint,
            handler = EntryPointCommandHandlerType.APP_HANDLER,
            options = listOf(existingOption),
            version = "1"
        )

        // When / Then
        assertTrue(existing.matches(declared))
        assertEquals(EntryPointCommandHandlerType.APP_HANDLER, declared.toPatch().handler)
        assertFalse(existing.copy(handler = EntryPointCommandHandlerType.DISCORD_LAUNCH_ACTIVITY).matches(declared))
    }

    @Test
    fun givenInteractionDeclarationsDsl_whenConfiguredForGlobalAndGuild_thenScopesArePopulated() {
        // Given / When
        val decl = InteractionDeclarationBuilder().apply {
            global {
                command(CreateCommand(name = "ping", description = "Ping"))
            }
            guild("g-1") {
                command(CreateCommand(name = "admin", description = "Admin"))
            }
        }.build()

        // Then
        assertEquals(listOf("ping"), decl.globalCommands.map { it.name })
        assertEquals(listOf("admin"), decl.guildCommands["g-1"]?.map { it.name })
        assertTrue(decl.syncGlobalScope)
    }

    @Test
    fun givenPaginatedChannelAndGuildResponses_whenCollectingFlows_thenAllPagesAreEmitted() = runBlocking {
        // Given
        var messagePages = 0
        var memberPages = 0
        val engine = MockEngine { request ->
            val path = request.url.encodedPathAndQuery
            when {
                path.contains("/channels/c1/messages") -> {
                    messagePages++
                    val body = if (messagePages == 1) {
                        """[
                            {"id":"200","channel_id":"c1","author":{"id":"u1","username":"a","discriminator":"0"},"content":"m2","timestamp":"2026-01-01T00:00:00Z","tts":false,"mention_everyone":false,"pinned":false,"type":0},
                            {"id":"199","channel_id":"c1","author":{"id":"u1","username":"a","discriminator":"0"},"content":"m1","timestamp":"2026-01-01T00:00:00Z","tts":false,"mention_everyone":false,"pinned":false,"type":0}
                        ]"""
                    } else {
                        """[
                            {"id":"100","channel_id":"c1","author":{"id":"u1","username":"a","discriminator":"0"},"content":"m0","timestamp":"2026-01-01T00:00:00Z","tts":false,"mention_everyone":false,"pinned":false,"type":0}
                        ]"""
                    }
                    respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
                }
                path.contains("/guilds/g1/members") -> {
                    memberPages++
                    val body = if (memberPages == 1) {
                        """[{"user":{"id":"1","username":"u1","discriminator":"0"},"roles":[]},{"user":{"id":"2","username":"u2","discriminator":"0"},"roles":[]}]"""
                    } else {
                        """[{"user":{"id":"3","username":"u3","discriminator":"0"},"roles":[]}]"""
                    }
                    respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
                }
                else -> respond("[]", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
            }
        }
        val rest = DefaultRestClient(DiscordUserType.BOT, "tok", engine = engine)

        // When
        val messages = ChannelClient("c1", rest).getMessagesFlow(pageSize = 2).toList()
        val members = GuildClient("g1", rest).getMembersFlow(pageSize = 2).toList()
        rest.close()

        // Then
        assertEquals(listOf("200", "199", "100"), messages.map { it.id })
        assertEquals(listOf("1", "2", "3"), members.map { it.user?.id })
    }
}
