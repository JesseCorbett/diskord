package com.jessecorbett.diskord.api.common

import com.jessecorbett.diskord.api.automod.AutoModerationActionType
import com.jessecorbett.diskord.api.automod.AutoModerationEventType
import com.jessecorbett.diskord.api.automod.AutoModerationRule
import com.jessecorbett.diskord.api.automod.AutoModerationTriggerType
import com.jessecorbett.diskord.api.event.GuildScheduledEvent
import com.jessecorbett.diskord.api.event.GuildScheduledEventEntityType
import com.jessecorbett.diskord.api.event.GuildScheduledEventPrivacyLevel
import com.jessecorbett.diskord.api.event.GuildScheduledEventStatus
import com.jessecorbett.diskord.api.monetization.Entitlement
import com.jessecorbett.diskord.api.monetization.EntitlementType
import com.jessecorbett.diskord.api.monetization.Sku
import com.jessecorbett.diskord.api.monetization.SkuType
import com.jessecorbett.diskord.util.defaultJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class ModernApiSerializationTest {

    @Test
    fun testGuildMemberWithTimeoutAndAvatar() {
        val json = """
            {
                "nick": "Cool Nickname",
                "avatar": "guild_avatar_hash",
                "banner": "guild_banner_hash",
                "roles": ["111", "222"],
                "joined_at": "2024-01-01T00:00:00Z",
                "deaf": false,
                "mute": false,
                "flags": 2,
                "communication_disabled_until": "2024-01-02T00:00:00Z"
            }
        """.trimIndent()

        val member = defaultJson.decodeFromString(GuildMember.serializer(), json)
        assertEquals("Cool Nickname", member.nickname)
        assertEquals("guild_avatar_hash", member.avatar)
        assertEquals("guild_banner_hash", member.banner)
        assertEquals(2, member.flags)
        assertEquals("2024-01-02T00:00:00Z", member.communicationDisabledUntil)
    }

    @Test
    fun testAutoModerationRuleDeserialization() {
        val json = """
            {
                "id": "10001",
                "guild_id": "20002",
                "name": "Block Bad Words",
                "creator_id": "30003",
                "event_type": 1,
                "trigger_type": 1,
                "trigger_metadata": {
                    "keyword_filter": ["badword1", "badword2"]
                },
                "actions": [
                    {
                        "type": 1
                    }
                ],
                "enabled": true,
                "exempt_roles": [],
                "exempt_channels": []
            }
        """.trimIndent()

        val rule = defaultJson.decodeFromString(AutoModerationRule.serializer(), json)
        assertEquals("10001", rule.id)
        assertEquals(AutoModerationEventType.MESSAGE_SEND, rule.eventType)
        assertEquals(AutoModerationTriggerType.KEYWORD, rule.triggerType)
        assertEquals(listOf("badword1", "badword2"), rule.triggerMetadata?.keywordFilter)
        assertEquals(AutoModerationActionType.BLOCK_MESSAGE, rule.actions.first().type)
    }

    @Test
    fun testScheduledEventDeserialization() {
        val json = """
            {
                "id": "40001",
                "guild_id": "20002",
                "name": "Community Night",
                "scheduled_start_time": "2024-05-01T20:00:00Z",
                "privacy_level": 2,
                "status": 1,
                "entity_type": 3,
                "entity_metadata": {
                    "location": "https://meet.example.com"
                }
            }
        """.trimIndent()

        val event = defaultJson.decodeFromString(GuildScheduledEvent.serializer(), json)
        assertEquals("Community Night", event.name)
        assertEquals(GuildScheduledEventPrivacyLevel.GUILD_ONLY, event.privacyLevel)
        assertEquals(GuildScheduledEventStatus.SCHEDULED, event.status)
        assertEquals(GuildScheduledEventEntityType.EXTERNAL, event.entityType)
        assertEquals("https://meet.example.com", event.entityMetadata?.location)
    }

    @Test
    fun testEntitlementAndSkuDeserialization() {
        val entitlementJson = """
            {
                "id": "50001",
                "sku_id": "60001",
                "application_id": "70001",
                "user_id": "80001",
                "type": 8,
                "deleted": false
            }
        """.trimIndent()

        val entitlement = defaultJson.decodeFromString(Entitlement.serializer(), entitlementJson)
        assertEquals("50001", entitlement.id)
        assertEquals(EntitlementType.APPLICATION_SUBSCRIPTION, entitlement.type)

        val skuJson = """
            {
                "id": "60001",
                "type": 5,
                "application_id": "70001",
                "name": "Pro Tier",
                "slug": "pro-tier",
                "flags": 0
            }
        """.trimIndent()

        val sku = defaultJson.decodeFromString(Sku.serializer(), skuJson)
        assertEquals("Pro Tier", sku.name)
        assertEquals(SkuType.SUBSCRIPTION, sku.type)
    }

    @Test
    fun testPollDeserialization() {
        val json = """
            {
                "question": {
                    "text": "What is your favorite pet?"
                },
                "answers": [
                    {
                        "answer_id": 1,
                        "poll_media": {
                            "text": "Cats"
                        }
                    },
                    {
                        "answer_id": 2,
                        "poll_media": {
                            "text": "Dogs"
                        }
                    }
                ],
                "allow_multiselect": false,
                "layout_type": 1
            }
        """.trimIndent()

        val poll = defaultJson.decodeFromString(Poll.serializer(), json)
        assertEquals("What is your favorite pet?", poll.question.text)
        assertEquals(2, poll.answers.size)
        assertEquals("Cats", poll.answers[0].pollMedia.text)
        assertEquals("Dogs", poll.answers[1].pollMedia.text)
    }
}
