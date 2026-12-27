package com.jessecorbett.diskord.api.channel

import com.jessecorbett.diskord.api.common.Channel
import com.jessecorbett.diskord.api.common.ChannelType
import com.jessecorbett.diskord.api.common.DM
import com.jessecorbett.diskord.api.common.Emoji
import com.jessecorbett.diskord.api.common.FollowChannel
import com.jessecorbett.diskord.api.common.FollowedChannel
import com.jessecorbett.diskord.api.common.GuildCategory
import com.jessecorbett.diskord.api.common.GuildChannel
import com.jessecorbett.diskord.api.common.GuildNewsChannel
import com.jessecorbett.diskord.api.common.GuildTextChannel
import com.jessecorbett.diskord.api.common.GuildThread
import com.jessecorbett.diskord.api.common.GuildVoiceChannel
import com.jessecorbett.diskord.api.common.Invite
import com.jessecorbett.diskord.api.common.Message
import com.jessecorbett.diskord.api.common.Overwrite
import com.jessecorbett.diskord.api.common.Permission
import com.jessecorbett.diskord.api.common.PermissionsResponse
import com.jessecorbett.diskord.api.common.PinnedMessages
import com.jessecorbett.diskord.api.common.ReactionType
import com.jessecorbett.diskord.api.common.ThreadMember
import com.jessecorbett.diskord.api.common.User
import com.jessecorbett.diskord.api.common.VideoQualityMode
import com.jessecorbett.diskord.api.common.VoiceChannelStatus
import com.jessecorbett.diskord.api.common.VoiceRegion
import com.jessecorbett.diskord.api.common.Webhook
import com.jessecorbett.diskord.api.common.isThread
import com.jessecorbett.diskord.api.common.stringified
import com.jessecorbett.diskord.internal.client.RestClient
import com.jessecorbett.diskord.internal.client.auditLogReason
import com.jessecorbett.diskord.util.DiskordInternals
import com.jessecorbett.diskord.util.omitNullsJson
import io.ktor.client.call.body
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.setBody
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.encodeURLPathPart
import io.ktor.http.encodeURLQueryComponent
import kotlinx.serialization.encodeToString

/**
 * A REST client for a specific channel and it's content

 * @param channelId The id of the channel
 * @param client The REST client implementation
 */
@OptIn(DiskordInternals::class)
public class ChannelClient(public val channelId: String, client: RestClient) : RestClient by client {

