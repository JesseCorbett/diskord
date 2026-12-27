package com.jessecorbett.diskord.api.common

import com.jessecorbett.diskord.api.application.AuthorizationInformation
import com.jessecorbett.diskord.api.application.CreateApplicationEmoji
import com.jessecorbett.diskord.api.application.DynamicField
import com.jessecorbett.diskord.api.application.MediaObject
import com.jessecorbett.diskord.api.application.PatchApplicationEmoji
import com.jessecorbett.diskord.api.application.PrimaryProfileData
import com.jessecorbett.diskord.api.application.ProfileData
import com.jessecorbett.diskord.api.application.UpdateApplicationIdentityProfile
import com.jessecorbett.diskord.api.automod.CreateAutoModerationRule
import com.jessecorbett.diskord.api.automod.AutoModerationAction
import com.jessecorbett.diskord.api.automod.AutoModerationActionType
import com.jessecorbett.diskord.api.automod.AutoModerationEventType
import com.jessecorbett.diskord.api.automod.AutoModerationTriggerType
import com.jessecorbett.diskord.api.channel.CreatePoll
import com.jessecorbett.diskord.api.channel.PollAnswerRequest
import com.jessecorbett.diskord.api.global.GatewayBotUrl
import com.jessecorbett.diskord.api.global.PartialGuild
import com.jessecorbett.diskord.api.monetization.CreateTestEntitlement
import com.jessecorbett.diskord.api.monetization.EntitlementOwnerType
import com.jessecorbett.diskord.api.monetization.Subscription
import com.jessecorbett.diskord.api.monetization.SubscriptionStatus
import com.jessecorbett.diskord.api.webhook.CreateWebhookMessage
import com.jessecorbett.diskord.api.webhook.PatchWebhookMessage
import com.jessecorbett.diskord.util.DiskordInternals
import com.jessecorbett.diskord.util.defaultJson
import com.jessecorbett.diskord.util.omitNullsJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(DiskordInternals::class)
class SpecializedModelsSerializationTest {

    @Test
    fun testDynamicFieldPreservesTypeUnderOmitNullsJson() {
        val update = UpdateApplicationIdentityProfile(
            username = "PlayerOne",
            data = ProfileData(
                primary = PrimaryProfileData(season = "Season 3", totalWins = 10),
                dynamic = listOf(
                    DynamicField.StringField("clan", "Alpha"),
                    DynamicField.NumberField("elo", 1850.5),
                    DynamicField.MediaField("badge", MediaObject("https://example.com/badge.png"))
                )
            )
        )

        val encoded = omitNullsJson.encodeToString(UpdateApplicationIdentityProfile.serializer(), update)
        assertTrue(encoded.contains("\"type\":1"))
        assertTrue(encoded.contains("\"type\":2"))
        assertTrue(encoded.contains("\"type\":3"))
        assertFalse(encoded.contains("rank_name"))

        val decoded = defaultJson.decodeFromString(UpdateApplicationIdentityProfile.serializer(), encoded)
        val dynamic = assertNotNull(decoded.data?.dynamic)
        assertEquals(3, dynamic.size)
        assertEquals("Alpha", (dynamic[0] as DynamicField.StringField).value)
        assertEquals(1850.5, (dynamic[1] as DynamicField.NumberField).value)
        assertEquals("https://example.com/badge.png", (dynamic[2] as DynamicField.MediaField).value.url)
    }

    @Test
    fun testApplicationModernFieldsAndTeamMemberWithoutRole() {
        val json = """
            {
              "id": "172150183260323840",
              "name": "Baba O-Riley",
              "icon": null,
              "description": "Test",
              "bot_public": true,
              "bot_require_code_grant": false,
              "verify_key": "abc123",
              "flags": 8192,
              "flags_new": "8192",
              "approximate_user_authorization_count": 42,
              "event_webhooks_url": "https://example.com/events",
              "event_webhooks_status": 2,
              "event_webhooks_types": ["APPLICATION_AUTHORIZED"],
              "guild": {
                "id": "290926798626357260",
                "name": "Support Server",
                "icon": null
              },
              "integration_types_config": {
                "0": {
                  "oauth2_install_params": {
                    "scopes": ["applications.commands", "bot"],
                    "permissions": "2048"
                  }
                }
              },
              "team": {
                "id": "531992624043786253",
                "name": "A team",
                "icon": null,
                "owner_user_id": "511972282709709995",
                "members": [
                  {
                    "membership_state": 2,
                    "team_id": "531992624043786253",
                    "user": {
                      "id": "511972282709709995",
                      "username": "Mr Owner",
                      "discriminator": "0001",
                      "avatar": null
                    }
                  }
                ]
              }
            }
        """.trimIndent()

        val app = defaultJson.decodeFromString(Application.serializer(), json)
        assertEquals("8192", app.flagsNew)
        assertEquals(42, app.approximateUserAuthorizationCount)
        assertEquals(ApplicationEventWebhookStatus.ENABLED, app.eventWebhooksStatus)
        assertEquals(listOf("APPLICATION_AUTHORIZED"), app.eventWebhooksTypes)
        assertEquals("Support Server", app.guild?.name)
        assertNotNull(app.integrationTypesConfig?.get("0")?.oauth2InstallParams)
        assertNull(app.team?.members?.first()?.role)
        assertEquals(TeamMembershipState.ACCEPTED, app.team?.members?.first()?.membershipStateEnum)
    }

