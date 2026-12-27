package com.jessecorbett.diskord.api.onboarding

import com.jessecorbett.diskord.api.common.Emoji
import com.jessecorbett.diskord.internal.CodeEnum
import com.jessecorbett.diskord.internal.CodeEnumSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class GuildOnboarding(
    @SerialName("guild_id") val guildId: String,
    @SerialName("prompts") val prompts: List<OnboardingPrompt>,
    @SerialName("default_channel_ids") val defaultChannelIds: List<String>,
    @SerialName("enabled") val enabled: Boolean,
    @SerialName("mode") val mode: OnboardingMode = OnboardingMode.ONBOARDING_DEFAULT
)

@Serializable
public data class OnboardingPrompt(
    @SerialName("id") val id: String? = null,
    @SerialName("type") val type: PromptType,
    @SerialName("options") val options: List<PromptOption>,
    @SerialName("title") val title: String,
    @SerialName("single_select") val singleSelect: Boolean,
    @SerialName("required") val required: Boolean,
    @SerialName("in_onboarding") val inOnboarding: Boolean
)

@Serializable
public data class PromptOption(
    @SerialName("id") val id: String? = null,
    @SerialName("channel_ids") val channelIds: List<String> = emptyList(),
    @SerialName("role_ids") val roleIds: List<String> = emptyList(),
    @SerialName("emoji") val emoji: Emoji? = null,
    @SerialName("emoji_id") val emojiId: String? = null,
    @SerialName("emoji_name") val emojiName: String? = null,
    @SerialName("emoji_animated") val emojiAnimated: Boolean? = null,
    @SerialName("title") val title: String,
    @SerialName("description") val description: String? = null
)

@Serializable(with = PromptTypeSerializer::class)
public enum class PromptType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    MULTIPLE_CHOICE(0),
    DROPDOWN(1)
}

public class PromptTypeSerializer : CodeEnumSerializer<PromptType>(
    PromptType.UNKNOWN,
    PromptType.entries.toTypedArray()
)

@Serializable(with = OnboardingModeSerializer::class)
public enum class OnboardingMode(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    ONBOARDING_DEFAULT(0),
    ONBOARDING_ADVANCED(1)
}

public class OnboardingModeSerializer : CodeEnumSerializer<OnboardingMode>(
    OnboardingMode.UNKNOWN,
    OnboardingMode.entries.toTypedArray()
)

@Serializable
public data class PatchGuildOnboarding(
    @SerialName("prompts") val prompts: List<OnboardingPrompt>? = null,
    @SerialName("default_channel_ids") val defaultChannelIds: List<String>? = null,
    @SerialName("enabled") val enabled: Boolean? = null,
    @SerialName("mode") val mode: OnboardingMode? = null
)

public typealias ModifyGuildOnboarding = PatchGuildOnboarding

