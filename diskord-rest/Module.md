# Module diskord-rest

Typed, rate-limit-aware Ktor HTTP clients for the Discord REST API v10.

All clients delegate to a shared [com.jessecorbett.diskord.internal.client.RestClient] which tracks per-route buckets and global rate limits, handles automatic 429 retries, and encodes `X-Audit-Log-Reason` headers. Low-level REST modules depend only on `slf4j-api` on JVM (no `slf4j-simple` bundled).

# Package com.jessecorbett.diskord.api.application

`ApplicationClient` for current application info, role connection metadata, application emojis, and application identities.

# Package com.jessecorbett.diskord.api.automod

`AutoModerationClient` for creating, listing, editing, and deleting guild Auto Moderation rules.

# Package com.jessecorbett.diskord.api.channel

`ChannelClient` for messages, multipart file uploads, embeds/components, reactions, pins, threads, polls, invites, and channel webhooks.

# Package com.jessecorbett.diskord.api.event

`GuildScheduledEventClient` for managing guild scheduled events and querying interested users.

# Package com.jessecorbett.diskord.api.global

`GlobalClient` for gateway discovery (`/gateway`, `/gateway/bot`), voice regions, invites, and current-user helpers.

# Package com.jessecorbett.diskord.api.guild

`GuildClient` for guild settings, channels, roles, members, bans, emojis, stickers, audit logs, widgets, welcome screens, onboarding, and templates.

# Package com.jessecorbett.diskord.api.interaction

`CommandClient` for managing global/guild application commands and permissions, and `InteractionClient` for responding to interactions and managing follow-up messages.

# Package com.jessecorbett.diskord.api.invite

`InviteClient` for fetching, deleting, and managing target users on Discord invites.

# Package com.jessecorbett.diskord.api.lobby

`LobbyClient` for creating and managing Discord lobbies and linked channels.

# Package com.jessecorbett.diskord.api.monetization

`EntitlementClient` and `SubscriptionClient` for SKUs, entitlements, test entitlements, and subscriptions.

# Package com.jessecorbett.diskord.api.soundboard

`SoundboardClient` for default and guild soundboard sounds and sending soundboard effects.

# Package com.jessecorbett.diskord.api.stage

`StageInstanceClient` for creating, fetching, updating, and deleting stage instances.

# Package com.jessecorbett.diskord.api.template

`TemplateClient` for fetching server templates by template code.

# Package com.jessecorbett.diskord.api.user

`UserClient` for fetching users, modifying the current bot user, listing guilds, creating DMs, and role connections.

# Package com.jessecorbett.diskord.api.webhook

`WebhookClient` for managing webhooks and executing/editing/deleting webhook messages (including Slack and GitHub compatible endpoints).

# Package com.jessecorbett.diskord.internal.client

`RestClient` interface and `DefaultRestClient` Ktor implementation with rate-limit bucket tracking and customizable HTTP engines.
