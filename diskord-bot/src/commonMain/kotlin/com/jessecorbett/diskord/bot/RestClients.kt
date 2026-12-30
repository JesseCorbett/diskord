package com.jessecorbett.diskord.bot

import com.jessecorbett.diskord.api.application.ApplicationClient
import com.jessecorbett.diskord.api.automod.AutoModerationClient
import com.jessecorbett.diskord.api.channel.ChannelClient
import com.jessecorbett.diskord.api.common.Message
import com.jessecorbett.diskord.api.common.MessageReference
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
import com.jessecorbett.diskord.bot.message.MessageBuilder
import com.jessecorbett.diskord.internal.client.RestClient

/**
 * Shared REST client factory access mixed into [DiskordBot], [com.jessecorbett.diskord.bot.events.BotEvents],
 * and [com.jessecorbett.diskord.bot.interaction.InteractionResponder].
 */
public interface RestClients {
    public val rest: RestClient

    public fun global(): GlobalClient = GlobalClient(rest)
    public fun channel(channelId: String): ChannelClient = ChannelClient(channelId, rest)
    public fun guild(guildId: String): GuildClient = GuildClient(guildId, rest)
    public fun user(userId: String = "@me"): UserClient = UserClient(userId, rest)
    public fun webhook(webhookId: String): WebhookClient = WebhookClient(webhookId, rest)
    public fun application(applicationId: String = "@me"): ApplicationClient = ApplicationClient(applicationId, rest)
    public fun commands(applicationId: String): CommandClient = CommandClient(applicationId, rest)
    public fun interaction(applicationId: String, interactionToken: String): InteractionClient =
        InteractionClient(applicationId, interactionToken, rest)
    public fun invite(inviteCode: String): InviteClient = InviteClient(inviteCode, rest)
    public fun template(templateCode: String): TemplateClient = TemplateClient(templateCode, rest)
    public fun stageInstance(): StageInstanceClient = StageInstanceClient(rest)
    public fun soundboard(): SoundboardClient = SoundboardClient(rest)
    public fun lobby(): LobbyClient = LobbyClient(rest)
    public fun autoModeration(guildId: String): AutoModerationClient = AutoModerationClient(guildId, rest)
    public fun scheduledEvent(guildId: String): GuildScheduledEventClient = GuildScheduledEventClient(guildId, rest)
    public fun entitlement(applicationId: String): EntitlementClient = EntitlementClient(applicationId, rest)
    public fun subscription(skuId: String): SubscriptionClient = SubscriptionClient(skuId, rest)
}

/**
 * Sends a Components V2 message built with [MessageBuilder] to this channel, automatically using
 * multipart upload when [MessageBuilder.attachments] are present.
 */
public suspend fun ChannelClient.sendMessage(block: MessageBuilder.() -> Unit): Message {
    val builder = MessageBuilder().apply(block)
    val payload = builder.toCreateMessage()
    val files = builder.attachments
    return if (files.isEmpty()) {
        createMessage(payload)
    } else {
        createMessage(payload, files)
    }
}

/**
 * Sends a Components V2 reply referencing [messageId] in this channel, automatically using
 * multipart upload when [MessageBuilder.attachments] are present.
 */
public suspend fun ChannelClient.sendReply(
    messageId: String,
    channelId: String? = null,
    guildId: String? = null,
    failIfNotExists: Boolean = false,
    block: MessageBuilder.() -> Unit
): Message {
    val builder = MessageBuilder().apply(block)
    val payload = builder.toCreateMessage().copy(
        messageReference = MessageReference(
            messageId = messageId,
            channelId = channelId,
            guildId = guildId,
            failIfNotExists = failIfNotExists
        )
    )
    val files = builder.attachments
    return if (files.isEmpty()) {
        createMessage(payload)
    } else {
        createMessage(payload, files)
    }
}

/**
 * Edits [messageId] in this channel with a Components V2 text message.
 */
public suspend fun ChannelClient.editMessage(messageId: String, content: String): Message =
    editMessage(messageId) { text(content) }

/**
 * Edits [messageId] in this channel using [MessageBuilder], automatically using multipart upload
 * when [MessageBuilder.attachments] are present.
 */
public suspend fun ChannelClient.editMessage(messageId: String, block: MessageBuilder.() -> Unit): Message {
    val builder = MessageBuilder().apply(block)
    val payload = builder.toMessageEdit()
    val files = builder.attachments
    return if (files.isEmpty()) {
        editMessage(messageId, payload)
    } else {
        editMessage(messageId, payload, files)
    }
}