    /**
     * Get this channel.
     *
     * @return This channel.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getChannel(): Channel = GET("/channels/$channelId").body()

    /**
     * Update this channel's settings (supports guild channels, threads, forum/media channels, and group DMs).
     *
     * @param channel The channel updates to apply.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The updated channel.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateChannel(channel: PatchChannel, reason: String? = null): Channel {
        return PATCH("/channels/$channelId", omitNulls = true) {
            auditLogReason(reason)
            setBody(channel)
        }.body()
    }

    /**
     * Update this channel's name.
     *
     * Not available for 1:1 DMs.
     *
     * @param name The new channel name.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The updated channel.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateName(name: String, reason: String? = null): Channel {
        return PATCH("/channels/$channelId") {
            auditLogReason(reason)
            setBody(PatchChannelName(name))
        }.body()
    }

    /**
     * Update this channel's type.
     *
     * Can only be performed to change [GuildTextChannel] to [GuildNewsChannel] and vice versa.
     *
     * @param type The new channel type.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The updated channel.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateType(type: ChannelType, reason: String? = null): Channel {
        return PATCH("/channels/$channelId") {
            auditLogReason(reason)
            setBody(PatchChannelType(type))
        }.body()
    }

    /**
     * Update this channel's position.
     *
     * Can only be performed on [GuildChannel].
     *
     * @param position The new channel position.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The updated channel.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updatePosition(position: Int?, reason: String? = null): Channel {
        return PATCH("/channels/$channelId") {
            auditLogReason(reason)
            setBody(PatchChannelPosition(position))
        }.body()
    }

    /**
     * Update this channel's topic.
     *
     * Can only be performed on [GuildTextChannel].
     *
     * @param topic The new channel topic.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The updated channel.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateTopic(topic: String?, reason: String? = null): Channel {
        return PATCH("/channels/$channelId") {
            auditLogReason(reason)
            setBody(PatchChannelTopic(topic))
        }.body()
    }

    /**
     * Update if this channel is NSFW.
     *
     * Can only be performed on [GuildChannel].
     *
     * @param isNSFW Whether the channel is NSFW.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The updated channel.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateNSFW(isNSFW: Boolean?, reason: String? = null): Channel {
        return PATCH("/channels/$channelId") {
            auditLogReason(reason)
            setBody(PatchChannelNSFW(isNSFW))
        }.body()
    }

    /**
     * Update the channel's per-user rate limit.
     *
     * Can only be performed on [GuildTextChannel].
     *
     * @param rateLimit Amount of seconds a user has to wait before sending another message.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The updated channel.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateUserRateLimit(rateLimit: Int?, reason: String? = null): Channel {
        return PATCH("/channels/$channelId") {
            auditLogReason(reason)
            setBody(PatchChannelUserRateLimit(rateLimit))
        }.body()
    }

    /**
     * Update the channel's bitrate.
     *
     * Can only be performed on [GuildVoiceChannel].
     *
     * @param bitrate The bitrate, 8000 to 96000 (128000 for VIP servers).
     * @param reason The 1-512 character audit log reason.
     *
     * @return The updated channel.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateBitrate(bitrate: Int?, reason: String? = null): Channel {
        return PATCH("/channels/$channelId") {
            auditLogReason(reason)
            setBody(PatchChannelBitrate(bitrate))
        }.body()
    }

    /**
     * Update the channel's user limit.
     *
     * Can only be performed on [GuildVoiceChannel].
     *
     * @param userLimit The max number of users allowed in the channel. 0 for unlimited.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The updated channel.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateUserLimit(userLimit: Int?, reason: String? = null): Channel {
        return PATCH("/channels/$channelId") {
            auditLogReason(reason)
            setBody(PatchChannelUserLimit(userLimit))
        }.body()
    }

    /**
     * Update the channel's permissions.
     *
     * Can only be performed on [GuildChannel].
     *
     * @param permissionsOverwrites The new permissions for the channel.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The updated channel.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updatePermissions(permissionsOverwrites: List<Overwrite>?, reason: String? = null): Channel {
        return PATCH("/channels/$channelId") {
            auditLogReason(reason)
            setBody(PatchChannelOverwrites(permissionsOverwrites))
        }.body()
    }

    /**
     * Update the channel's parent.
     *
     * Can only be performed on [GuildChannel].
     *
     * @param parentId The ID of the new parent [GuildCategory].
     * @param reason The 1-512 character audit log reason.
     *
     * @return The updated channel.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateParentChannel(parentId: String?, reason: String? = null): Channel {
        return PATCH("/channels/$channelId") {
            auditLogReason(reason)
            setBody(PatchChannelParent(parentId))
        }.body()
    }

    /**
     * Update the channel's voice region.
     *
     * Can only be performed on [GuildVoiceChannel].
     *
     * @param regionId The ID of the new [VoiceRegion].
     * @param reason The 1-512 character audit log reason.
     *
     * @return The updated channel.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateRtcRegion(regionId: String?, reason: String? = null): Channel {
        return PATCH("/channels/$channelId") {
            auditLogReason(reason)
            setBody(PatchRtcRegion(regionId))
        }.body()
    }

    /**
     * Update the channel's video quality mode.
     *
     * Can only be performed on [GuildVoiceChannel].
     *
     * @param videoQualityMode The new [VideoQualityMode].
     * @param reason The 1-512 character audit log reason.
     *
     * @return The updated channel.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateVideoQualityMode(videoQualityMode: VideoQualityMode?, reason: String? = null): Channel {
        return PATCH("/channels/$channelId") {
            auditLogReason(reason)
            setBody(PatchVideoQualityMode(videoQualityMode))
        }.body()
    }

    /**
     * Update the channel's default duration for newly created threads to automatically archive after recent activity.
     *
     * Can only be performed on [GuildTextChannel] or [GuildNewsChannel].
     *
     * @param defaultAutoArchiveDuration The archive duration, in minutes.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The updated channel.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun updateDefaultAutoArchiveDuration(defaultAutoArchiveDuration: Int?, reason: String? = null): Channel {
        return PATCH("/channels/$channelId") {
            auditLogReason(reason)
            setBody(PatchDefaultAutoArchiveDuration(defaultAutoArchiveDuration))
        }.body()
    }

    /**
     * Get a member's computed permissions in this channel, including their roles and member-specific overwrites.
     *
     * @param userId The ID of the user.
     * @param implicit Whether to apply implicit permission masking. Defaults to true.
     *
     * @return [PermissionsResponse] containing the computed permissions bitfield.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getMemberPermissions(userId: String, implicit: Boolean = true): PermissionsResponse {
        return GET("/channels/$channelId/permissions/member", "/$userId?implicit=$implicit").body()
    }

    /**
     * Get permissions granted by the specified role together with `@everyone` in this channel.
     *
     * @param roleId The ID of the role.
     * @param implicit Whether to apply implicit permission masking. Defaults to true.
     *
     * @return [PermissionsResponse] containing the computed permissions bitfield.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getRolePermissions(roleId: String, implicit: Boolean = true): PermissionsResponse {
        return GET("/channels/$channelId/permissions/role", "/$roleId?implicit=$implicit").body()
    }

    /**
     * Delete this channel or thread, or closes it if it is a [DM].
     *
     * Use with caution, cannot be undone except for DMs.
     * Deleting a [GuildCategory] does not delete the children.
     *
     * Requires [Permission.MANAGE_CHANNELS] for a guild channel or [Permission.MANAGE_THREADS] for a thread.
     *
     * @param reason The 1-512 character audit log reason.
     *
     * @return The deleted [Channel].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun deleteChannel(reason: String? = null): Channel = DELETE("/channels/$channelId") {
        auditLogReason(reason)
    }.body()

    /**
     * Get messages from this channel.
     *
     * @param limit The max number of messages to return, between 1 and 100. Defaults to 50.
     *
     * @return A list of messages.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getMessages(limit: Int = 50): List<Message> {
        return GET("/channels/$channelId/messages", "?limit=$limit").body()
    }

    /**
     * Get messages from this channel, around a given message.
     *
     * @param limit The max number of messages to return, between 1 and 100. Defaults to 50.
     * @param messageId The message to get messages around.
     *
     * @return A list of messages around the specified message.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getMessagesAround(limit: Int = 50, messageId: String): List<Message> {
        return GET("/channels/$channelId/messages", "?limit=$limit&around=$messageId").body()
    }

    /**
     * Get messages from this channel, before a given message.
     *
     * @param limit The max number of messages to return, between 1 and 100. Defaults to 50.
     * @param messageId The message to get messages before.
     *
     * @return A list of messages before the specified message.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getMessagesBefore(limit: Int = 50, messageId: String): List<Message> {
        return GET("/channels/$channelId/messages", "?limit=$limit&before=$messageId").body()
    }

    /**
     * Get messages from this channel, after a given message.
     *
     * @param limit The max number of messages to return, between 1 and 100. Defaults to 50.
     * @param messageId The message to get messages after.
     *
     * @return A list of messages after the specified message.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getMessagesAfter(limit: Int = 50, messageId: String): List<Message> {
        return GET("/channels/$channelId/messages", "?limit=$limit&after=$messageId").body()
    }

    /**
     * Get a specific message from this channel.
     *
     * @param messageId The id of the message to get.
     *
     * @return The requested message.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getMessage(messageId: String): Message {
        return GET("/channels/$channelId/messages", "/$messageId").body()
    }

    /**
     * Create a message in this channel.
     *
     * @param message The message to create.
     *
     * @return The created message.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun createMessage(message: CreateMessage): Message {
        return POST("/channels/$channelId/messages", omitNulls = true) { setBody(message) }.body()
    }

    /**
     * Create a message in this channel with an attachment.
     *
     * @param message The message to create.
     * @param attachment The attachment to add to the message.
     *
     * @return The created message.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun createMessage(message: CreateMessage, attachment: FileData): Message {
        return createMessage(message, listOf(attachment))
    }

    /**
     * Create a message in this channel with multiple file attachments (`files[0]`, `files[1]`, ...).
     *
     * @param message The message to create.
     * @param attachments The attachments to add to the message (up to 10).
     *
     * @return The created message.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun createMessage(message: CreateMessage, attachments: List<FileData>): Message {
        return POST("/channels/$channelId/messages") {
            setBody(MultiPartFormDataContent(formData {
                append("payload_json", omitNullsJson.encodeToString(message), Headers.build {
                    append(HttpHeaders.ContentType, "application/json")
                })
                attachments.forEachIndexed { index, attachment ->
                    append("files[$index]", attachment.packet, Headers.build {
                        val contentType = attachment.contentType
                        if (contentType != null) {
                            append(HttpHeaders.ContentType, contentType)
                        }
                        append(
                            HttpHeaders.ContentDisposition,
                            """form-data; name="files[$index]"; filename="${attachment.filename}""""
                        )
                    })
                }
            }))
        }.body()
    }

    /**
     * Crosspost a message in a [GuildNewsChannel] to following channels.
     *
     * @param messageId The message to crosspost.
     *
     * @return The crossposted message.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun crosspostMessage(messageId: String): Message {
        return POST("/channels/$channelId/messages/$messageId/crosspost").body()
    }

    /**
     * Add a reaction to a message.
     *
     * Required for unicode emoji, custom emoji must be formatted.
     *
     * @param messageId The message to react to.
     * @param emojiText The text of the emoji to react with.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun addMessageReaction(messageId: String, emojiText: String) {
        PUT(
            "/channels/$channelId/messages/$messageId/reactions",
            "/${emojiText.encodeURLPathPart()}/@me",
            rateKey = "/channels/$channelId/messages/messageId/reactions"
        ).body<Unit>()
    }

    /**
     * Add a reaction to a message.
     *
     * @param messageId The message to react to.
     * @param emoji The custom emoji to react with.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun addMessageReaction(messageId: String, emoji: Emoji) {
        addMessageReaction(messageId, emoji.stringified)
    }

    /**
     * Remove a reaction from a message.
     *
     * Required for unicode emoji, custom emoji must be formatted.
     *
     * @param messageId The message to remove the reaction from.
     * @param emojiText The text of the emoji to remove.
     * @param userId The user whose reaction to remove. Defaults to the current user's reaction.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun removeMessageReaction(messageId: String, emojiText: String, userId: String = "@me") {
        DELETE(
            "/channels/$channelId/messages/$messageId/reactions",
            "/${emojiText.encodeURLPathPart()}/$userId",
            rateKey = "/channels/$channelId/messages/messageId/reactions"
        ).body<Unit>()
    }

    /**
     * Remove a reaction from a message.
     *
     * @param messageId The message to remove the reaction from.
     * @param emoji The custom emoji to remove.
     * @param userId The user whose reaction to remove. Defaults to the current user's reaction.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun removeMessageReaction(messageId: String, emoji: Emoji, userId: String = "@me") {
        removeMessageReaction(messageId, emoji.stringified, userId)
    }

    /**
     * Get all reactions from a message for a given emoji.
     *
     * Required for unicode emoji, custom emoji must be formatted.
     *
     * @param messageId The message to get reactions from.
     * @param textEmoji The text of the emoji to get reactions for.
     * @param type The reaction type (0 = normal, 1 = burst).
     * @param after Get users after this user ID.
     * @param limit Max number of users to return (1-100).
     *
     * @return The reactions for the given emoji on the given message.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getMessageReactions(
        messageId: String,
        textEmoji: String,
        type: Int? = null,
        after: String? = null,
        limit: Int? = null
    ): List<User> {
        val params = mutableListOf<String>()
        if (type != null) params += "type=$type"
        if (after != null) params += "after=$after"
        if (limit != null) params += "limit=$limit"
        val query = if (params.isNotEmpty()) "?" + params.joinToString("&") else ""
        return GET(
            "/channels/$channelId/messages/$messageId/reactions",
            "/${textEmoji.encodeURLPathPart()}$query",
            rateKey = "/channels/$channelId/messages/messageId/reactions"
        ).body()
    }

    /**
     * Get all reactions from a message for a given emoji using [ReactionType].
     */
    public suspend fun getMessageReactions(
        messageId: String,
        textEmoji: String,
        type: ReactionType,
        after: String? = null,
        limit: Int? = null
    ): List<User> = getMessageReactions(messageId, textEmoji, type.code, after, limit)

