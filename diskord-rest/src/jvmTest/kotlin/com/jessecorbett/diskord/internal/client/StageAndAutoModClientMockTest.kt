package com.jessecorbett.diskord.internal.client

import com.jessecorbett.diskord.api.DiscordUserType
import com.jessecorbett.diskord.api.automod.ActionMetadata
import com.jessecorbett.diskord.api.automod.AutoModerationAction
import com.jessecorbett.diskord.api.automod.AutoModerationActionType
import com.jessecorbett.diskord.api.automod.AutoModerationClient
import com.jessecorbett.diskord.api.automod.AutoModerationEventType
import com.jessecorbett.diskord.api.automod.AutoModerationTriggerType
import com.jessecorbett.diskord.api.automod.CreateAutoModerationRule
import com.jessecorbett.diskord.api.automod.PatchAutoModerationRule
import com.jessecorbett.diskord.api.automod.TriggerMetadata
import com.jessecorbett.diskord.api.stage.CreateStageInstance
import com.jessecorbett.diskord.api.stage.PatchStageInstance
import com.jessecorbett.diskord.api.stage.StageInstanceClient
import io.ktor.client.engine.mock.*
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class StageAndAutoModClientMockTest {

    @Test
    fun testStageInstanceOmitsNullsAndEncodesReason() = runTest {
        val sampleStageJson = """
            {
                "id": "st_1",
                "guild_id": "g_1",
                "channel_id": "c_1",
                "topic": "Live Q&A",
                "privacy_level": 2,
                "discoverable_disabled": true,
                "guild_scheduled_event_id": null
            }
        """.trimIndent()

        var requestBody: String? = null
        var auditReason: String? = null

        val engine = MockEngine { request ->
            requestBody = request.body.toByteArray().decodeToString()
            auditReason = request.headers["X-Audit-Log-Reason"]
            respond(
                content = sampleStageJson,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val stageClient = StageInstanceClient(restClient)

        stageClient.createStageInstance(CreateStageInstance(channelId = "c_1", topic = "Live Q&A"), reason = "Start show")
        assertFalse(requestBody!!.contains("guild_scheduled_event_id"))
        assertEquals("Start%20show", auditReason)

        stageClient.updateStageInstance("c_1", PatchStageInstance(topic = "Updated Q&A"), reason = "Rename topic")
        assertEquals("""{"topic":"Updated Q&A"}""", requestBody)
        assertEquals("Rename%20topic", auditReason)
    }

    @Test
    fun testAutoModerationOmitsNullsAndEncodesReason() = runTest {
        val sampleRuleJson = """
            {
                "id": "r_1",
                "guild_id": "g_1",
                "name": "No Spam",
                "creator_id": "u_1",
                "event_type": 1,
                "trigger_type": 1,
                "trigger_metadata": { "keyword_filter": ["spam"] },
                "actions": [{ "type": 1 }],
                "enabled": false,
                "exempt_roles": [],
                "exempt_channels": []
            }
        """.trimIndent()

        var requestBody: String? = null
        var auditReason: String? = null

        val engine = MockEngine { request ->
            requestBody = request.body.toByteArray().decodeToString()
            auditReason = request.headers["X-Audit-Log-Reason"]
            respond(
                content = sampleRuleJson,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val restClient = DefaultRestClient(DiscordUserType.BOT, "token", engine = engine)
        val automodClient = AutoModerationClient("g_1", restClient)

        automodClient.createRule(
            CreateAutoModerationRule(
                name = "No Spam",
                eventType = AutoModerationEventType.MESSAGE_SEND,
                triggerType = AutoModerationTriggerType.KEYWORD,
                triggerMetadata = TriggerMetadata(keywordFilter = listOf("spam")),
                actions = listOf(AutoModerationAction(AutoModerationActionType.BLOCK_MESSAGE, ActionMetadata(customMessage = "Blocked")))
            ),
            reason = "Anti spam rule"
        )
        assertFalse(requestBody!!.contains("duration_seconds"))
        assertFalse(requestBody!!.contains("mention_total_limit"))
        assertEquals("Anti%20spam%20rule", auditReason)

        automodClient.updateRule("r_1", PatchAutoModerationRule(enabled = true), reason = "Enable rule")
        assertEquals("""{"enabled":true}""", requestBody)
        assertEquals("Enable%20rule", auditReason)
    }
}