    @Test
    fun testChannelFollowerWebhookDeserialization() {
        val json = """
            {
              "type": 2,
              "id": "752831914402115456",
              "name": "Guildy name",
              "avatar": "bb71f469c158984e265093a81b3397fb",
              "channel_id": "561885260615255432",
              "guild_id": "56188498421443265",
              "application_id": null,
              "source_guild": {
                "id": "56188498421476534",
                "name": "Guildy name",
                "icon": "bb71f469c158984e265093a81b3397fb"
              },
              "source_channel": {
                "id": "5618852344134324",
                "name": "announcements"
              }
            }
        """.trimIndent()

        val webhook = defaultJson.decodeFromString(Webhook.serializer(), json)
        assertEquals(WebhookType.CHANNEL_FOLLOWER, webhook.type)
        assertEquals("56188498421476534", webhook.sourceGuild?.id)
        assertNull(webhook.sourceGuild?.userIsOwner)
        assertEquals("announcements", webhook.sourceChannel?.name)
    }

    @Test
    fun testInviteWithPartialGuildChannelFlattenedMetadataAndRoles() {
        val json = """
            {
              "type": 0,
              "code": "0vCdhLbwjZZTWZLD",
              "guild": {
                "id": "165176875973476352",
                "name": "CS:GO Fraggers Only",
                "splash": null,
                "banner": null,
                "description": "Very good description",
                "icon": null,
                "features": ["NEWS", "DISCOVERABLE"],
                "verification_level": 2,
                "vanity_url_code": null,
                "nsfw_level": 0,
                "premium_subscription_count": 5
              },
              "channel": {
                "id": "165176875973476352",
                "name": "illuminati",
                "type": 0
              },
              "target_type": 1,
              "flags": 1,
              "uses": 3,
              "max_uses": 10,
              "max_age": 86400,
              "temporary": false,
              "created_at": "2025-01-01T00:00:00Z",
              "roles": [
                {
                  "id": "999",
                  "name": "VIP",
                  "position": 1,
                  "color": 16711680,
                  "colors": { "primary_color": 16711680 }
                }
              ]
            }
        """.trimIndent()

        val invite = defaultJson.decodeFromString(Invite.serializer(), json)
        assertEquals(InviteType.GUILD, invite.type)
        assertEquals(InviteTargetType.STREAM, invite.targetType)
        assertEquals("CS:GO Fraggers Only", invite.guild?.name)
        assertEquals(ChannelType.GUILD_TEXT, invite.channel?.type)
        assertEquals(3, invite.uses)
        assertEquals(10, invite.maxUses)
        assertEquals(86400, invite.maxAge)
        assertEquals(false, invite.temporary)
        assertEquals("2025-01-01T00:00:00Z", invite.createdAt)
        assertEquals(3, invite.inviteMetadata?.useCount)
        assertEquals(1, invite.roles?.size)
        assertEquals("VIP", invite.roles?.first()?.name)
    }

    @Test
    fun testVoiceRegionWithoutVipAndVoiceStateWithoutSelfVideo() {
        val regionJson = """
            {
              "id": "us-east",
              "name": "US East",
              "optimal": true,
              "deprecated": false,
              "custom": false
            }
        """.trimIndent()
        val region = defaultJson.decodeFromString(VoiceRegion.serializer(), regionJson)
        assertEquals("us-east", region.id)
        @Suppress("DEPRECATION")
        assertFalse(region.vipOnly)

        val stateJson = """
            {
              "channel_id": "157733188964188161",
              "user_id": "80351110224678912",
              "session_id": "90326bd25d71d39b9ef95b299e3872ff",
              "deaf": false,
              "mute": false,
              "self_deaf": false,
              "self_mute": true,
              "suppress": false,
              "request_to_speak_timestamp": null
            }
        """.trimIndent()
        val state = defaultJson.decodeFromString(VoiceState.serializer(), stateJson)
        assertFalse(state.userHasCameraActive)
    }

