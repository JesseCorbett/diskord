package com.jessecorbett.diskord.api.automod

import com.jessecorbett.diskord.internal.client.RestClient
import com.jessecorbett.diskord.util.DiskordInternals
import io.ktor.client.call.body
import io.ktor.client.request.header
import io.ktor.client.request.setBody
import io.ktor.http.encodeURLParameter

@OptIn(DiskordInternals::class)
public class AutoModerationClient(public val guildId: String, client: RestClient) : RestClient by client {

    /**
     * Get a list of all auto moderation rules currently configured for the guild.
     *
     * @return List of [AutoModerationRule]s.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getRules(): List<AutoModerationRule> =
        GET("/guilds/$guildId/auto-moderation/rules").body()

    /**
     * Get a single auto moderation rule.
     *
     * @param ruleId The ID of the rule.
     *
     * @return The [AutoModerationRule].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getRule(ruleId: String): AutoModerationRule =
        GET("/guilds/$guildId/auto-moderation/rules/$ruleId").body()

    /**
     * Create a new auto moderation rule.
     *
     * @param rule The rule definition.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The created [AutoModerationRule].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun createRule(rule: CreateAutoModerationRule, reason: String? = null): AutoModerationRule =
        POST("/guilds/$guildId/auto-moderation/rules", omitNulls = true) {
            if (reason != null) header("X-Audit-Log-Reason", reason.encodeURLParameter(spaceToPlus = false))
            setBody(rule)
        }.body()

    /**
     * Modify an existing auto moderation rule.
     *
     * @param ruleId The ID of the rule to update.
     * @param rule The updated rule definition.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The updated [AutoModerationRule].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateRule(
        ruleId: String,
        rule: PatchAutoModerationRule,
        reason: String? = null
    ): AutoModerationRule =
        PATCH("/guilds/$guildId/auto-moderation/rules/$ruleId", omitNulls = true) {
            if (reason != null) header("X-Audit-Log-Reason", reason.encodeURLParameter(spaceToPlus = false))
            setBody(rule)
        }.body()

    /**
     * Delete an auto moderation rule.
     *
     * @param ruleId The ID of the rule to delete.
     * @param reason The 1-512 character audit log reason.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun deleteRule(ruleId: String, reason: String? = null) {
        DELETE("/guilds/$guildId/auto-moderation/rules/$ruleId") {
            if (reason != null) header("X-Audit-Log-Reason", reason.encodeURLParameter(spaceToPlus = false))
        }.body<Unit>()
    }
}
