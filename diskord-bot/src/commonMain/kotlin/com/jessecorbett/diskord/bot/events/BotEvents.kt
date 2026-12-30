package com.jessecorbett.diskord.bot.events

import com.jessecorbett.diskord.DiskordDsl
import com.jessecorbett.diskord.api.automod.AutoModerationRule
import com.jessecorbett.diskord.api.channel.ChannelClient
import com.jessecorbett.diskord.api.channel.CreateThread
import com.jessecorbett.diskord.api.common.*
import com.jessecorbett.diskord.api.event.GuildScheduledEvent
import com.jessecorbett.diskord.api.gateway.GatewayDispatchEvent
import com.jessecorbett.diskord.api.gateway.events.*
import com.jessecorbett.diskord.api.gateway.model.GatewayIntent
import com.jessecorbett.diskord.api.gateway.model.GatewayIntents
import com.jessecorbett.diskord.api.guild.GuildClient
import com.jessecorbett.diskord.api.interaction.Interaction
import com.jessecorbett.diskord.api.interaction.command.GuildCommandPermissions
import com.jessecorbett.diskord.api.monetization.Entitlement
import com.jessecorbett.diskord.api.monetization.Subscription
import com.jessecorbett.diskord.api.soundboard.SoundboardSound
import com.jessecorbett.diskord.api.stage.StageInstance
import com.jessecorbett.diskord.bot.RestClients
import com.jessecorbett.diskord.bot.editMessage
import com.jessecorbett.diskord.bot.message.MessageBuilder
import com.jessecorbett.diskord.bot.sendReply
import com.jessecorbett.diskord.internal.client.RestClient
import com.jessecorbett.diskord.util.defaultJson
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.json.JsonElement
import kotlin.concurrent.Volatile
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi

/**
 * Typed, lazily-deserialized event streams backed by a single root [SharedFlow] of [GatewayDispatchEvent]s.
 *
 * Accessing any typed event property (e.g. [messageCreate], [channelCreate], [interactionCreate]):
 * 1. Records the [GatewayIntent]s required for that event so the bot can automatically compute its
 *    `IDENTIFY` intents before connecting.
 * 2. Lazily creates and caches a `SharedFlow<T>` with no replay (`replay = 0`) for that event type.
 *
 * Events whose properties are never accessed are never deserialized.
 */