    @Test
    fun testSessionStartLimitMaxConcurrencyAndPartialGuildCounts() {
        val gatewayJson = """
            {
              "url": "wss://gateway.discord.gg/",
              "shards": 9,
              "session_start_limit": {
                "total": 1000,
                "remaining": 999,
                "reset_after": 14400000,
                "max_concurrency": 16
              }
            }
        """.trimIndent()
        val gw = defaultJson.decodeFromString(GatewayBotUrl.serializer(), gatewayJson)
        assertEquals(16, gw.sessionStartLimit.maxConcurrency)

        val partialGuildJson = """
            {
              "id": "80351110224678912",
              "name": "1337 Krew",
              "icon": "8342729096ea3675442027381ff50dfe",
              "banner": "bb42bdc37653b7cf58c4c8cc622e76cb",
              "owner": true,
              "permissions": "36953089",
              "features": ["COMMUNITY", "BANNER"],
              "approximate_member_count": 3268,
              "approximate_presence_count": 784
            }
        """.trimIndent()
        val guild = defaultJson.decodeFromString(PartialGuild.serializer(), partialGuildJson)
        assertEquals("bb42bdc37653b7cf58c4c8cc622e76cb", guild.bannerHash)
        assertEquals(3268, guild.approximateMemberCount)
        assertEquals(784, guild.approximatePresenceCount)
    }

    @Test
    fun testSubscriptionStatusesAndAuthorizationInfoAndWebhookPoll() {
        assertEquals(0, SubscriptionStatus.ACTIVE.code)
        assertEquals(1, SubscriptionStatus.INACTIVE.code)
        assertEquals(2, SubscriptionStatus.ENDING.code)

        val subJson = """
            {
              "id": "1278078770116427839",
              "user_id": "1088605110638227537",
              "sku_ids": ["1158857122189168803"],
              "entitlement_ids": [],
              "renewal_sku_ids": ["1158857122189168803"],
              "current_period_start": "2024-08-27T19:48:44.406602+00:00",
              "current_period_end": "2024-09-27T19:48:44.406602+00:00",
              "status": 2,
              "canceled_at": "2024-09-01T00:00:00Z"
            }
        """.trimIndent()
        val sub = defaultJson.decodeFromString(Subscription.serializer(), subJson)
        assertEquals(SubscriptionStatus.ENDING, sub.status)
        assertEquals(listOf("1158857122189168803"), sub.renewalSkuIds)

        val authJson = """
            {
              "application": {
                "id": "159799960412356608",
                "name": "AIRHORN SOLUTIONS",
                "icon": "f03590d3eb764081d154a66340ea7d6d",
                "description": "",
                "bot_public": true,
                "bot_require_code_grant": false,
                "verify_key": "c8cde6a3"
              },
              "scopes": ["identify"],
              "expires": "2025-01-23T02:33:17.017000+00:00"
            }
        """.trimIndent()
        val auth = defaultJson.decodeFromString(AuthorizationInformation.serializer(), authJson)
        assertEquals("159799960412356608", auth.application.id)
        assertEquals(listOf("identify"), auth.scopes)

        val createRule = CreateAutoModerationRule(
            name = "Test",
            eventType = AutoModerationEventType.MESSAGE_SEND,
            triggerType = AutoModerationTriggerType.SPAM,
            actions = listOf(AutoModerationAction(AutoModerationActionType.BLOCK_MESSAGE))
        )
        assertFalse(createRule.enabled)

        val testEnt = CreateTestEntitlement("sku1", "guild1", EntitlementOwnerType.GUILD)
        assertEquals(1, testEnt.ownerType)

        val appEmojiJson = omitNullsJson.encodeToString(
            CreateApplicationEmoji.serializer(),
            CreateApplicationEmoji("smile", "data:image/png;base64,abc")
        )
        assertFalse(appEmojiJson.contains("roles"))

        val patchEmojiJson = omitNullsJson.encodeToString(
            PatchApplicationEmoji.serializer(),
            PatchApplicationEmoji("grin")
        )
        assertEquals("""{"name":"grin"}""", patchEmojiJson)

        val poll = CreatePoll(
            question = PollMedia(text = "Lunch?"),
            answers = listOf(PollAnswerRequest(PollMedia(text = "Tacos")))
        )
        val createWebhookJson = omitNullsJson.encodeToString(
            CreateWebhookMessage.serializer(),
            CreateWebhookMessage(poll = poll)
        )
        assertTrue(createWebhookJson.contains("\"poll\""))

        val patchWebhookJson = omitNullsJson.encodeToString(
            PatchWebhookMessage.serializer(),
            PatchWebhookMessage(content = "Updated")
        )
        assertEquals("""{"content":"Updated"}""", patchWebhookJson)
    }
}
