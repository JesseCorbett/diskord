package com.jessecorbett.diskord.api.common

import com.jessecorbett.diskord.api.channel.ActiveThreads
import com.jessecorbett.diskord.api.channel.Embed
import com.jessecorbett.diskord.api.channel.EmbedFlag
import com.jessecorbett.diskord.api.common.audit.AuditLog
import com.jessecorbett.diskord.api.common.audit.AuditLogActionType
import com.jessecorbett.diskord.api.common.audit.ChannelPositionUpdateEntry
import com.jessecorbett.diskord.api.common.audit.MemberBanAddEntry
import com.jessecorbett.diskord.api.common.audit.RolePositionUpdateEntry
import com.jessecorbett.diskord.api.common.audit.VoiceChannelStatusCreateEntry
import com.jessecorbett.diskord.util.defaultJson
import com.jessecorbett.diskord.util.omitNullsJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CoreModelsSerializationTest {

    @Test
    fun testTemplateDeserializationWithPlaceholderIntegerIds() {
        val json = """
            {
                "code": "hgM48av5Q69A",
                "name": "Friends",
                "description": "",
                "usage_count": 42,
                "creator_id": "132837293881950208",
                "creator": {
                    "id": "132837293881950208",
                    "username": "hoges",
                    "avatar": null,
                    "discriminator": "0001"
                },
                "created_at": "2020-04-02T21:10:38+00:00",
                "updated_at": "2020-05-01T17:57:38+00:00",
                "source_guild_id": "678070694164299796",
                "serialized_source_guild": {
                    "name": "Friends",
                    "description": null,
                    "verification_level": 0,
                    "default_message_notifications": 0,
                    "explicit_content_filter": 0,
                    "preferred_locale": "en-US",
                    "afk_timeout": 300,
                    "roles": [
                        {
                            "id": 0,
                            "name": "@everyone",
                            "permissions": 104324689,
                            "color": 0,
                            "hoist": false,
                            "mentionable": false
                        }
                    ],
                    "channels": [
                        {
                            "id": 1,
                            "type": 0,
                            "name": "general",
                            "position": 0
                        }
                    ],
                    "system_channel_id": 1,
                    "system_channel_flags": 0,
                    "icon_hash": null
                },
                "is_dirty": null
            }
        """.trimIndent()

        val template = defaultJson.decodeFromString(Template.serializer(), json)
        assertEquals("hgM48av5Q69A", template.code)
        assertEquals("Friends", template.guildSnapshot.name)
        assertEquals("0", template.guildSnapshot.roles.first().id)
        assertEquals(104324689L, template.guildSnapshot.roles.first().permissions.value)
        assertEquals("1", template.guildSnapshot.channels.first().id)
    }

    @Test
    fun testBotGuildIntegrationAndWidgetAndStickerPack() {
        val botIntegrationJson = """
            {
                "id": "111",
                "name": "MyBot",
                "type": "discord",
                "enabled": true,
                "account": {"id": "222", "name": "MyBot"},
                "application": {
                    "id": "333",
                    "name": "MyBot",
                    "icon": null,
                    "description": "A cool bot"
                },
                "scopes": ["bot", "applications.commands"]
            }
        """.trimIndent()

        val integration = defaultJson.decodeFromString(GuildIntegration.serializer(), botIntegrationJson)
        assertNull(integration.syncing)
        assertNull(integration.roleId)
        assertEquals(listOf("bot", "applications.commands"), integration.scopes)
        assertNull(integration.application?.botUser)

        val widget = defaultJson.decodeFromString(GuildWidget.serializer(), """{"enabled": false, "channel_id": null}""")
        assertFalse(widget.enabled)
        assertNull(widget.channelId)

        val packJson = """
            {
                "id": "847199849233514549",
                "stickers": [],
                "name": "Wumpus",
                "sku_id": "847199849233514547",
                "description": "Say hello!"
            }
        """.trimIndent()
        val pack = defaultJson.decodeFromString(StickerPack.serializer(), packJson)
        assertNull(pack.bannerAssetId)
    }

    @Test
    fun testGroupDmUnknownChannelAndGuestMember() {
        val groupDmJson = """
            {
                "id": "319674150115710528",
                "type": 3,
                "name": null,
                "icon": null,
                "recipients": []
            }
        """.trimIndent()
        val groupDm = defaultJson.decodeFromString(Channel.serializer(), groupDmJson)
        assertTrue(groupDm is GroupDMChannel)
        assertNull(groupDm.name)

        val futureChannel = defaultJson.decodeFromString(Channel.serializer(), """{"id": "99", "type": 99}""")
        assertTrue(futureChannel is UnknownChannel)
        assertEquals("99", futureChannel.id)

        val guestMemberJson = """
            {
                "roles": [],
                "joined_at": null,
                "flags": 16
            }
        """.trimIndent()
        val guest = defaultJson.decodeFromString(GuildMember.serializer(), guestMemberJson)
        assertNull(guest.joinedAt)
        assertTrue(GuildMemberFlag.IS_GUEST in guest.memberFlags)

        val activeThreads = defaultJson.decodeFromString(ActiveThreads.serializer(), """{"threads": [], "members": []}""")
        assertFalse(activeThreads.hasMore)
    }

    @Test
    fun testAuditLogEntriesWithoutChangesAndActionTypeCode() {
        assertEquals("22", defaultJson.encodeToString(AuditLogActionType.serializer(), AuditLogActionType.MEMBER_BAN_ADD))
        val auditJson = """
            {
                "audit_log_entries": [
                    {
                        "id": "1",
                        "target_id": "2",
                        "user_id": "3",
                        "action_type": 22
                    },
                    {
                        "id": "2",
                        "target_id": null,
                        "action_type": 16,
                        "options": {"count": "4"}
                    },
                    {
                        "id": "3",
                        "target_id": null,
                        "action_type": 33,
                        "options": {"count": "2"}
                    },
                    {
                        "id": "4",
                        "target_id": "5",
                        "action_type": 192,
                        "options": {"channel_id": "5", "status": "Gaming"}
                    }
                ]
            }
        """.trimIndent()
        val log = defaultJson.decodeFromString(AuditLog.serializer(), auditJson)
        assertEquals(4, log.entries.size)
        assertTrue(log.entries[0] is MemberBanAddEntry)
        assertEquals("4", (log.entries[1] as ChannelPositionUpdateEntry).options?.count)
        assertEquals("2", (log.entries[2] as RolePositionUpdateEntry).options?.count)
        assertEquals("Gaming", (log.entries[3] as VoiceChannelStatusCreateEntry).options?.status)
    }

    @Test
    fun testMessageNewFieldsAttachmentAndEmbedAndOmitNullsExplicitNulls() {
        val msgJson = """
            {
                "id": "m1",
                "channel_id": "c1",
                "channel_type": 0,
                "author": {"id": "u1", "username": "bot", "discriminator": "0", "avatar": null},
                "actor": {"id": "u2", "username": "inviter", "discriminator": "0", "avatar": null},
                "content": "",
                "timestamp": "2026-01-01T00:00:00Z",
                "tts": false,
                "mention_everyone": false,
                "pinned": false,
                "type": 0,
                "flags": 32768,
                "shared_client_theme": {
                    "colors": ["5865F2"],
                    "gradient_angle": 90,
                    "base_mix": 50,
                    "base_theme": 1
                },
                "attachments": [
                    {
                        "id": "a1",
                        "filename": "voice.ogg",
                        "size": 1234,
                        "url": "https://cdn.discordapp.com/a1",
                        "proxy_url": "https://media.discordapp.net/a1",
                        "duration_secs": 4.2,
                        "waveform": "AAAA",
                        "flags": 8
                    }
                ],
                "embeds": [
                    {
                        "type": "audio",
                        "flags": 16,
                        "audio": {"url": "https://example.com/a.mp3", "content_type": "audio/mpeg"},
                        "video": {"height": 720, "width": 1280},
                        "fields": [{"name": "k", "value": "v"}]
                    }
                ]
            }
        """.trimIndent()

        val msg = defaultJson.decodeFromString(Message.serializer(), msgJson)
        assertEquals(ChannelType.GUILD_TEXT, msg.channelType)
        assertEquals("u2", msg.actor?.id)
        assertTrue(MessageFlag.IS_COMPONENTS_V2 in msg.messageFlags)
        assertEquals(BaseThemeType.DARK, msg.sharedClientTheme?.baseTheme)
        assertTrue(AttachmentFlag.IS_SPOILER in msg.attachments.first().attachmentFlags)
        assertEquals(4.2, msg.attachments.first().durationSecs)
        val embed: Embed = msg.embeds.first()
        assertEquals("https://example.com/a.mp3", embed.audio?.url)
        assertTrue(EmbedFlag.CONTAINS_EXPLICIT_CONTENT in embed.embedFlags)
        assertFalse(embed.fields.first().inline)

        // Verify omitNullsJson omits explicit nulls as well as defaults
        val serialized = omitNullsJson.encodeToString(VoiceChannelStatus.serializer(), VoiceChannelStatus(null))
        assertEquals("{}", serialized)
    }
}