@DiskordDsl
public class BotEvents(
    public val rawEvents: SharedFlow<GatewayDispatchEvent>,
    public val botScope: CoroutineScope,
    public override val rest: RestClient,
    private val onError: suspend (Throwable) -> Unit = { error ->
        logger.error(error) { "Unhandled exception in event handler" }
    }
) : RestClients {
    private companion object {
        private const val EVENT_BUFFER_CAPACITY = 64
        private val logger = KotlinLogging.logger {}
    }

    private class EventBinding<T>(
        val serializer: DeserializationStrategy<T>,
        val flow: MutableSharedFlow<T> = MutableSharedFlow(extraBufferCapacity = EVENT_BUFFER_CAPACITY)
    ) {
        suspend fun dispatch(payload: JsonElement) {
            val decoded = defaultJson.decodeFromJsonElement(serializer, payload)
            flow.emit(decoded)
        }
    }

    @OptIn(ExperimentalAtomicApi::class)
    private val bindingsRef = AtomicReference<Map<DiscordEvent, EventBinding<*>>>(emptyMap())
    @OptIn(ExperimentalAtomicApi::class)
    private val trackedIntentsRef = AtomicReference<Set<GatewayIntent>>(emptySet())

    @Volatile
    private var initialized: Boolean = false
    @Volatile
    private var initFlow: MutableSharedFlow<Ready>? = null

    private var routerJob: Job? = null

    /**
     * All [GatewayIntent]s automatically inferred from the event flow properties accessed so far.
     */
    @OptIn(ExperimentalAtomicApi::class)
    public val requiredIntents: GatewayIntents
        get() = GatewayIntents.of(trackedIntentsRef.load())

    /**
     * Starts collecting [rawEvents] and fanning out to any lazily registered typed flows.
     *
     * Must be invoked before starting the gateway connection so no early events (`READY`, `GUILD_CREATE`)
     * are missed.
     */
    internal fun activate(): Job {
        routerJob?.let { if (it.isActive) return it }
        return botScope.launch(start = CoroutineStart.UNDISPATCHED) {
            rawEvents.collect { dispatch ->
                routeDispatch(dispatch)
            }
        }.also { routerJob = it }
    }

    internal fun stop() {
        routerJob?.cancel()
        routerJob = null
    }

    @OptIn(ExperimentalAtomicApi::class)
    private suspend fun routeDispatch(dispatch: GatewayDispatchEvent) {
        val binding = bindingsRef.load()[dispatch.event]
        val needsInit = dispatch.event == DiscordEvent.READY && !initialized && initFlow != null

        if (binding == null && !needsInit) return

        try {
            if (dispatch.event == DiscordEvent.READY) {
                val ready = defaultJson.decodeFromJsonElement(Ready.serializer(), dispatch.payload)
                if (!initialized) {
                    initialized = true
                    initFlow?.emit(ready)
                }
                @Suppress("UNCHECKED_CAST")
                (binding as? EventBinding<Ready>)?.flow?.emit(ready)
            } else {
                binding?.dispatch(dispatch.payload)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            logger.error(t) { "Failed to deserialize or emit gateway event ${dispatch.event}" }
            safeOnError(t)
        }
    }

    /**
     * Subscribes [handler] to [flow], launching each event invocation in an isolated child coroutine
     * under a [supervisorScope] so slow or failing handlers never stall the event stream or cancel siblings,
     * and cancelling the returned [Job] cleanly cancels all in-flight handlers.
     */
    public fun <T> on(flow: SharedFlow<T>, handler: suspend (T) -> Unit): Job {
        return botScope.launch(start = CoroutineStart.UNDISPATCHED) {
            supervisorScope {
                flow.collect { event ->
                    launch {
                        try {
                            handler(event)
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (t: Throwable) {
                            safeOnError(t)
                        }
                    }
                }
            }
        }
    }

    private suspend fun safeOnError(error: Throwable) {
        try {
            onError(error)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            logger.error(t) { "Exception thrown inside onError callback" }
        }
    }

    @OptIn(ExperimentalAtomicApi::class)
    @Suppress("UNCHECKED_CAST")
    private fun <T> eventFlow(
        event: DiscordEvent,
        serializer: DeserializationStrategy<T>,
        vararg intents: GatewayIntent
    ): SharedFlow<T> {
        if (intents.isNotEmpty()) {
            while (true) {
                val current = trackedIntentsRef.load()
                val updated = current + intents
                if (updated.size == current.size || trackedIntentsRef.compareAndSet(current, updated)) break
            }
        }
        while (true) {
            val current = bindingsRef.load()
            val existing = current[event] as? EventBinding<T>
            if (existing != null) return existing.flow.asSharedFlow()
            val created = EventBinding(serializer)
            if (bindingsRef.compareAndSet(current, current + (event to created))) {
                return created.flow.asSharedFlow()
            }
        }
    }

    // =========================================================================
    // Message Convenience Helpers
    // =========================================================================

    public val Message.channel: ChannelClient
        get() = channel(channelId)

    public val Message.guild: GuildClient?
        get() = guildId?.let { guild(it) }

    public suspend fun Message.delete() {
        channel.deleteMessage(id)
    }

    public suspend fun Message.reply(content: String): Message = reply {
        text(content)
    }

    public suspend fun Message.reply(block: MessageBuilder.() -> Unit): Message =
        channel.sendReply(messageId = id, channelId = channelId, guildId = guildId, block = block)

    public suspend fun Message.edit(content: String): Message = edit {
        text(content)
    }

    public suspend fun Message.edit(block: MessageBuilder.() -> Unit): Message =
        channel.editMessage(messageId = id, block = block)

    public suspend fun Message.react(emoji: String) {
        channel.addMessageReaction(id, emoji)
    }

    public suspend fun Message.react(emoji: Emoji) {
        channel.addMessageReaction(id, emoji)
    }

    public suspend fun Message.unreact(emoji: String) {
        channel.removeMessageReaction(id, emoji)
    }

    public suspend fun Message.unreact(emoji: Emoji) {
        channel.removeMessageReaction(id, emoji)
    }

    public suspend fun Message.pin(reason: String? = null) {
        channel.pinMessage(id, reason)
    }

    public suspend fun Message.unpin(reason: String? = null) {
        channel.unpinMessage(id, reason)
    }

    public suspend fun Message.createThread(
        name: String,
        autoArchiveDuration: Int? = null,
        rateLimitPerUser: Int? = null,
        reason: String? = null
    ): GuildThread = channel.createThreadFromMessage(
        messageId = id,
        createThread = CreateThread(
            name = name,
            autoArchiveDuration = autoArchiveDuration,
            rateLimitPerUser = rateLimitPerUser
        ),
        reason = reason
    )

    // =========================================================================
    // Lifecycle Events (no intents required)
    // =========================================================================

    /**
     * Emits only the very first [Ready] event received during the bot's lifetime.
     */
    public val init: SharedFlow<Ready>
        get() = (initFlow ?: MutableSharedFlow<Ready>(extraBufferCapacity = 1).also { initFlow = it }).asSharedFlow()

    public val ready: SharedFlow<Ready>
        get() = eventFlow(DiscordEvent.READY, Ready.serializer())

    public val resumed: SharedFlow<Resumed>
        get() = eventFlow(DiscordEvent.RESUMED, Resumed.serializer())

    public val rateLimited: SharedFlow<RateLimited>
        get() = eventFlow(DiscordEvent.RATE_LIMITED, RateLimited.serializer())

    public val userUpdate: SharedFlow<User>
        get() = eventFlow(DiscordEvent.USER_UPDATE, User.serializer())

    // =========================================================================
    // Interactions (no intents required)
    // =========================================================================

    public val interactionCreate: SharedFlow<Interaction>
        get() = eventFlow(DiscordEvent.INTERACTION_CREATE, Interaction.serializer())

    public val applicationCommandPermissionsUpdate: SharedFlow<GuildCommandPermissions>
        get() = eventFlow(DiscordEvent.APPLICATION_COMMAND_PERMISSIONS_UPDATE, GuildCommandPermissions.serializer())

    // =========================================================================
    // Channels & Threads
    // =========================================================================

    public val channelCreate: SharedFlow<Channel>
        get() = eventFlow(DiscordEvent.CHANNEL_CREATE, Channel.serializer(), GatewayIntent.GUILDS)

    public val channelUpdate: SharedFlow<Channel>
        get() = eventFlow(DiscordEvent.CHANNEL_UPDATE, Channel.serializer(), GatewayIntent.GUILDS)

    public val channelDelete: SharedFlow<Channel>
        get() = eventFlow(DiscordEvent.CHANNEL_DELETE, Channel.serializer(), GatewayIntent.GUILDS)

    public val channelPinsUpdate: SharedFlow<ChannelPinUpdate>
        get() = eventFlow(
            DiscordEvent.CHANNEL_PINS_UPDATE,
            ChannelPinUpdate.serializer(),
            GatewayIntent.GUILDS,
            GatewayIntent.DIRECT_MESSAGES
        )

    public val channelInfo: SharedFlow<ChannelInfo>
        get() = eventFlow(DiscordEvent.CHANNEL_INFO, ChannelInfo.serializer())

    public val voiceChannelStatusUpdate: SharedFlow<VoiceChannelStatusUpdate>
        get() = eventFlow(
            DiscordEvent.VOICE_CHANNEL_STATUS_UPDATE,
            VoiceChannelStatusUpdate.serializer(),
            GatewayIntent.GUILDS
        )

    public val voiceChannelStartTimeUpdate: SharedFlow<VoiceChannelStartTimeUpdate>
        get() = eventFlow(
            DiscordEvent.VOICE_CHANNEL_START_TIME_UPDATE,
            VoiceChannelStartTimeUpdate.serializer(),
            GatewayIntent.GUILDS
        )

    public val threadCreate: SharedFlow<GuildThread>
        get() = eventFlow(DiscordEvent.THREAD_CREATE, GuildThread.serializer(), GatewayIntent.GUILDS)

    public val threadUpdate: SharedFlow<GuildThread>
        get() = eventFlow(DiscordEvent.THREAD_UPDATE, GuildThread.serializer(), GatewayIntent.GUILDS)

    public val threadDelete: SharedFlow<ThreadDelete>
        get() = eventFlow(DiscordEvent.THREAD_DELETE, ThreadDelete.serializer(), GatewayIntent.GUILDS)

    public val threadListSync: SharedFlow<ThreadListSync>
        get() = eventFlow(DiscordEvent.THREAD_LIST_SYNC, ThreadListSync.serializer(), GatewayIntent.GUILDS)

    public val threadMemberUpdate: SharedFlow<ThreadMember>
        get() = eventFlow(DiscordEvent.THREAD_MEMBER_UPDATE, ThreadMember.serializer(), GatewayIntent.GUILDS)

    public val threadMembersUpdate: SharedFlow<ThreadMembersUpdate>
        get() = eventFlow(DiscordEvent.THREAD_MEMBERS_UPDATE, ThreadMembersUpdate.serializer(), GatewayIntent.GUILDS)

    // =========================================================================
    // Guilds, Roles, Members, Moderation, Expressions
    // =========================================================================

    public val guildCreate: SharedFlow<CreatedGuild>
        get() = eventFlow(DiscordEvent.GUILD_CREATE, CreatedGuild.serializer(), GatewayIntent.GUILDS)

    public val guildUpdate: SharedFlow<Guild>
        get() = eventFlow(DiscordEvent.GUILD_UPDATE, Guild.serializer(), GatewayIntent.GUILDS)

    public val guildDelete: SharedFlow<UnavailableGuild>
        get() = eventFlow(DiscordEvent.GUILD_DELETE, UnavailableGuild.serializer(), GatewayIntent.GUILDS)

    public val guildRoleCreate: SharedFlow<GuildRoleCreate>
        get() = eventFlow(DiscordEvent.GUILD_ROLE_CREATE, GuildRoleCreate.serializer(), GatewayIntent.GUILDS)

    public val guildRoleUpdate: SharedFlow<GuildRoleUpdate>
        get() = eventFlow(DiscordEvent.GUILD_ROLE_UPDATE, GuildRoleUpdate.serializer(), GatewayIntent.GUILDS)

    public val guildRoleDelete: SharedFlow<GuildRoleDelete>
        get() = eventFlow(DiscordEvent.GUILD_ROLE_DELETE, GuildRoleDelete.serializer(), GatewayIntent.GUILDS)

    public val guildMemberAdd: SharedFlow<GuildMemberAdd>
        get() = eventFlow(DiscordEvent.GUILD_MEMBER_ADD, GuildMemberAdd.serializer(), GatewayIntent.GUILD_MEMBERS)

    public val guildMemberUpdate: SharedFlow<GuildMemberUpdate>
        get() = eventFlow(DiscordEvent.GUILD_MEMBER_UPDATE, GuildMemberUpdate.serializer(), GatewayIntent.GUILD_MEMBERS)

    public val guildMemberRemove: SharedFlow<GuildMemberRemove>
        get() = eventFlow(DiscordEvent.GUILD_MEMBER_REMOVE, GuildMemberRemove.serializer(), GatewayIntent.GUILD_MEMBERS)

    public val guildMembersChunk: SharedFlow<GuildMembersChunk>
        get() = eventFlow(DiscordEvent.GUILD_MEMBERS_CHUNK, GuildMembersChunk.serializer())

    public val guildBanAdd: SharedFlow<GuildBan>
        get() = eventFlow(DiscordEvent.GUILD_BAN_ADD, GuildBan.serializer(), GatewayIntent.GUILD_MODERATION)

    public val guildBanRemove: SharedFlow<GuildBan>
        get() = eventFlow(DiscordEvent.GUILD_BAN_REMOVE, GuildBan.serializer(), GatewayIntent.GUILD_MODERATION)

    public val guildAuditLogEntryCreate: SharedFlow<GuildAuditLogEntryCreate>
        get() = eventFlow(
            DiscordEvent.GUILD_AUDIT_LOG_ENTRY_CREATE,
            GuildAuditLogEntryCreate.serializer(),
            GatewayIntent.GUILD_MODERATION
        )

    public val guildEmojisUpdate: SharedFlow<GuildEmojiUpdate>
        get() = eventFlow(DiscordEvent.GUILD_EMOJIS_UPDATE, GuildEmojiUpdate.serializer(), GatewayIntent.GUILD_EXPRESSIONS)

    public val guildStickersUpdate: SharedFlow<GuildStickersUpdate>
        get() = eventFlow(
            DiscordEvent.GUILD_STICKERS_UPDATE,
            GuildStickersUpdate.serializer(),
            GatewayIntent.GUILD_EXPRESSIONS
        )

    public val guildIntegrationsUpdate: SharedFlow<GuildIntegrationUpdate>
        get() = eventFlow(
            DiscordEvent.GUILD_INTEGRATIONS_UPDATE,
            GuildIntegrationUpdate.serializer(),
            GatewayIntent.GUILD_INTEGRATIONS
        )

    public val integrationCreate: SharedFlow<GuildIntegration>
        get() = eventFlow(DiscordEvent.INTEGRATION_CREATE, GuildIntegration.serializer(), GatewayIntent.GUILD_INTEGRATIONS)

    public val integrationUpdate: SharedFlow<GuildIntegration>
        get() = eventFlow(DiscordEvent.INTEGRATION_UPDATE, GuildIntegration.serializer(), GatewayIntent.GUILD_INTEGRATIONS)

    public val integrationDelete: SharedFlow<IntegrationDelete>
        get() = eventFlow(DiscordEvent.INTEGRATION_DELETE, IntegrationDelete.serializer(), GatewayIntent.GUILD_INTEGRATIONS)

    public val webhooksUpdate: SharedFlow<WebhookUpdate>
        get() = eventFlow(DiscordEvent.WEBHOOKS_UPDATE, WebhookUpdate.serializer(), GatewayIntent.GUILD_WEBHOOKS)

    public val inviteCreate: SharedFlow<GuildInviteCreate>
        get() = eventFlow(DiscordEvent.INVITE_CREATE, GuildInviteCreate.serializer(), GatewayIntent.GUILD_INVITES)

    public val inviteDelete: SharedFlow<GuildInviteDelete>
        get() = eventFlow(DiscordEvent.INVITE_DELETE, GuildInviteDelete.serializer(), GatewayIntent.GUILD_INVITES)

    // =========================================================================
    // Messages, Reactions, Polls, Typing, Presence
    // =========================================================================

    public val messageCreate: SharedFlow<Message>
        get() = eventFlow(
            DiscordEvent.MESSAGE_CREATE,
            Message.serializer(),
            GatewayIntent.GUILD_MESSAGES,
            GatewayIntent.DIRECT_MESSAGES
        )

    public val messageUpdate: SharedFlow<MessageUpdate>
        get() = eventFlow(
            DiscordEvent.MESSAGE_UPDATE,
            MessageUpdate.serializer(),
            GatewayIntent.GUILD_MESSAGES,
            GatewayIntent.DIRECT_MESSAGES
        )

    public val messageDelete: SharedFlow<MessageDelete>
        get() = eventFlow(
            DiscordEvent.MESSAGE_DELETE,
            MessageDelete.serializer(),
            GatewayIntent.GUILD_MESSAGES,
            GatewayIntent.DIRECT_MESSAGES
        )

    public val messageDeleteBulk: SharedFlow<BulkMessageDelete>
        get() = eventFlow(DiscordEvent.MESSAGE_DELETE_BULK, BulkMessageDelete.serializer(), GatewayIntent.GUILD_MESSAGES)

    public val messageReactionAdd: SharedFlow<MessageReactionAdd>
        get() = eventFlow(
            DiscordEvent.MESSAGE_REACTION_ADD,
            MessageReactionAdd.serializer(),
            GatewayIntent.GUILD_MESSAGE_REACTIONS,
            GatewayIntent.DIRECT_MESSAGE_REACTIONS
        )

    public val messageReactionRemove: SharedFlow<MessageReactionRemove>
        get() = eventFlow(
            DiscordEvent.MESSAGE_REACTION_REMOVE,
            MessageReactionRemove.serializer(),
            GatewayIntent.GUILD_MESSAGE_REACTIONS,
            GatewayIntent.DIRECT_MESSAGE_REACTIONS
        )

    public val messageReactionRemoveAll: SharedFlow<MessageReactionRemoveAll>
        get() = eventFlow(
            DiscordEvent.MESSAGE_REACTION_REMOVE_ALL,
            MessageReactionRemoveAll.serializer(),
            GatewayIntent.GUILD_MESSAGE_REACTIONS,
            GatewayIntent.DIRECT_MESSAGE_REACTIONS
        )

    public val messageReactionRemoveEmoji: SharedFlow<MessageReactionRemoveEmoji>
        get() = eventFlow(
            DiscordEvent.MESSAGE_REACTION_REMOVE_EMOJI,
            MessageReactionRemoveEmoji.serializer(),
            GatewayIntent.GUILD_MESSAGE_REACTIONS,
            GatewayIntent.DIRECT_MESSAGE_REACTIONS
        )

    public val messagePollVoteAdd: SharedFlow<MessagePollVote>
        get() = eventFlow(
            DiscordEvent.MESSAGE_POLL_VOTE_ADD,
            MessagePollVote.serializer(),
            GatewayIntent.GUILD_MESSAGE_POLLS,
            GatewayIntent.DIRECT_MESSAGE_POLLS
        )

    public val messagePollVoteRemove: SharedFlow<MessagePollVote>
        get() = eventFlow(
            DiscordEvent.MESSAGE_POLL_VOTE_REMOVE,
            MessagePollVote.serializer(),
            GatewayIntent.GUILD_MESSAGE_POLLS,
            GatewayIntent.DIRECT_MESSAGE_POLLS
        )

    public val typingStart: SharedFlow<TypingStart>
        get() = eventFlow(
            DiscordEvent.TYPING_START,
            TypingStart.serializer(),
            GatewayIntent.GUILD_MESSAGE_TYPING,
            GatewayIntent.DIRECT_MESSAGE_TYPING
        )

    public val presenceUpdate: SharedFlow<PresenceUpdate>
        get() = eventFlow(DiscordEvent.PRESENCE_UPDATE, PresenceUpdate.serializer(), GatewayIntent.GUILD_PRESENCES)

    // =========================================================================
    // Voice, Stage, Scheduled Events, AutoMod, Soundboard, Monetization
    // =========================================================================

    public val voiceStateUpdate: SharedFlow<VoiceState>
        get() = eventFlow(DiscordEvent.VOICE_STATE_UPDATE, VoiceState.serializer(), GatewayIntent.GUILD_VOICE_STATES)

    public val voiceServerUpdate: SharedFlow<VoiceServerUpdate>
        get() = eventFlow(DiscordEvent.VOICE_SERVER_UPDATE, VoiceServerUpdate.serializer())

    public val voiceChannelEffectSend: SharedFlow<VoiceChannelEffectSend>
        get() = eventFlow(
            DiscordEvent.VOICE_CHANNEL_EFFECT_SEND,
            VoiceChannelEffectSend.serializer(),
            GatewayIntent.GUILD_VOICE_STATES
        )

    public val stageInstanceCreate: SharedFlow<StageInstance>
        get() = eventFlow(DiscordEvent.STAGE_INSTANCE_CREATE, StageInstance.serializer(), GatewayIntent.GUILDS)

    public val stageInstanceUpdate: SharedFlow<StageInstance>
        get() = eventFlow(DiscordEvent.STAGE_INSTANCE_UPDATE, StageInstance.serializer(), GatewayIntent.GUILDS)

    public val stageInstanceDelete: SharedFlow<StageInstance>
        get() = eventFlow(DiscordEvent.STAGE_INSTANCE_DELETE, StageInstance.serializer(), GatewayIntent.GUILDS)

    public val guildScheduledEventCreate: SharedFlow<GuildScheduledEvent>
        get() = eventFlow(
            DiscordEvent.GUILD_SCHEDULED_EVENT_CREATE,
            GuildScheduledEvent.serializer(),
            GatewayIntent.GUILD_SCHEDULED_EVENTS
        )

    public val guildScheduledEventUpdate: SharedFlow<GuildScheduledEvent>
        get() = eventFlow(
            DiscordEvent.GUILD_SCHEDULED_EVENT_UPDATE,
            GuildScheduledEvent.serializer(),
            GatewayIntent.GUILD_SCHEDULED_EVENTS
        )

    public val guildScheduledEventDelete: SharedFlow<GuildScheduledEvent>
        get() = eventFlow(
            DiscordEvent.GUILD_SCHEDULED_EVENT_DELETE,
            GuildScheduledEvent.serializer(),
            GatewayIntent.GUILD_SCHEDULED_EVENTS
        )

    public val guildScheduledEventUserAdd: SharedFlow<GuildScheduledEventUserEvent>
        get() = eventFlow(
            DiscordEvent.GUILD_SCHEDULED_EVENT_USER_ADD,
            GuildScheduledEventUserEvent.serializer(),
            GatewayIntent.GUILD_SCHEDULED_EVENTS
        )

    public val guildScheduledEventUserRemove: SharedFlow<GuildScheduledEventUserEvent>
        get() = eventFlow(
            DiscordEvent.GUILD_SCHEDULED_EVENT_USER_REMOVE,
            GuildScheduledEventUserEvent.serializer(),
            GatewayIntent.GUILD_SCHEDULED_EVENTS
        )

    public val autoModerationRuleCreate: SharedFlow<AutoModerationRule>
        get() = eventFlow(
            DiscordEvent.AUTO_MODERATION_RULE_CREATE,
            AutoModerationRule.serializer(),
            GatewayIntent.AUTO_MODERATION_CONFIGURATION
        )

    public val autoModerationRuleUpdate: SharedFlow<AutoModerationRule>
        get() = eventFlow(
            DiscordEvent.AUTO_MODERATION_RULE_UPDATE,
            AutoModerationRule.serializer(),
            GatewayIntent.AUTO_MODERATION_CONFIGURATION
        )

    public val autoModerationRuleDelete: SharedFlow<AutoModerationRule>
        get() = eventFlow(
            DiscordEvent.AUTO_MODERATION_RULE_DELETE,
            AutoModerationRule.serializer(),
            GatewayIntent.AUTO_MODERATION_CONFIGURATION
        )

    public val autoModerationActionExecution: SharedFlow<AutoModerationActionExecution>
        get() = eventFlow(
            DiscordEvent.AUTO_MODERATION_ACTION_EXECUTION,
            AutoModerationActionExecution.serializer(),
            GatewayIntent.AUTO_MODERATION_EXECUTION
        )

    public val guildSoundboardSoundCreate: SharedFlow<SoundboardSound>
        get() = eventFlow(
            DiscordEvent.GUILD_SOUNDBOARD_SOUND_CREATE,
            SoundboardSound.serializer(),
            GatewayIntent.GUILD_EXPRESSIONS
        )

    public val guildSoundboardSoundUpdate: SharedFlow<SoundboardSound>
        get() = eventFlow(
            DiscordEvent.GUILD_SOUNDBOARD_SOUND_UPDATE,
            SoundboardSound.serializer(),
            GatewayIntent.GUILD_EXPRESSIONS
        )

    public val guildSoundboardSoundDelete: SharedFlow<GuildSoundboardSoundDelete>
        get() = eventFlow(
            DiscordEvent.GUILD_SOUNDBOARD_SOUND_DELETE,
            GuildSoundboardSoundDelete.serializer(),
            GatewayIntent.GUILD_EXPRESSIONS
        )

    public val guildSoundboardSoundsUpdate: SharedFlow<GuildSoundboardSoundsUpdate>
        get() = eventFlow(
            DiscordEvent.GUILD_SOUNDBOARD_SOUNDS_UPDATE,
            GuildSoundboardSoundsUpdate.serializer(),
            GatewayIntent.GUILD_EXPRESSIONS
        )

    public val soundboardSounds: SharedFlow<SoundboardSounds>
        get() = eventFlow(DiscordEvent.SOUNDBOARD_SOUNDS, SoundboardSounds.serializer())

    public val entitlementCreate: SharedFlow<Entitlement>
        get() = eventFlow(DiscordEvent.ENTITLEMENT_CREATE, Entitlement.serializer())

    public val entitlementUpdate: SharedFlow<Entitlement>
        get() = eventFlow(DiscordEvent.ENTITLEMENT_UPDATE, Entitlement.serializer())

    public val entitlementDelete: SharedFlow<Entitlement>
        get() = eventFlow(DiscordEvent.ENTITLEMENT_DELETE, Entitlement.serializer())

    public val subscriptionCreate: SharedFlow<Subscription>
        get() = eventFlow(DiscordEvent.SUBSCRIPTION_CREATE, Subscription.serializer())

    public val subscriptionUpdate: SharedFlow<Subscription>
        get() = eventFlow(DiscordEvent.SUBSCRIPTION_UPDATE, Subscription.serializer())

    public val subscriptionDelete: SharedFlow<Subscription>
        get() = eventFlow(DiscordEvent.SUBSCRIPTION_DELETE, Subscription.serializer())
}