    /**
     * Get all reactions from a message for a given custom emoji.
     *
     * @param messageId The message to get reactions from.
     * @param emoji The custom emoji to get reactions for.
     * @param type The reaction type (0 = normal, 1 = burst).
     * @param after Get users after this user ID.
     * @param limit Max number of users to return (1-100).
     *
     * @return The reactions for the given emoji on the given message.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getMessageReactions(
        messageId: String,
        emoji: Emoji,
        type: Int? = null,
        after: String? = null,
        limit: Int? = null
    ): List<User> {
        return getMessageReactions(messageId, emoji.stringified, type, after, limit)
    }

    /**
     * Delete all reactions from a message.
     *
     * @param messageId The message to remove reactions from.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun deleteAllMessageReactions(messageId: String) {
        DELETE(
            "/channels/$channelId/messages/$messageId/reactions",
            rateKey = "/channels/$channelId/messages/messageId/reactions"
        ).body<Unit>()
    }

    /**
     * Delete all reactions from a message for a specific emoji.
     *
     * @param messageId The message to remove reactions from.
     * @param textEmoji The text of the emoji to remove.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun deleteAllMessageReactions(messageId: String, textEmoji: String) {
        DELETE(
            "/channels/$channelId/messages/$messageId/reactions",
            "/${textEmoji.encodeURLPathPart()}",
            rateKey = "/channels/$channelId/messages/messageId/reactions"
        ).body<Unit>()
    }

    /**
     * Delete all reactions from a message for a specific emoji.
     *
     * @param messageId The message to remove reactions from.
     * @param emoji The custom emoji to remove.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun deleteAllMessageReactions(messageId: String, emoji: Emoji) {
        deleteAllMessageReactions(messageId, emoji.stringified)
    }

    /**
     * Edit a message in this channel.
     *
     * @param messageId The message to edit.
     * @param messageEdit The edits to make.
     *
     * @return The edited message.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun editMessage(messageId: String, messageEdit: MessageEdit): Message {
        return PATCH("/channels/$channelId/messages", "/$messageId", omitNulls = true) { setBody(messageEdit) }.body()
    }

    /**
     * Edit a message in this channel with a file attachment.
     */
    public suspend fun editMessage(messageId: String, messageEdit: MessageEdit, attachment: FileData): Message {
        return editMessage(messageId, messageEdit, listOf(attachment))
    }

