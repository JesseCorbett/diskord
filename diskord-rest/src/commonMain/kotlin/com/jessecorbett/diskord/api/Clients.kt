package com.jessecorbett.diskord.api

import com.jessecorbett.diskord.api.application.ApplicationClient
import com.jessecorbett.diskord.api.automod.AutoModerationClient
import com.jessecorbett.diskord.api.channel.ChannelClient
import com.jessecorbett.diskord.api.event.GuildScheduledEventClient
import com.jessecorbett.diskord.api.global.GlobalClient
import com.jessecorbett.diskord.api.guild.GuildClient
import com.jessecorbett.diskord.api.interaction.CommandClient
import com.jessecorbett.diskord.api.interaction.InteractionClient
import com.jessecorbett.diskord.api.invite.InviteClient
import com.jessecorbett.diskord.api.lobby.LobbyClient
import com.jessecorbett.diskord.api.monetization.EntitlementClient
import com.jessecorbett.diskord.api.monetization.SubscriptionClient
import com.jessecorbett.diskord.api.soundboard.SoundboardClient
import com.jessecorbett.diskord.api.stage.StageInstanceClient
import com.jessecorbett.diskord.api.template.TemplateClient
import com.jessecorbett.diskord.api.user.UserClient
import com.jessecorbett.diskord.api.webhook.WebhookClient
import com.jessecorbett.diskord.internal.client.RestClient

/**
 * Creates a [GlobalClient] using this [RestClient].
 */
public fun RestClient.global(): GlobalClient = GlobalClient(this)

/**
 * Creates a [ChannelClient] using this [RestClient].
 */
public fun RestClient.channel(channelId: String): ChannelClient = ChannelClient(channelId, this)

/**
 * Creates a [GuildClient] using this [RestClient].
 */
public fun RestClient.guild(guildId: String): GuildClient = GuildClient(guildId, this)

/**
 * Creates a [UserClient] using this [RestClient].
 */
public fun RestClient.user(userId: String = "@me"): UserClient = UserClient(userId, this)

/**
 * Creates an [ApplicationClient] using this [RestClient].
 */
public fun RestClient.application(applicationId: String = "@me"): ApplicationClient = ApplicationClient(applicationId, this)

/**
 * Creates a [CommandClient] using this [RestClient].
 */
public fun RestClient.command(applicationId: String): CommandClient = CommandClient(applicationId, this)

/**
 * Creates an [InteractionClient] using this [RestClient].
 */
public fun RestClient.interaction(applicationId: String, interactionToken: String): InteractionClient =
    InteractionClient(applicationId, interactionToken, this)

/**
 * Creates an [InviteClient] using this [RestClient].
 */
public fun RestClient.invite(inviteCode: String): InviteClient = InviteClient(inviteCode, this)

/**
 * Creates a [WebhookClient] using this [RestClient].
 */
public fun RestClient.webhook(webhookId: String): WebhookClient =
    WebhookClient(webhookId, this)

/**
 * Creates a [StageInstanceClient] using this [RestClient].
 */
public fun RestClient.stageInstance(): StageInstanceClient = StageInstanceClient(this)

/**
 * Creates a [TemplateClient] using this [RestClient].
 */
public fun RestClient.template(templateCode: String): TemplateClient = TemplateClient(templateCode, this)

/**
 * Creates an [EntitlementClient] using this [RestClient].
 */
public fun RestClient.entitlement(applicationId: String): EntitlementClient = EntitlementClient(applicationId, this)

/**
 * Creates a [SubscriptionClient] using this [RestClient].
 */
public fun RestClient.subscription(skuId: String): SubscriptionClient = SubscriptionClient(skuId, this)

/**
 * Creates a [SoundboardClient] using this [RestClient].
 */
public fun RestClient.soundboard(): SoundboardClient = SoundboardClient(this)

/**
 * Creates a [LobbyClient] using this [RestClient].
 */
public fun RestClient.lobby(): LobbyClient = LobbyClient(this)

/**
 * Creates an [AutoModerationClient] using this [RestClient].
 */
public fun RestClient.autoModeration(guildId: String): AutoModerationClient = AutoModerationClient(guildId, this)

/**
 * Creates a [GuildScheduledEventClient] using this [RestClient].
 */
public fun RestClient.scheduledEvents(guildId: String): GuildScheduledEventClient = GuildScheduledEventClient(guildId, this)
