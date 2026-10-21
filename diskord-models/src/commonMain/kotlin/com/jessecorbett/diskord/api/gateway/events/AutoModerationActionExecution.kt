package com.jessecorbett.diskord.api.gateway.events

import com.jessecorbett.diskord.api.automod.AutoModerationAction
import com.jessecorbett.diskord.api.automod.AutoModerationTriggerType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class AutoModerationActionExecution(
    @SerialName("guild_id") val guildId: String,
    @SerialName("action") val action: AutoModerationAction,
    @SerialName("rule_id") val ruleId: String,
    @SerialName("rule_trigger_type") val ruleTriggerType: AutoModerationTriggerType,
    @SerialName("user_id") val userId: String,
    @SerialName("channel_id") val channelId: String? = null,
    @SerialName("message_id") val messageId: String? = null,
    @SerialName("alert_system_message_id") val alertSystemMessageId: String? = null,
    @SerialName("content") val content: String = "",
    @SerialName("matched_keyword") val matchedKeyword: String? = null,
    @SerialName("matched_content") val matchedContent: String? = null
)