    /**
     * Edit a message in this channel with file attachments (`files[0]`, `files[1]`, ...).
     */
    public suspend fun editMessage(messageId: String, messageEdit: MessageEdit, attachments: List<FileData>): Message {
        return PATCH("/channels/$channelId/messages", "/$messageId") {
            setBody(MultiPartFormDataContent(formData {
                append("payload_json", omitNullsJson.encodeToString(messageEdit), Headers.build {
                    append(HttpHeaders.ContentType, "application/json")
                })
                attachments.forEachIndexed { index, attachment ->
                    append("files[$index]", attachment.packet, Headers.build {
                        val contentType = attachment.contentType
                        if (contentType != null) {
                            append(HttpHeaders.ContentType, contentType)
                        }
                        append(
                            HttpHeaders.ContentDisposition,
                            """form-data; name="files[$index]"; filename="${attachment.filename}""""
                        )
                    })
                }
            }))
        }.body()
    }

    /**
     * Delete a message in this channel.
     *
     * @param messageId The message to delete.
     * @param reason The 1-512 character audit log reason.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun deleteMessage(messageId: String, reason: String? = null) {
        DELETE("/channels/$channelId/messages", "/$messageId") {
            auditLogReason(reason)
        }.body<Unit>()
    }

    /**
     * Bulk delete messages in this channel.
     *
     * Will not delete messages older than 2 weeks.
     *
     * @param bulkMessageDelete The messages to delete.
     * @param reason The 1-512 character audit log reason.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun bulkDeleteMessages(bulkMessageDelete: BulkMessageDelete, reason: String? = null) {
        POST("/channels/$channelId/messages/bulk-delete") {
            auditLogReason(reason)
            setBody(bulkMessageDelete)
        }.body<Unit>()
    }

    /**
     * Bulk delete messages in this channel.
     *
     * Will not delete messages older than 2 weeks.
     *
     * @param messageIds The IDs of the messages to delete (2-100).
     * @param reason The 1-512 character audit log reason.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun bulkDeleteMessages(messageIds: Collection<String>, reason: String? = null) {
        bulkDeleteMessages(BulkMessageDelete(messageIds.toSet()), reason)
    }

    /**
     * Edit the permissions for this channel.
     *
     * @param overwrite The updated permissions.
     * @param reason The 1-512 character audit log reason.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun editPermissions(overwrite: Overwrite, reason: String? = null) {
        PUT("/channels/$channelId/permissions", "/${overwrite.id}") {
            auditLogReason(reason)
            setBody(overwrite)
        }.body<Unit>()
    }

    /**
     * Get the invites for this channel.
     *
     * Only for [GuildChannel]
     *
     * @return The list of invites for this channel.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getInvites(): List<Invite> = GET("/channels/$channelId/invites").body()

    /**
     * Create an invite for this channel.
     *
     * @param createInvite The invite to create.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The created invite.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun createInvite(createInvite: CreateInvite, reason: String? = null): Invite {
        return POST("/channels/$channelId/invites", omitNulls = true) {
            auditLogReason(reason)
            setBody(createInvite)
        }.body()
    }

    /**
     * Create an invite for this channel with a CSV `target_users_file` uploaded via multipart form data.
     *
     * @param createInvite The invite parameters (do not also set `targetUserIds`).
     * @param targetUsersFile CSV file with a single column of user IDs allowed to accept the invite.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The created invite.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun createInvite(
        createInvite: CreateInvite,
        targetUsersFile: FileData,
        reason: String? = null
    ): Invite {
        return POST("/channels/$channelId/invites") {
            auditLogReason(reason)
            setBody(MultiPartFormDataContent(formData {
                append("payload_json", omitNullsJson.encodeToString(createInvite), Headers.build {
                    append(HttpHeaders.ContentType, "application/json")
                })
                append("target_users_file", targetUsersFile.packet, Headers.build {
                    append(HttpHeaders.ContentType, targetUsersFile.contentType ?: "text/csv")
                    append(
                        HttpHeaders.ContentDisposition,
                        """form-data; name="target_users_file"; filename="${targetUsersFile.filename}""""
                    )
                })
            }))
        }.body()
    }

    /**
     * Delete a permissions set for this channel.
     *
     * Only usable for [GuildChannel].
     *
     * @param overwriteId The permissions set to delete.
     * @param reason The 1-512 character audit log reason.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun deletePermissions(overwriteId: String, reason: String? = null) {
        DELETE("/channels/$channelId/permissions", "/$overwriteId") {
            auditLogReason(reason)
        }.body<Unit>()
    }

    /**
     * Indicate that the current user is typing in this channel.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun triggerTypingIndicator() {
        POST("/channels/$channelId/typing").body<Unit>()
    }

    /**
     * Get the pinned messages from this channel.
     *
     * @return The pinned messages.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    @Deprecated("Deprecated by Discord. Use getChannelPins() instead.", ReplaceWith("getChannelPins()"))
    public suspend fun getPinnedMessages(): List<Message> = GET("/channels/$channelId/pins").body()

    /**
     * Get paginated pins in this channel.
     *
     * @param before Get messages pinned before this ISO8601 timestamp.
     * @param limit Max number of pins to return (1-50).
     * @return The pinned messages page.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getChannelPins(before: String? = null, limit: Int? = null): PinnedMessages {
        val params = mutableListOf<String>()
        if (before != null) params += "before=${before.encodeURLQueryComponent()}"
        if (limit != null) params += "limit=$limit"
        val query = if (params.isNotEmpty()) "?" + params.joinToString("&") else ""
        return GET("/channels/$channelId/messages/pins", query).body()
    }

    /**
     * Pin a message in this channel.
     *
     * Max 250 pinned messages per channel.
     *
     * @param messageId The message to pin.
     * @param reason The 1-512 character audit log reason.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun pinMessage(messageId: String, reason: String? = null) {
        PUT("/channels/$channelId/messages/pins", "/$messageId") {
            auditLogReason(reason)
        }.body<Unit>()
    }

    /**
     * Unpin a message in this channel.
     *
     * @param messageId The message to unpin.
     * @param reason The 1-512 character audit log reason.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun unpinMessage(messageId: String, reason: String? = null) {
        DELETE("/channels/$channelId/messages/pins", "/$messageId") {
            auditLogReason(reason)
        }.body<Unit>()
    }

    /**
     * Add a user to this group DM channel.
     *
     * Requires this channel be a group DM and you have the user's OAuth access token.
     *
     * @param userId The user to add.
     * @param groupDMAddRecipient The user access token and optional nickname.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun addGroupDMRecipient(userId: String, groupDMAddRecipient: GroupDMAddRecipient) {
        PUT("/channels/$channelId/recipients", "/$userId") { setBody(groupDMAddRecipient) }.body<Unit>()
    }

    /**
     * Remove a user from this group DM.
     *
     * Requires this channel be a group DM.
     *
     * @param userId The user to remove.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun removeGroupDMRecipient(userId: String) {
        DELETE("/channels/$channelId/recipients", "/$userId").body<Unit>()
    }

    /**
     * Create a thread from an existing message.
     *
     * Only usable for [GuildTextChannel] or [GuildNewsChannel].
     *
     * @param messageId The message to attach the thread to.
     * @param createThread The thread to create.
     * @param reason The 1-512 character audit log reason.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun createThreadFromMessage(
        messageId: String,
        createThread: CreateThread,
        reason: String? = null
    ): GuildThread =
        POST("/channels/$channelId/messages/$messageId/threads", omitNulls = true) {
            auditLogReason(reason)
            setBody(createThread)
        }.body()

    /**
     * Create a thread not connected to an existing message.
     *
     * Only usable for [GuildTextChannel] or [GuildNewsChannel].
     *
     * @param createThread The thread to create.
     * @param reason The 1-512 character audit log reason.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun createThread(createThread: CreateThreadWithType, reason: String? = null): GuildThread {
        require(createThread.type.isThread) { "createThread.type must be a thread" }

        return POST("/channels/$channelId/threads", omitNulls = true) {
            auditLogReason(reason)
            setBody(createThread)
        }.body()
    }

    /**
     * Create a thread in a forum or media channel.
     *
     * Only usable for [com.jessecorbett.diskord.api.common.GuildForum] or [com.jessecorbett.diskord.api.common.GuildMediaChannel].
     *
     * @param request The forum or media thread to create.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The created [GuildThread] (with nested [GuildThread.message]).
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun createForumThread(request: CreateForumMediaThread, reason: String? = null): GuildThread {
        return POST("/channels/$channelId/threads", omitNulls = true) {
            auditLogReason(reason)
            setBody(request)
        }.body()
    }

    /**
     * Create a thread in a forum or media channel with file attachments (`files[0]`, `files[1]`, ...).
     */
    public suspend fun createForumThread(
        request: CreateForumMediaThread,
        attachments: List<FileData>,
        reason: String? = null
    ): GuildThread {
        return POST("/channels/$channelId/threads") {
            auditLogReason(reason)
            setBody(MultiPartFormDataContent(formData {
                append("payload_json", omitNullsJson.encodeToString(request), Headers.build {
                    append(HttpHeaders.ContentType, "application/json")
                })
                attachments.forEachIndexed { index, attachment ->
                    append("files[$index]", attachment.packet, Headers.build {
                        val contentType = attachment.contentType
                        if (contentType != null) {
                            append(HttpHeaders.ContentType, contentType)
                        }
                        append(
                            HttpHeaders.ContentDisposition,
                            """form-data; name="files[$index]"; filename="${attachment.filename}""""
                        )
                    })
                }
            }))
        }.body()
    }

