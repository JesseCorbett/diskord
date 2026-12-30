# Module diskord-models

Pure Kotlin Multiplatform data models, `kotlinx.serialization` serializers, bitfield flags, and API payloads for Discord API v10. Has no HTTP or WebSocket client dependencies and targets JVM, JS, WasmJS, WasmWasi, macOS, Linux, and Windows.

# Package com.jessecorbett.diskord

Root DSL marker annotations (`DiskordDsl`) shared across Diskord builders.

# Package com.jessecorbett.diskord.api

Common API-level definitions such as `DiscordUserType` (`BOT`, `BEARER`).

# Package com.jessecorbett.diskord.api.application

Models for Discord Application endpoints, including application emojis, application identities, and OAuth2 authorization metadata.

# Package com.jessecorbett.diskord.api.automod

Models for Discord Auto Moderation rules, trigger metadata, and moderation actions.

# Package com.jessecorbett.diskord.api.channel

Request and response models for channels, messages, polls, threads, embeds, pins, and channel webhooks.

# Package com.jessecorbett.diskord.api.common

Core shared Discord entities (`Guild`, `Channel`, `Message`, `User`, `Role`, `Emoji`, `Sticker`, `Attachment`, `FileData`, `Permissions`, `Invite`, `VoiceState`, and all Components V2 types).

# Package com.jessecorbett.diskord.api.common.audit

Models and polymorphic serializers for Discord guild audit log entries and change deltas (`AuditLogEntry`, `AuditLogChange`).

# Package com.jessecorbett.diskord.api.event

Models for Guild Scheduled Events, recurrence rules, and event user lists.

# Package com.jessecorbett.diskord.api.exceptions

Typed exception hierarchy thrown by Diskord REST and Gateway clients (`DiscordException`, `DiscordRateLimitException`, `DiscordNotFoundException`, `DiscordBadPermissionsException`, etc.).

# Package com.jessecorbett.diskord.api.gateway

Gateway close codes (`WebSocketCloseCode`) and reconnect/session-invalidation metadata.

# Package com.jessecorbett.diskord.api.gateway.commands

Outgoing Discord Gateway command payloads (`IdentifyShard`, `Resume`, `UpdateStatus`, `RequestGuildMembers`, `RequestSoundboardSounds`, `RequestChannelInfo`).

# Package com.jessecorbett.diskord.api.gateway.events

Incoming Discord Gateway dispatch event types (`DiscordEvent`, `Ready`, `CreatedGuild`, `UnavailableGuild`, `MessageUpdate`, `TypingStart`, `VoiceChannelStatusUpdate`, `SoundboardSounds`, etc.).

# Package com.jessecorbett.diskord.api.gateway.model

Gateway protocol framing (`GatewayMessage`, `OpCode`), intents (`GatewayIntent`, `GatewayIntents`), and presence/activity models.

# Package com.jessecorbett.diskord.api.global

Models for global and current-user endpoints (`GatewayUrl`, `GatewayBotUrl`, `PartialGuild`, `CreateDM`, `ModifyUser`).

# Package com.jessecorbett.diskord.api.guild

Request and response models for guild management (channels, roles, members, bans, emojis, stickers, templates, onboarding, widgets, and active threads).

# Package com.jessecorbett.diskord.api.interaction

Interaction payloads (`ApplicationCommand`, `MessageComponent`, `AutocompletePrompt`, `ModalSubmit`, `InteractionPing`), option responses, resolved data, and command creation/patching models.

# Package com.jessecorbett.diskord.api.interaction.callback

Interaction callback response types (`ChannelMessageWithSource`, `DeferredChannelMessageWithSource`, `UpdateMessage`, `DeferredUpdateMessage`, `ApplicationCommandAutocompleteResult`, `CreateModalResult`, `LaunchActivity`) and callback flags (`IS_COMPONENTS_V2`, `EPHEMERAL`, etc.).

# Package com.jessecorbett.diskord.api.interaction.command

Application command definitions, option schemas, command types, and guild command permission models.

# Package com.jessecorbett.diskord.api.invite

Models for invite target users and invite job status endpoints.

# Package com.jessecorbett.diskord.api.lobby

Models for Discord Social SDK lobbies and lobby members.

# Package com.jessecorbett.diskord.api.monetization

Models for application SKUs, entitlements, and user subscriptions.

# Package com.jessecorbett.diskord.api.onboarding

Models for guild onboarding prompts, options, and onboarding configuration.

# Package com.jessecorbett.diskord.api.soundboard

Models for guild and default Discord soundboard sounds.

# Package com.jessecorbett.diskord.api.stage

Models for Stage Instances and stage privacy levels.

# Package com.jessecorbett.diskord.api.webhook

Request models for executing and editing webhook and interaction follow-up messages.

# Package com.jessecorbett.diskord.util

Shared JSON configurations (`defaultJson`, `omitNullsJson`) and `@DiskordInternals` opt-in marker.