    /**
     * Join the current thread.
     *
     * Only usable for [GuildThread].
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun joinThread(): Unit = PUT("/channels/$channelId/thread-members/@me").body()

    /**
     * Add a user to the current thread.
     *
     * Only usable for [GuildThread].
     *
     * @param userId The user to add to the thread.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun addThreadMember(userId: String): Unit =
        PUT("/channels/$channelId/thread-members/$userId").body()

    /**
     * Leave the current thread.
     *
     * Only usable for [GuildThread].
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun leaveThread(): Unit = DELETE("/channels/$channelId/thread-members/@me").body()

    /**
     * Remove a user from the current thread.
     *
     * Only usable for [GuildThread].
     *
     * Requires [Permission.MANAGE_THREADS] permission if the thread is not private or current user
     * is not the creator of the thread.
     *
     * @param userId The user to remove from the thread.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun removeThreadMember(userId: String): Unit =
        DELETE("/channels/$channelId/thread-members/$userId").body()

    /**
     * Get a member of the current thread.
     *
     * Only usable for [GuildThread].
     *
     * @param userId The ID of the user.
     * @param withMember Whether to include the guild member object.
     *
     * @return The [ThreadMember].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getThreadMember(userId: String, withMember: Boolean = false): ThreadMember {
        val query = if (withMember) "?with_member=true" else ""
        return GET("/channels/$channelId/thread-members/$userId", query).body()
    }

    /**
     * Get a list of members for the current thread.
     *
     * Only usable for [GuildThread].
     *
     * @param after Get thread members after this user ID.
     * @param limit Max number of thread members to return (1-100).
     * @param withMember Whether to include the guild member object.
     *
     * @return List of [ThreadMember]s.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getThreadMembers(
        after: String? = null,
        limit: Int? = null,
        withMember: Boolean = false
    ): List<ThreadMember> {
        val params = mutableListOf<String>()
        if (after != null) params += "after=$after"
        if (limit != null) params += "limit=$limit"
        if (withMember) params += "with_member=true"
        val query = if (params.isNotEmpty()) "?" + params.joinToString("&") else ""
        return GET("/channels/$channelId/thread-members", query).body()
    }

    /**
     * Get a list of active threads and associated members for the current channel.
     *
     * Only usable for [GuildTextChannel] or [GuildNewsChannel].
     *
     * Requires [Permission.READ_MESSAGE_HISTORY] permissions.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    @Deprecated("Use GuildClient.getActiveThreads() instead as channel-level active threads is deprecated in Discord API v10")
    public suspend fun getActiveThreads(): ActiveThreads = GET("/channels/$channelId/threads/active").body()

    /**
     * Get a list of public archived threads and associated members for the current channel.
     *
     * Only usable for [GuildTextChannel] or [GuildNewsChannel].
     *
     * Requires [Permission.READ_MESSAGE_HISTORY] and [Permission.MANAGE_THREADS] permissions.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getPublicArchivedThreads(before: String? = null, limit: Int? = null): ArchivedThreads {
        val params = mutableListOf<String>()
        if (before != null) params += "before=${before.encodeURLQueryComponent()}"
        if (limit != null) params += "limit=$limit"
        val query = if (params.isNotEmpty()) "?" + params.joinToString("&") else ""
        return GET("/channels/$channelId/threads/archived/public", query).body()
    }

    /**
     * Get a list of private archived threads and associated members for the current channel.
     *
     * Only usable for [GuildTextChannel] or [GuildNewsChannel].
     *
     * Requires [Permission.READ_MESSAGE_HISTORY] and [Permission.MANAGE_THREADS] permissions.
     *
     * @param before Returns threads archived before this ISO8601 timestamp.
     * @param limit Optional maximum number of threads to return.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getPrivateArchivedThreads(before: String? = null, limit: Int? = null): ArchivedThreads {
        val params = mutableListOf<String>()
        if (before != null) params += "before=${before.encodeURLQueryComponent()}"
        if (limit != null) params += "limit=$limit"
        val query = if (params.isNotEmpty()) "?" + params.joinToString("&") else ""
        return GET("/channels/$channelId/threads/archived/private", query).body()
    }

    /**
     * Get a list of joined private threads.
     *
     * Only usable for [GuildTextChannel] or [GuildNewsChannel].
     *
     * Requires [Permission.READ_MESSAGE_HISTORY] permission.
     *
     * @param before Returns threads before this snowflake ID.
     * @param limit Optional maximum number of threads to return.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getJoinedPrivateArchivedThreads(before: String? = null, limit: Int? = null): ArchivedThreads {
        val params = mutableListOf<String>()
        if (before != null) params += "before=$before"
        if (limit != null) params += "limit=$limit"
        val query = if (params.isNotEmpty()) "?" + params.joinToString("&") else ""
        return GET("/channels/$channelId/users/@me/threads/archived/private", query).body()
    }

    /**
     * Follow an announcement channel to send messages to a target channel.
     *
     * @param targetChannelId Channel ID to cross-post messages into.
     * @param reason The 1-512 character audit log reason.
     *
     * @return The [FollowedChannel].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun followAnnouncementChannel(targetChannelId: String, reason: String? = null): FollowedChannel {
        return POST("/channels/$channelId/followers") {
            auditLogReason(reason)
            setBody(FollowChannel(targetChannelId))
        }.body()
    }

    /**
     * Sets or clears the voice status for a voice channel.
     *
     * @param status Voice channel status text (up to 500 characters), or `null` to clear.
     * @param reason The 1-512 character audit log reason.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun setVoiceChannelStatus(status: String?, reason: String? = null) {
        PUT("/channels/$channelId/voice-status") {
            auditLogReason(reason)
            setBody(VoiceChannelStatus(status))
        }.body<Unit>()
    }

    /**
     * Immediately ends a poll on a message.
     *
     * @param messageId ID of the message containing the poll.
     *
     * @return The updated [Message].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun expirePoll(messageId: String): Message =
        POST("/channels/$channelId/polls/$messageId/expire").body()

    /**
     * Get users that voted for a specific answer in a poll.
     *
     * @param messageId ID of the message containing the poll.
     * @param answerId ID of the answer.
     * @param after Query voters after this user ID.
     * @param limit Max number of voters to return (1-100).
     *
     * @return [PollAnswerVoters].
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getAnswerVoters(
        messageId: String,
        answerId: Int,
        after: String? = null,
        limit: Int? = null
    ): PollAnswerVoters {
        val params = mutableListOf<String>()
        if (after != null) params += "after=$after"
        if (limit != null) params += "limit=$limit"
        val query = if (params.isNotEmpty()) "?" + params.joinToString("&") else ""
        return GET("/channels/$channelId/polls/$messageId/answers/$answerId", query).body()
    }

    /**
     * Delete the current user's vote on a poll answer.
     *
     * @param messageId ID of the message containing the poll.
     * @param answerId ID of the answer.
     *
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    @Deprecated("This endpoint is unsupported for bot applications by Discord")
    public suspend fun deleteVote(messageId: String, answerId: Int) {
        DELETE("/channels/$channelId/polls/$messageId/answers/$answerId").body<Unit>()
    }

    /**
     * Get the webhooks in this channel.
     *
     * @return The list webhooks present.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun getWebhooks(): List<Webhook> = GET("/channels/$channelId/webhooks").body()

    /**
     * Create a webhook for this channel.
     *
     * @param webhook The webhook to create.
     *
     * @return The created webhook.
     * @throws com.jessecorbett.diskord.api.exceptions.DiscordException
     */
    public suspend fun createWebhook(webhook: CreateWebhook): Webhook {
        return POST("/channels/$channelId/webhooks") { setBody(webhook) }.body()
    }
}
