# Diskord SDK vs Discord API v10: Comprehensive Discrepancy Audit

**Document Version**: 2026-10-02  
**Status**: Definitive Audit Deliverable  
**Standard**: Official Discord API Documentation v10 (`/Users/jessecorbett/Projects/discord-api-docs`)  
**Target Codebase**: Diskord Kotlin Multiplatform SDK (`/Users/jessecorbett/Projects/diskord`)  
**Compilation Agent**: Documentation Deliverable Compiler Worker (`teamwork_preview_worker_m4_compiler`)  

---

## 1. Executive Summary & Audit Statistics

### 1.1 Executive Summary

This deliverable provides the exhaustive, forensic specification audit between the official Discord API v10 documentation (`discord-api-docs`) and the Diskord Kotlin Multiplatform SDK (`diskord`). Every REST API endpoint, data model, WebSocket Gateway opcode, close code, intent bitmask, and dispatch event documented in Discord API v10 has been cross-referenced against Diskord's `:diskord-models`, `:diskord-rest`, `:diskord-gateway`, `:diskord-bot`, and `:diskord-util` modules.

A total of **127 verified discrepancies** were cataloged across the SDK:
1. **WebSocket Gateway & Events (Milestone 1)**: **48 discrepancies** (`GW-001` through `GW-048`), including fatal infinite reconnection loops on unrecoverable close codes, inverted heartbeat protocol violations, missing privileged intents (`MESSAGE_CONTENT`), event dispatcher cross-wiring bugs, and 32 unhandled Gateway dispatch events.
2. **Core REST Resources (Milestone 2)**: **34 discrepancies** (`REST-CORE-001` through `REST-CORE-034`), including HTTP method inversions (PUT instead of DELETE for unpinning), dropped request bodies in permission edits, inverted guild prune parameters, missing channel polymorphic serializers crashing runtime deserialization, and missing audit log action types.
3. **Specialized REST Resources & Interactions (Milestone 3)**: **45 discrepancies** (`REST-SPEC-001` through `REST-SPEC-045`), including completely missing client classes (`UserClient`, `ApplicationClient`, `SoundboardClient`, `SubscriptionClient`, `LobbyClient`, `ApplicationIdentityProfileClient`), webhook enum ordinal shifts, component parser fatal crashes on modern UI elements (types 9–23), and runtime type mismatches in interaction callbacks.

All findings are documented with exact file paths, line numbers, official doc section anchors, behavioral contrasts, and concrete Kotlin remediation code.

---

### 1.2 Global Discrepancy Statistics

#### Discrepancies by Module & Domain
| Module / Domain | Scope | Discrepancy IDs | Total |
|---|---|---|:---:|
| **Gateway & WebSocket Protocol** | Opcodes, Close Codes, Intents, Payloads, Lifecycle, Events | `GW-001` – `GW-048` | **48** |
| **Core REST Resources** | Channel, Message, Guild, Guild Template, Scheduled Events, Audit Log | `REST-CORE-001` – `REST-CORE-034` | **34** |
| **Specialized REST Resources & Interactions** | User, Application, Application Identity Profiles, Webhooks, Invites, Stages, AutoMod, Monetization, Interactions, Components, Emojis | `REST-SPEC-001` – `REST-SPEC-045` | **45** |
| **Total Verified Discrepancies** | | | **127** |

#### Discrepancies by Severity
| Severity Level | Gateway (`GW`) | Core REST (`REST-CORE`) | Specialized REST (`REST-SPEC`) | Global Total | Description & Impact |
|---|:---:|:---:|:---:|:---:|---|
| **Critical Bug / Fatal Failure** | 11 | 4 | 8 | **23** | Causes immediate process crash, infinite reconnect loop, IP rate limit ban, fatal serialization exception, or protocol rejection. |
| **High Severity / Major Gap** | 23 | 10 | 18 | **51** | Broken API route, missing client class, HTTP verb inversion, dropped request body, or missing privileged intent. |
| **Medium Severity / Spec Desync** | 11 | 15 | 16 | **42** | Missing optional parameters, modern models/fields, enum incompleteness, or deprecated API usage. |
| **Low Severity / Hygiene & Docs** | 3 | 5 | 3 | **11** | KDoc conceptual inaccuracies, naming typos without serialization impact, or missing convenience operators. |
| **Total** | **48** | **34** | **45** | **127** | |

---

## 2. Documentation & SDK Scope Matrix

The following matrix maps all official Discord API documentation files across `developers/resources/*.mdx`, `developers/interactions/*.mdx`, and `developers/events/*.mdx` against Diskord's SDK architecture, detailing endpoint/event counts, client classes, model locations, implementation status, and associated discrepancy items. The matrix covers all 26 REST and Interaction specification documents encompassing exactly **241 REST endpoints** (plus 82 Gateway events and 21 interactive component types). In the Diskord SDK, 0 client methods and 0 models exist for `application-identity-profile.mdx`.

| # | Official Doc File (`discord-api-docs`) | Documented Scope | Official API Endpoints / Events | Diskord SDK Client | Diskord Model Package | Parity Status | Discrepancies |
|:---:|---|---|:---:|---|---|:---:|---|
| 1 | `developers/events/gateway.mdx` | Gateway Architecture, Lifecycle, Opcodes, Close Codes, Intents | 13 Opcodes, 14 Close Codes, 20 Intents, 8 Client Commands | `SocketManager`, `GatewaySession` | `com.jessecorbett.diskord.api.gateway` | **Defective** | `GW-001` – `GW-016`, `GW-041` – `GW-048` |
| 2 | `developers/events/gateway-events.mdx` | Gateway Dispatch Events & Payloads | 82 Receive & Dispatch Events | `EventDispatcher`, `GatewaySession` | `com.jessecorbett.diskord.api.gateway.events` | **Defective** | `GW-017` – `GW-040` |
| 3 | `developers/resources/channel.mdx` | Channel CRUD, Permissions, Pins, Threads, Follows | 34 Endpoints | `ChannelClient` | `com.jessecorbett.diskord.api.channel`, `api.common` | **Partial** | `REST-CORE-001` – `REST-CORE-008`, `REST-CORE-012` |
| 4 | `developers/resources/message.mdx` | Messages, Reactions, Polls, Attachments, Embeds | 26 Endpoints | `ChannelClient` | `com.jessecorbett.diskord.api.common.Message`, `Reaction` | **Defective** | `REST-CORE-009` – `REST-CORE-011`, `REST-CORE-013`, `REST-CORE-014` |
| 5 | `developers/resources/guild.mdx` | Guild CRUD, Members, Roles, Bans, Pruning, Onboarding, Incidents | 48 Endpoints | `GuildClient` | `com.jessecorbett.diskord.api.guild`, `api.common.Guild` | **Partial** | `REST-CORE-015` – `REST-CORE-025` |
| 6 | `developers/resources/guild-template.mdx` | Guild Templates & Creation | 6 Endpoints | `TemplateClient` | `com.jessecorbett.diskord.api.common.Template` | **Defective** | `REST-CORE-026`, `REST-CORE-027` |
| 7 | `developers/resources/guild-scheduled-event.mdx` | Scheduled Events & Recurrence Rules | 6 Endpoints | `GuildClient` | `com.jessecorbett.diskord.api.guild.GuildScheduledEvent` | **Partial** | `REST-CORE-028` |
| 8 | `developers/resources/audit-log.mdx` | Audit Log Entries, Action Types, Changes | 1 Endpoint, 50+ Actions | `GuildClient` | `com.jessecorbett.diskord.api.common.AuditLog` | **Defective** | `REST-CORE-029` – `REST-CORE-034` |
| 9 | `developers/resources/user.mdx` | User Profiles, Role Connections, Connections | 9 Endpoints | Missing `UserClient` (partial in `GlobalClient`) | `com.jessecorbett.diskord.api.common.User` | **Missing Client** | `REST-SPEC-001` – `REST-SPEC-005` |
| 10 | `developers/resources/application.mdx` | Bot Application Details, Activity Instances | 3 Endpoints | Missing `ApplicationClient` | Partial in `api.common` | **Missing Client** | `REST-SPEC-006`, `REST-SPEC-007` |
| 11 | `developers/resources/application-role-connection-metadata.mdx` | Application Role Connection Metadata | 2 Endpoints | Missing | Missing | **Missing** | `REST-SPEC-008` |
| 12 | `developers/resources/emoji.mdx` | Guild & Application Custom Emojis | 10 Endpoints | `GuildClient` (guild only; application missing) | `com.jessecorbett.diskord.api.common.Emoji` | **Partial** | `REST-SPEC-009` |
| 13 | `developers/resources/soundboard.mdx` | Soundboard Sounds CRUD & Send Sound | 7 Endpoints | Missing `SoundboardClient` | Missing | **Missing** | `REST-SPEC-010` |
| 14 | `developers/resources/subscription.mdx` | App Store Subscriptions | 2 Endpoints | Missing `SubscriptionClient` | Missing | **Missing** | `REST-SPEC-011` |
| 15 | `developers/resources/lobby.mdx` | Multiplayer Matchmaking Lobbies | 15 Endpoints | Missing `LobbyClient` | Missing | **Missing** | `REST-SPEC-012` |
| 16 | `developers/resources/poll.mdx` | Poll Votes & Expiration | 3 Endpoints | Partial in `ChannelClient` | `com.jessecorbett.diskord.api.common.Poll` | **Defective** | `REST-SPEC-013` |
| 17 | `developers/resources/voice.mdx` | Voice Regions & Voice States | 5 Endpoints | Partial in `GlobalClient` (regions); missing states | `com.jessecorbett.diskord.api.common.VoiceState` | **Partial** | `REST-SPEC-014`, `REST-SPEC-015` |
| 18 | `developers/topics/oauth2.mdx` | Bot Application & Current Auth Token | 2 Endpoints | Missing in `GlobalClient` | Missing | **Missing** | `REST-SPEC-016` |
| 19 | `developers/resources/webhook.mdx` | Webhooks CRUD & Execution | 12 Endpoints | `WebhookClient` | `com.jessecorbett.diskord.api.common.Webhook` | **Defective** | `REST-SPEC-017` – `REST-SPEC-022` |
| 20 | `developers/resources/invite.mdx` | Invites & Target Users | 8 Endpoints | `InviteClient` | `com.jessecorbett.diskord.api.common.Invite` | **Defective** | `REST-SPEC-023` – `REST-SPEC-025` |
| 21 | `developers/resources/stage-instance.mdx` | Live Stage Instances | 4 Endpoints | `StageInstanceClient` | `com.jessecorbett.diskord.api.stage.StageInstance` | **Partial** | `REST-SPEC-026` |
| 22 | `developers/resources/auto-moderation.mdx` | Auto Moderation Rules & Execution | 5 Endpoints | `AutoModerationClient` | `com.jessecorbett.diskord.api.automod.AutoModerationRule` | **Partial** | `REST-SPEC-027`, `REST-SPEC-028` |
| 23 | `developers/resources/entitlement.mdx` | Monetization Entitlements | 7 Endpoints | `EntitlementClient` | `com.jessecorbett.diskord.api.monetization.Entitlement` | **Partial** | `REST-SPEC-029`, `REST-SPEC-030` |
| 24 | `developers/resources/sku.mdx` | Monetization SKUs | 1 Endpoint | `EntitlementClient` | `com.jessecorbett.diskord.api.monetization.Sku` | **Partial** | `REST-SPEC-031` |
| 25 | `developers/components/reference.mdx` | Interactive Components (Rows, Buttons, Selects, Modals) | 21 Types | Embedded in Message/Interaction Clients | `com.jessecorbett.diskord.api.common.Message` | **Defective** | `REST-SPEC-032` – `REST-SPEC-034` |
| 26 | `developers/interactions/application-commands.mdx` | Slash Commands, User/Message Commands, Permissions | 11 Endpoints | `CommandClient` | `com.jessecorbett.diskord.api.interaction.command` | **Defective** | `REST-SPEC-035` – `REST-SPEC-040` |
| 27 | `developers/interactions/receiving-and-responding.mdx` | Interaction Responses & Payloads | 2 Endpoints | `InteractionClient` | `com.jessecorbett.diskord.api.interaction` | **Defective** | `REST-SPEC-041` – `REST-SPEC-043` |
| 28 | `developers/resources/sticker.mdx` | Nitro & Guild Stickers, Packs | 7 Endpoints | `GlobalClient`, `GuildClient` | `com.jessecorbett.diskord.api.common.Sticker` | **Partial** | `REST-SPEC-044` |
| 29 | `developers/resources/application-identity-profile.mdx` | User Application Identities & Game Stats Profile | 5 Endpoints | Missing User Profile & Identities client (`ApplicationIdentityProfileClient`) | Missing | **Defective / Missing** | `REST-SPEC-045` |
| **Total** | **29 Specification Documents** | **Full Discord API v10 Surface** | **241 REST Endpoints**, 82 Gateway Events, 21 Component Types | **10 Clients Present / 6 Missing** | — | **5 Defective, 7 Partial, 6 Missing** | **127 Discrepancies** |

---

## 3. WebSocket Gateway & Events Discrepancy Catalog (`GW-001` – `GW-048`)

This module covers all discrepancies identified between Discord API v10 Gateway documentation (`developers/events/gateway.mdx`, `developers/events/gateway-events.mdx`, `developers/topics/opcodes-and-status-codes.mdx`) and Diskord's `:diskord-gateway`, `:diskord-models`, and `:diskord-bot` modules.

---

### Category 1: Gateway Opcodes & Close Codes

#### GW-001: Missing Gateway Opcode 31 (`REQUEST_SOUNDBOARD_SOUNDS`)
- **Severity / Category**: High / Missing Gateway Opcode
- **Documentation Reference**: `developers/topics/opcodes-and-status-codes.mdx#gateway-gateway-opcodes`, `developers/events/gateway-events.mdx#request-soundboard-sounds`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/model/GatewayMessage.kt:33-93` (`OpCode` enum)
- **Description**: Discord API defines Opcode 31 (`Request Soundboard Sounds`), a client-send opcode used to request soundboard sounds across a specified collection of guilds. Diskord's `OpCode` enum only implements opcodes -1, 0, 1, 2, 3, 4, 6, 7, 8, 9, 10, and 11. Opcode 31 is completely missing, preventing applications from querying soundboard sound catalogs over the WebSocket.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/model/GatewayMessage.kt (OpCode enum):
/**
 * Sent to request soundboard sounds for a list of guilds.
 */
REQUEST_SOUNDBOARD_SOUNDS(31),
```

---

#### GW-002: Missing Gateway Opcode 43 (`REQUEST_CHANNEL_INFO`)
- **Severity / Category**: High / Missing Gateway Opcode
- **Documentation Reference**: `developers/topics/opcodes-and-status-codes.mdx#gateway-gateway-opcodes`, `developers/events/gateway-events.mdx#request-channel-info`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/model/GatewayMessage.kt:33-93` (`OpCode` enum)
- **Description**: Discord API defines Opcode 43 (`Request Channel Info`), a client-send opcode used to request ephemeral channel data (such as active voice status and channel start times) for channels in a guild. Diskord does not define Opcode 43 in `OpCode`, making it impossible for clients to request channel info over the WebSocket.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/model/GatewayMessage.kt (OpCode enum):
/**
 * Sent to request ephemeral channel data for channels in a guild.
 */
REQUEST_CHANNEL_INFO(43),
```

---

#### GW-003: Conceptual KDoc Mismatches for OpCode 1 (`HEARTBEAT`) and OpCode 4 (`VOICE_STATE_UPDATE`)
- **Severity / Category**: Low / Documentation Mismatch
- **Documentation Reference**: `developers/topics/opcodes-and-status-codes.mdx#gateway-gateway-opcodes`, `developers/events/gateway.mdx#heartbeat-requests`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/model/GatewayMessage.kt:44-47, 59-62`
- **Description**:
  1. In `GatewayMessage.kt:45`, the KDoc for `HEARTBEAT(1)` reads: `"Connection heartbeat, requesting a [OpCode.HEARTBEAT_ACK]."`. In Discord's architecture, Opcode 1 is sent bidirectionally; when the server sends Opcode 1, it requests the client to immediately reply with Opcode 1 (`HEARTBEAT`), not `HEARTBEAT_ACK`.
  2. In `GatewayMessage.kt:60`, the KDoc for `VOICE_STATE_UPDATE(4)` reads: `"Received when a user join/leaves/moves voice servers."`. Opcode 4 is strictly a client Send opcode (`Update Voice State`). The server event dispatched to the client is a Dispatch (Opcode 0) with event name `VOICE_STATE_UPDATE`.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/model/GatewayMessage.kt:
/**
 * Connection heartbeat, sent periodically by client to maintain connection, or by server requesting an immediate heartbeat.
 */
HEARTBEAT(1),

/**
 * Sent by client to join, leave, or move between voice channels.
 */
VOICE_STATE_UPDATE(4),
```

---

#### GW-004: Infinite Reconnection Loop on Fatal Non-Reconnectable Close Codes
- **Severity / Category**: Critical Bug / Broken Reconnection Loop
- **Documentation Reference**: `developers/topics/opcodes-and-status-codes.mdx#gateway-gateway-close-event-codes`
- **SDK Reference**: `diskord-gateway/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/SocketManager.kt:38-43, 91-104`
- **Description**: Discord API explicitly designates six close codes as non-reconnectable (`Reconnect = false`):
  - `4004` (Authentication failed - invalid bot token)
  - `4010` (Invalid shard)
  - `4011` (Sharding required)
  - `4012` (Invalid API version)
  - `4013` (Invalid intent(s))
  - `4014` (Disallowed intent(s) - unapproved privileged intent)
  In `SocketManager.kt:38-43`:
  ```kotlin
  suspend fun open() {
      running = true
      while (running) {
          initializeNewConnection()
      }
  }
  ```
  And in `initializeNewConnection()` lines 91-104, when a close reason is received, the code logs the reason but **never** sets `running = false`. When Discord disconnects a client with 4004 (invalid token) or 4014 (disallowed intent), `SocketManager` immediately loops and reconnects in an infinite, unthrottled loop, triggering IP rate limits and temporary or permanent IP bans from Cloudflare/Discord.
- **Proposed Fix**:
```kotlin
// In diskord-gateway/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/SocketManager.kt:
val closeCode = WebSocketCloseCode.entries.find { it.code == closeReason.code }
if (closeCode?.isReconnectable == false) {
    logger.error { "Fatal close code received: $closeCode (code=${closeReason.code}). Halting reconnection loop." }
    running = false
}
```

---

#### GW-005: Missing Reconnect Metadata on `WebSocketCloseCode`
- **Severity / Category**: Medium / Missing Metadata
- **Documentation Reference**: `developers/topics/opcodes-and-status-codes.mdx#gateway-gateway-close-event-codes`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/WebSocketCloseCode.kt:8-130`
- **Description**: `WebSocketCloseCode` defines close codes 1000–1015 and 4000–4014, but does not model whether reconnection is permitted per Discord's official table. Without an `isReconnectable: Boolean` property, consumers and socket managers cannot make programmatic decisions about reconnection.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/WebSocketCloseCode.kt:
public enum class WebSocketCloseCode(public val code: Short, public val isReconnectable: Boolean = true) {
    // ...
    AUTHENTICATION_FAILED(4004, isReconnectable = false),
    // ...
    INVALID_SHARD(4010, isReconnectable = false),
    SHARDING_REQUIRED(4011, isReconnectable = false),
    INVALID_API_VERSION(4012, isReconnectable = false),
    INVALID_INTENTS(4013, isReconnectable = false),
    DISALLOWED_INTENTS(4014, isReconnectable = false);
}
```

---

### Category 2: Gateway Intents & GatewayIntentsComputer

#### GW-006: Missing Privileged Intent `MESSAGE_CONTENT` (`1 << 15`)
- **Severity / Category**: Critical Bug / Missing Privileged Gateway Intent
- **Documentation Reference**: `developers/events/gateway.mdx#gateway-intents` (line 405), `developers/events/gateway.mdx#privileged-intents` (line 451)
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/model/GatewayIntent.kt:14-167`
- **Description**: Discord introduced `MESSAGE_CONTENT` (`1 << 15` / `0x00008000`) as a privileged intent in API v8 and made it required in v10 for bots to receive message content, embeds, attachments, and components in message events. In Diskord, `GatewayIntent` stops at `DIRECT_MESSAGE_TYPING(0x00004000)`. Bots running on Diskord cannot access message text or command prefixes in guilds without this intent.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/model/GatewayIntent.kt:
/**
 * Enables access to [Message.content], [Message.embeds], [Message.attachments], and [Message.components].
 *
 * *Note: This intent is privileged and requires verification or portal enablement.*
 */
MESSAGE_CONTENT(0x00008000, privileged = true),
```

---

#### GW-007: Missing Gateway Intent `GUILD_SCHEDULED_EVENTS` (`1 << 16`)
- **Severity / Category**: High / Missing Gateway Intent
- **Documentation Reference**: `developers/events/gateway.mdx#gateway-intents` (line 407)
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/model/GatewayIntent.kt:14-167`
- **Description**: Discord API defines intent `GUILD_SCHEDULED_EVENTS` (`1 << 16` / `0x00010000` / 65536) which controls subscription to `GUILD_SCHEDULED_EVENT_CREATE`, `GUILD_SCHEDULED_EVENT_UPDATE`, `GUILD_SCHEDULED_EVENT_DELETE`, `GUILD_SCHEDULED_EVENT_USER_ADD`, and `GUILD_SCHEDULED_EVENT_USER_REMOVE`. Absent in `GatewayIntent`.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/model/GatewayIntent.kt:
/**
 * Subscribe to guild scheduled event dispatches.
 */
GUILD_SCHEDULED_EVENTS(0x00010000),
```

---

#### GW-008: Missing Gateway Intent `AUTO_MODERATION_CONFIGURATION` (`1 << 20`)
- **Severity / Category**: High / Missing Gateway Intent
- **Documentation Reference**: `developers/events/gateway.mdx#gateway-intents` (line 414)
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/model/GatewayIntent.kt:14-167`
- **Description**: Discord API defines intent `AUTO_MODERATION_CONFIGURATION` (`1 << 20` / `0x00100000` / 1048576) which controls subscription to `AUTO_MODERATION_RULE_CREATE`, `AUTO_MODERATION_RULE_UPDATE`, and `AUTO_MODERATION_RULE_DELETE`. Absent in `GatewayIntent`.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/model/GatewayIntent.kt:
/**
 * Subscribe to Auto Moderation rule configuration events.
 */
AUTO_MODERATION_CONFIGURATION(0x00100000),
```

---

#### GW-009: Missing Gateway Intent `AUTO_MODERATION_EXECUTION` (`1 << 21`)
- **Severity / Category**: High / Missing Gateway Intent
- **Documentation Reference**: `developers/events/gateway.mdx#gateway-intents` (line 419)
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/model/GatewayIntent.kt:14-167`
- **Description**: Discord API defines intent `AUTO_MODERATION_EXECUTION` (`1 << 21` / `0x00200000` / 2097152) which controls subscription to `AUTO_MODERATION_ACTION_EXECUTION`. Absent in `GatewayIntent`.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/model/GatewayIntent.kt:
/**
 * Subscribe to Auto Moderation rule execution events.
 */
AUTO_MODERATION_EXECUTION(0x00200000),
```

---

#### GW-010: Missing Gateway Intent `GUILD_MESSAGE_POLLS` (`1 << 24`)
- **Severity / Category**: High / Missing Gateway Intent
- **Documentation Reference**: `developers/events/gateway.mdx#gateway-intents` (line 422)
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/model/GatewayIntent.kt:14-167`
- **Description**: Discord API defines intent `GUILD_MESSAGE_POLLS` (`1 << 24` / `0x01000000` / 16777216) which controls subscription to `MESSAGE_POLL_VOTE_ADD` and `MESSAGE_POLL_VOTE_REMOVE` in guild channels. Absent in `GatewayIntent`.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/model/GatewayIntent.kt:
/**
 * Subscribe to poll vote events in guild channels.
 */
GUILD_MESSAGE_POLLS(0x01000000),
```

---

#### GW-011: Missing Gateway Intent `DIRECT_MESSAGE_POLLS` (`1 << 25`)
- **Severity / Category**: High / Missing Gateway Intent
- **Documentation Reference**: `developers/events/gateway.mdx#gateway-intents` (line 426)
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/model/GatewayIntent.kt:14-167`
- **Description**: Discord API defines intent `DIRECT_MESSAGE_POLLS` (`1 << 25` / `0x02000000` / 33554432) which controls subscription to `MESSAGE_POLL_VOTE_ADD` and `MESSAGE_POLL_VOTE_REMOVE` in direct message channels. Absent in `GatewayIntent`.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/model/GatewayIntent.kt:
/**
 * Subscribe to poll vote events in direct messages.
 */
DIRECT_MESSAGE_POLLS(0x02000000),
```

---

#### GW-012: Outdated Intent Name `GUILD_BANS` vs Discord Canonical `GUILD_MODERATION` (`1 << 2`)
- **Severity / Category**: Medium / Outdated Intent Naming
- **Documentation Reference**: `developers/events/gateway.mdx#gateway-intents` (line 342)
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/model/GatewayIntent.kt:56`
- **Description**: Discord renamed `GUILD_BANS` to `GUILD_MODERATION` (`1 << 2`) to reflect that this intent now also covers audit log entry creation (`GUILD_AUDIT_LOG_ENTRY_CREATE`). Diskord only exposes `GUILD_BANS`.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/model/GatewayIntent.kt:
@Deprecated("Use GUILD_MODERATION instead.", ReplaceWith("GUILD_MODERATION"))
GUILD_BANS(0x00000004),

/**
 * Subscribe to guild moderation events:
 * - [DiscordEvent.GUILD_BAN_ADD]
 * - [DiscordEvent.GUILD_BAN_REMOVE]
 * - [DiscordEvent.GUILD_AUDIT_LOG_ENTRY_CREATE]
 */
GUILD_MODERATION(0x00000004),
```

---

#### GW-013: Outdated Intent Name `GUILD_EMOJI_AND_STICKERS` vs Discord Canonical `GUILD_EXPRESSIONS` (`1 << 3`)
- **Severity / Category**: Medium / Outdated Intent Naming
- **Documentation Reference**: `developers/events/gateway.mdx#gateway-intents` (line 347)
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/model/GatewayIntent.kt:59-70`
- **Description**: Discord renamed `GUILD_EMOJIS_AND_STICKERS` to `GUILD_EXPRESSIONS` (`1 << 3`) to encompass soundboard sound events (`GUILD_SOUNDBOARD_SOUND_*`). Diskord only has deprecated `GUILD_EMOJIS` and `GUILD_EMOJI_AND_STICKERS`.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/model/GatewayIntent.kt:
@Deprecated("Use GUILD_EXPRESSIONS instead.", ReplaceWith("GUILD_EXPRESSIONS"))
GUILD_EMOJI_AND_STICKERS(0x00000008),

/**
 * Subscribe to guild expressions:
 * - [DiscordEvent.GUILD_EMOJIS_UPDATE]
 * - [DiscordEvent.GUILD_STICKERS_UPDATE]
 * - [DiscordEvent.GUILD_SOUNDBOARD_SOUND_CREATE]
 * - [DiscordEvent.GUILD_SOUNDBOARD_SOUND_UPDATE]
 * - [DiscordEvent.GUILD_SOUNDBOARD_SOUND_DELETE]
 * - [DiscordEvent.GUILD_SOUNDBOARD_SOUNDS_UPDATE]
 */
GUILD_EXPRESSIONS(0x00000008),
```

---

#### GW-014: Intent Computation Bug in `GatewayIntentsComputer.onThreadMembersUpdatePrivileged`
- **Severity / Category**: High / Bot Intent Logic Bug
- **Documentation Reference**: `developers/events/gateway.mdx#gateway-intents` (lines 336-340), `developers/events/gateway.mdx#caveats` (lines 443-444)
- **SDK Reference**: `diskord-bot/src/commonMain/kotlin/com/jessecorbett/diskord/bot/GatewayIntentsComputer.kt:204-207`
- **Description**: Discord documentation states:
  > "To receive these updates for other users, request the `GUILD_MEMBERS` Gateway Intent."
  In `GatewayIntentsComputer.kt:204-207`:
  ```kotlin
  override fun onThreadMembersUpdatePrivileged(handler: suspend (ThreadMembersUpdate) -> Unit) {
      intents += GatewayIntent.GUILDS
      intents += GatewayIntent.GUILD_MESSAGES
  }
  ```
  `GatewayIntentsComputer` erroneously adds `GUILD_MESSAGES` instead of `GUILD_MEMBERS`, resulting in the bot failing to receive thread member update events for other users.
- **Proposed Fix**:
```kotlin
// In diskord-bot/src/commonMain/kotlin/com/jessecorbett/diskord/bot/GatewayIntentsComputer.kt:
override fun onThreadMembersUpdatePrivileged(handler: suspend (ThreadMembersUpdate) -> Unit) {
    intents += GatewayIntent.GUILDS
    intents += GatewayIntent.GUILD_MEMBERS
}
```

---

#### GW-015: Broken `GatewayIntents.plus` and `minus` Collection Operators
- **Severity / Category**: Medium / Dead Code / Broken Operator
- **Documentation Reference**: `developers/events/gateway.mdx#gateway-intents`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/model/GatewayIntent.kt:189, 197`
- **Description**: In `GatewayIntent.kt`:
  ```kotlin
  public operator fun plus(intents: Collection<GatewayIntent>): Unit = intents.forEach { plus(it.mask) }
  public operator fun minus(intents: Collection<GatewayIntent>): Unit = intents.forEach { minus(it.mask) }
  ```
  `GatewayIntents` is an immutable data class. Calling `plus(it.mask)` creates a new `GatewayIntents` instance and drops it. The function returns `Unit`. Users writing `intents + listOf(GatewayIntent.GUILDS)` get `Unit` and the operation is a complete no-op.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/model/GatewayIntent.kt:
public operator fun plus(intents: Collection<GatewayIntent>): GatewayIntents =
    GatewayIntents(intents.fold(value) { acc, intent -> acc or intent.mask })

public operator fun minus(intents: Collection<GatewayIntent>): GatewayIntents =
    GatewayIntents(intents.fold(value) { acc, intent -> acc and intent.mask.inv() })
```

---

#### GW-016: Runtime Exception in `GatewayIntents.of` on Empty Collection
- **Severity / Category**: Medium / Crash Bug
- **Documentation Reference**: `developers/events/gateway.mdx#gateway-intents`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/model/GatewayIntent.kt:222-231`
- **Description**: In `GatewayIntents.of`:
  ```kotlin
  public fun of(intents: Collection<GatewayIntent>): GatewayIntents {
      return GatewayIntents(intents.map { intent -> intent.mask }.reduce { left, right -> left or right })
  }
  ```
  Calling `GatewayIntents.of(emptyList())` or `GatewayIntents.of()` throws `UnsupportedOperationException: Empty collection can't be reduced.`.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/model/GatewayIntent.kt:
public fun of(intents: Collection<GatewayIntent>): GatewayIntents {
    return GatewayIntents(intents.fold(0) { acc, intent -> acc or intent.mask })
}
public fun of(vararg intents: GatewayIntent): GatewayIntents {
    return of(intents.toList())
}
```

---

### Category 3: Gateway Client Send Payloads

#### GW-017: `UpdateVoiceState` Non-nullable `channelId` and Invalid `limit` Field
- **Severity / Category**: Critical Bug / Disconnect Impossible & Invalid Payload
- **Documentation Reference**: `developers/events/gateway-events.mdx#update-voice-state-gateway-voice-state-update-structure`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/commands/UpdateVoiceState.kt:7-13`
- **Description**: Discord documentation specifies:
  - `channel_id: ?snowflake` - "id of the voice channel client wants to join (null if disconnecting)".
  In Diskord:
  ```kotlin
  public data class UpdateVoiceState(
      @SerialName("guild_id") val snowflakeId: String,
      @SerialName("channel_id") val channelId: String,
      @SerialName("limit") val maxResults: Int = 0,
      @SerialName("self_mute") val userIsMuted: Boolean,
      @SerialName("self_deaf") val userIsDeafened: Boolean
  )
  ```
  1. `channelId` is non-nullable `String`, making it structurally impossible for a bot to disconnect from voice using this command.
  2. `@SerialName("limit") val maxResults: Int = 0` is an invalid field accidentally copy-pasted from `RequestGuildMembers.kt`. Discord's Voice State Update command does not accept a `limit` parameter.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/commands/UpdateVoiceState.kt:
@Serializable
public data class UpdateVoiceState(
    @SerialName("guild_id") val guildId: String,
    @SerialName("channel_id") val channelId: String?,
    @SerialName("self_mute") val userIsMuted: Boolean,
    @SerialName("self_deaf") val userIsDeafened: Boolean
)
```

---

#### GW-018: `VoiceServerUpdate` Non-nullable `endpoint` Crash Bug
- **Severity / Category**: Critical Bug / Deserialization Failure on Voice Failover
- **Documentation Reference**: `developers/events/gateway-events.mdx#voice-server-update`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/events/VoiceServerUpdate.kt:7-11`
- **Description**: Discord documentation states:
  > `endpoint | ?string | voice connection token / voice server host`  
  > "A null endpoint means that the voice server is allocated, but not yet available."
  In Diskord:
  ```kotlin
  @Serializable
  public data class VoiceServerUpdate(
      @SerialName("token") val voiceServerToken: String,
      @SerialName("guild_id") val guildId: String,
      @SerialName("endpoint") val voiceServerHost: String
  )
  ```
  `voiceServerHost` is non-nullable. When Discord sends a `VOICE_SERVER_UPDATE` with `endpoint: null` during server failovers or initial allocation, kotlinx.serialization throws `SerializationException`, crashing the event pipeline.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/events/VoiceServerUpdate.kt:
@Serializable
public data class VoiceServerUpdate(
    @SerialName("token") val voiceServerToken: String,
    @SerialName("guild_id") val guildId: String,
    @SerialName("endpoint") val voiceServerHost: String?
)
```

---

#### GW-019: `Ready` Event Payload Missing `resume_gateway_url` and `application`
- **Severity / Category**: High / Missing Protocol Fields
- **Documentation Reference**: `developers/events/gateway-events.mdx#ready-ready-event-fields`, `developers/events/gateway.mdx#ready-event`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/events/Ready.kt:9-17`
- **Description**: Discord API v9/v10 requires clients to record `resume_gateway_url: string` and resume sessions to that specific gateway endpoint. Diskord's `Ready` data class lacks `resume_gateway_url` and `application: PartialApplication`. It also retains obsolete `private_channels` and undocumented `_trace`.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/events/Ready.kt:
@Serializable
public data class Ready(
    @SerialName("v") val gatewayProtocolVersion: Int,
    @SerialName("user") val user: User,
    @SerialName("guilds") val guilds: List<UnavailableGuild>,
    @SerialName("session_id") val sessionId: String,
    @SerialName("resume_gateway_url") val resumeGatewayUrl: String,
    @SerialName("shard") val shardIdAndNumber: List<Int>? = null,
    @SerialName("application") val application: PartialApplication? = null,
    @SerialName("private_channels") val directMessageChannels: List<Channel> = emptyList(),
    @SerialName("_trace") val debug: List<String> = emptyList()
)
```

---

#### GW-020: `Identify` Uses Deprecated `$`-Prefixed Properties, Nullable `intents`, Missing `capabilities`
- **Severity / Category**: Medium / Deprecated Protocol Format
- **Documentation Reference**: `developers/events/gateway-events.mdx#identify-identify-structure`, `developers/events/gateway-events.mdx#identify-identify-connection-properties`, `developers/events/gateway-events.mdx#identify-gateway-capabilities`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/commands/Identify.kt:8-37`
- **Description**:
  1. `IdentifyProperties` uses `@SerialName("\$os")`, `@SerialName("\$browser")`, `@SerialName("\$device")`. Discord docs explicitly warn:
     > "These fields originally were $ prefixed (i.e: $browser) but this syntax is deprecated."
  2. `intents: GatewayIntents? = null` is optional/nullable in Diskord, but mandatory since Gateway v8.
  3. Missing `capabilities?: Int` (`CHANNEL_OBFUSCATION = 1 << 15`).
  4. Redundant duplicate classes `Identify` and `IdentifyShard` can be unified.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/commands/Identify.kt:
@Serializable
public data class IdentifyProperties(
    @SerialName("os") val os: String,
    @SerialName("browser") val browser: String,
    @SerialName("device") val device: String
) {
    public companion object {
        public val Default: IdentifyProperties = IdentifyProperties("JVM", "diskord", "diskord")
    }
}

@Serializable
public data class Identify(
    @SerialName("token") val token: String,
    @SerialName("properties") val properties: IdentifyProperties = IdentifyProperties.Default,
    @SerialName("intents") val intents: GatewayIntents,
    @SerialName("compress") val canCompress: Boolean = false,
    @SerialName("large_threshold") val memberCountThreshold: Int = 50,
    @SerialName("shard") val shard: List<Int>? = null,
    @SerialName("presence") val presence: UpdateStatus? = null,
    @SerialName("capabilities") val capabilities: Int? = null
)
```

---

#### GW-021: `RequestGuildMembers` Missing `user_ids` Field
- **Severity / Category**: Medium / Missing Parameter
- **Documentation Reference**: `developers/events/gateway-events.mdx#request-guild-members-request-guild-members-structure`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/commands/RequestGuildMembers.kt:7-16`
- **Description**: Discord allows requesting specific members via `user_ids: snowflake or array of snowflakes`. Diskord's author added a comment `// TODO: Include option for user_ids?` but never implemented it.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/commands/RequestGuildMembers.kt:
@Serializable
public data class RequestGuildMembers(
    @SerialName("guild_id") val snowflakeId: String,
    @SerialName("query") val namePrefix: String? = null,
    @SerialName("limit") val maxResults: Int? = null,
    @SerialName("presences") val includePresences: Boolean = false,
    @SerialName("user_ids") val userIds: List<String>? = null,
    @SerialName("nonce") val nonce: String? = null
)
```

---

#### GW-022: Missing Command Models for Opcode 31 and Opcode 43
- **Severity / Category**: High / Missing Command Data Classes
- **Documentation Reference**: `developers/events/gateway-events.mdx#request-soundboard-sounds-request-soundboard-sounds-structure`, `developers/events/gateway-events.mdx#request-channel-info-request-channel-info-structure`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/commands/`
- **Description**: Discord supports `Request Soundboard Sounds` (Opcode 31) and `Request Channel Info` (Opcode 43). No data classes exist in Diskord to serialize these gateway commands.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/commands/:
@Serializable
public data class RequestSoundboardSounds(
    @SerialName("guild_ids") val guildIds: List<String>
)

@Serializable
public data class RequestChannelInfo(
    @SerialName("guild_id") val guildId: String,
    @SerialName("fields") val fields: List<String>
)
```

---

#### GW-023: `ActivityType` Missing `WATCHING(3)` and Descriptor Typo
- **Severity / Category**: Medium / Missing Enum Value & Serializer Typo
- **Documentation Reference**: `developers/events/gateway-events.mdx#activity-object-activity-types`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/model/UserStatusActivity.kt:59-79`
- **Description**:
  1. `ActivityType` defines `UNKNOWN(-1)`, `GAME(0)`, `STREAMING(1)`, `LISTENING(2)`, `CUSTOM_STATUS(4)`, and `COMPETING(5)`. `WATCHING(3)` is completely missing.
  2. In `ActivityTypeSerializer` line 69, the descriptor is defined as:
     `PrimitiveSerialDescriptor("Permissions", PrimitiveKind.INT)`
     It mistakenly uses `"Permissions"` instead of `"ActivityType"`.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/model/UserStatusActivity.kt:
public enum class ActivityType(public val code: Int) {
    UNKNOWN(-1),
    GAME(0),
    STREAMING(1),
    LISTENING(2),
    WATCHING(3),
    CUSTOM_STATUS(4),
    COMPETING(5)
}

public object ActivityTypeSerializer : KSerializer<ActivityType> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("ActivityType", PrimitiveKind.INT)
    // ...
}
```

---

#### GW-024: `UserStatusActivity` Type Mismatch on `createdAt` and Missing Fields
- **Severity / Category**: Medium / Type Mismatch & Missing Fields
- **Documentation Reference**: `developers/events/gateway-events.mdx#activity-object-activity-structure`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/model/UserStatusActivity.kt:14-29`
- **Description**:
  1. In `UserStatusActivity.kt:18`, `@SerialName("created_at") val createdAt: String? = null` is typed as `String?`. Discord documentation defines `created_at` as `integer` (Unix timestamp in milliseconds). If Discord dispatches a numeric millisecond integer, deserialization fails.
  2. Missing fields: `status_display_type: Int?`, `details_url: String?`, `state_url: String?`, `buttons: List<ActivityButton>?`.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/model/UserStatusActivity.kt:
@Serializable
public data class UserStatusActivity(
    @SerialName("name") val name: String,
    @SerialName("type") val type: ActivityType,
    @SerialName("url") val streamUrl: String? = null,
    @SerialName("created_at") val createdAt: Long? = null,
    @SerialName("timestamps") val timestamps: Timestamps? = null,
    @SerialName("application_id") val applicationId: String? = null,
    @SerialName("details") val details: String? = null,
    @SerialName("details_url") val detailsUrl: String? = null,
    @SerialName("state") val partyStatus: String? = null,
    @SerialName("state_url") val stateUrl: String? = null,
    @SerialName("emoji") val emoji: Emoji? = null,
    @SerialName("party") val party: ActivityParty? = null,
    @SerialName("assets") val assets: Assets? = null,
    @SerialName("secrets") val secrets: RichPresenceSecrets? = null,
    @SerialName("instance") val activityIsInstanced: Boolean? = null,
    @SerialName("flags") val activityFlags: Int? = null,
    @SerialName("status_display_type") val statusDisplayType: Int? = null
)
```

---

#### GW-025: `ClientStatus` Missing `vr` Field
- **Severity / Category**: Low / Missing Field
- **Documentation Reference**: `developers/events/gateway-events.mdx#client-status-object`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/events/PresenceUpdate.kt:19-23`
- **Description**: Discord defines active client sessions for desktop, mobile, web, and VR (`vr?: string`). Diskord's `ClientStatus` only includes `desktop`, `mobile`, and `web`.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/events/PresenceUpdate.kt:
@Serializable
public data class ClientStatus(
    @SerialName("desktop") val desktop: String? = null,
    @SerialName("mobile") val mobile: String? = null,
    @SerialName("web") val web: String? = null,
    @SerialName("vr") val vr: String? = null
)
```

---

### Category 4: Gateway Dispatch Events & EventDispatcher Wiring

#### GW-026: Critical Wiring Bug: `EventDispatcher.onGuildRoleCreate` Wires to `GUILD_BAN_REMOVE`
- **Severity / Category**: Critical Bug / Event Routing Inversion
- **Documentation Reference**: `developers/events/gateway-events.mdx#guild-role-create`
- **SDK Reference**: `diskord-gateway/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/EventDispatcher.kt:539-543`
- **Description**: In `EventDispatcher.kt`:
  ```kotlin
  override fun onGuildRoleCreate(handler: suspend (GuildRoleCreate) -> Unit) {
      listeners += forEvent(DiscordEvent.GUILD_BAN_REMOVE) {
          handler(defaultJson.decodeFromJsonElement(GuildRoleCreate.serializer(), it))
      }
  }
  ```
  `onGuildRoleCreate` is wired to `DiscordEvent.GUILD_BAN_REMOVE` instead of `DiscordEvent.GUILD_ROLE_CREATE`.
  Impact:
  1. Handlers registered via `onGuildRoleCreate` never trigger when a role is created.
  2. When a user is unbanned (`GUILD_BAN_REMOVE`), `EventDispatcher` attempts to deserialize `GuildBan` JSON into `GuildRoleCreate`, crashing with a `SerializationException`.
- **Proposed Fix**:
```kotlin
// In diskord-gateway/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/EventDispatcher.kt:539-543:
override fun onGuildRoleCreate(handler: suspend (GuildRoleCreate) -> Unit) {
    listeners += forEvent(DiscordEvent.GUILD_ROLE_CREATE) {
        handler(defaultJson.decodeFromJsonElement(GuildRoleCreate.serializer(), it))
    }
}
```

---

#### GW-027: Critical Deserialization Bug: `EventDispatcher.onMessageUpdate` Uses `Message` Instead of `MessageUpdate`
- **Severity / Category**: Critical Bug / Deserialization Failure on Partial Updates
- **Documentation Reference**: `developers/events/gateway-events.mdx#message-update`
- **SDK Reference**: `diskord-gateway/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/EventDispatcher.kt:235, 575-579`
- **Description**: Discord dispatches `MESSAGE_UPDATE` with only modified fields (often only `id`, `channel_id`, `guild_id`, and `embeds` when link previews resolve, omitting `content`, `author`, `timestamp`, etc.).
  In `EventDispatcher.kt:575-579`:
  ```kotlin
  override fun onMessageUpdate(handler: suspend (Message) -> Unit) {
      listeners += forEvent(DiscordEvent.MESSAGE_UPDATE) {
          handler(defaultJson.decodeFromJsonElement(Message.serializer(), it))
      }
  }
  ```
  Because `Message.serializer()` requires non-nullable fields like `author`, `content`, `timestamp`, `tts`, etc., deserializing partial updates throws `kotlinx.serialization.MissingFieldException`. While `com.jessecorbett.diskord.api.gateway.events.MessageUpdate` was created specifically for this purpose, `EventDispatcher` was never wired to use it.
- **Proposed Fix**:
```kotlin
// In diskord-gateway/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/EventDispatcher.kt:
public fun onMessageUpdate(handler: suspend (MessageUpdate) -> Unit)

// In EventDispatcherImpl:
override fun onMessageUpdate(handler: suspend (MessageUpdate) -> Unit) {
    listeners += forEvent(DiscordEvent.MESSAGE_UPDATE) {
        handler(defaultJson.decodeFromJsonElement(MessageUpdate.serializer(), it))
    }
}
```

---

#### GW-028: Missing EventDispatcher Hooks for Integration Events
- **Severity / Category**: High / Unhandled Dispatch Events
- **Documentation Reference**: `developers/events/gateway-events.mdx#integration-create`, `developers/events/gateway-events.mdx#integration-update`, `developers/events/gateway-events.mdx#integration-delete`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/events/DiscordEvent.kt:20-22`, `diskord-gateway/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/EventDispatcher.kt`
- **Description**: `DiscordEvent.INTEGRATION_CREATE`, `INTEGRATION_UPDATE`, and `INTEGRATION_DELETE` exist in the `DiscordEvent` enum, but no methods exist in `EventDispatcher` (`onIntegrationCreate`, `onIntegrationUpdate`, `onIntegrationDelete`) to register listeners or deserialize these payloads.
- **Proposed Fix**:
```kotlin
// In diskord-gateway/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/EventDispatcher.kt:
public fun onIntegrationCreate(handler: suspend (Integration) -> Unit)
public fun onIntegrationUpdate(handler: suspend (Integration) -> Unit)
public fun onIntegrationDelete(handler: suspend (IntegrationDelete) -> Unit)
```

---

#### GW-029: 32 Missing Gateway Dispatch Events in `DiscordEvent` and `EventDispatcher`
- **Severity / Category**: High / Missing Modern Gateway Events
- **Documentation Reference**: `developers/events/gateway-events.mdx` (all receive events)
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/events/DiscordEvent.kt`, `diskord-gateway/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/EventDispatcher.kt`
- **Description**: 32 modern gateway events documented in `gateway-events.mdx` are absent from `DiscordEvent` and cannot be processed by the SDK:
  1. `RATE_LIMITED`
  2. `APPLICATION_COMMAND_PERMISSIONS_UPDATE`
  3. `AUTO_MODERATION_RULE_CREATE`
  4. `AUTO_MODERATION_RULE_UPDATE`
  5. `AUTO_MODERATION_RULE_DELETE`
  6. `AUTO_MODERATION_ACTION_EXECUTION`
  7. `CHANNEL_INFO`
  8. `VOICE_CHANNEL_STATUS_UPDATE`
  9. `VOICE_CHANNEL_START_TIME_UPDATE`
  10. `ENTITLEMENT_CREATE`
  11. `ENTITLEMENT_UPDATE`
  12. `ENTITLEMENT_DELETE`
  13. `GUILD_AUDIT_LOG_ENTRY_CREATE`
  14. `GUILD_SCHEDULED_EVENT_CREATE`
  15. `GUILD_SCHEDULED_EVENT_UPDATE`
  16. `GUILD_SCHEDULED_EVENT_DELETE`
  17. `GUILD_SCHEDULED_EVENT_USER_ADD`
  18. `GUILD_SCHEDULED_EVENT_USER_REMOVE`
  19. `GUILD_SOUNDBOARD_SOUND_CREATE`
  20. `GUILD_SOUNDBOARD_SOUND_UPDATE`
  21. `GUILD_SOUNDBOARD_SOUND_DELETE`
  22. `GUILD_SOUNDBOARD_SOUNDS_UPDATE`
  23. `SOUNDBOARD_SOUNDS`
  24. `STAGE_INSTANCE_CREATE`
  25. `STAGE_INSTANCE_UPDATE`
  26. `STAGE_INSTANCE_DELETE`
  27. `SUBSCRIPTION_CREATE`
  28. `SUBSCRIPTION_UPDATE`
  29. `SUBSCRIPTION_DELETE`
  30. `VOICE_CHANNEL_EFFECT_SEND`
  31. `MESSAGE_POLL_VOTE_ADD`
  32. `MESSAGE_POLL_VOTE_REMOVE`
- **Proposed Fix**: Add all 32 entries to `DiscordEvent` enum and define corresponding event models and hooks in `EventDispatcher`.

---

#### GW-030: `CreatedGuildSerializer` Crashes on Missing `unavailable` Field
- **Severity / Category**: Critical Bug / Gateway Connection Crash
- **Documentation Reference**: `developers/events/gateway-events.mdx#guild-create-guild-create-extra-fields`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/events/CreatedGuild.kt:60`
- **Description**: In `CreatedGuildSerializer.kt:60`:
  ```kotlin
  val unavailable = json.getValue("unavailable").jsonPrimitive.boolean
  ```
  Discord documentation states that `unavailable` is optional (`unavailable?`). When Discord dispatches a normal available guild, the `unavailable` key is omitted. `json.getValue("unavailable")` throws `NoSuchElementException: Key unavailable is missing in the map.`, crashing the gateway connection immediately upon receiving guild data after `READY`.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/events/CreatedGuild.kt:60:
val unavailable = json["unavailable"]?.jsonPrimitive?.booleanOrNull ?: false
```

---

#### GW-031: `AvailableGuildExtras` Missing Scheduled Events and Soundboard Sounds
- **Severity / Category**: Medium / Missing Fields
- **Documentation Reference**: `developers/events/gateway-events.mdx#guild-create-guild-create-extra-fields`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/events/CreatedGuild.kt:33-44`
- **Description**: Discord documentation specifies that `Guild Create Extra Fields` includes:
  - `guild_scheduled_events`: array of guild scheduled event objects
  - `soundboard_sounds`: array of soundboard sound objects
  `AvailableGuildExtras` lacks both fields.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/events/CreatedGuild.kt:
@SerialName("guild_scheduled_events") val scheduledEvents: List<GuildScheduledEvent> = emptyList(),
@SerialName("soundboard_sounds") val soundboardSounds: List<SoundboardSound> = emptyList()
```

---

#### GW-032: `GuildMemberAdd` Missing Modern Member Attributes
- **Severity / Category**: Medium / Missing Member Attributes
- **Documentation Reference**: `developers/events/gateway-events.mdx#guild-member-add-guild-member-add-extra-fields`, `developers/resources/guild#guild-member-object`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/events/GuildMemberAdd.kt:10-19`
- **Description**: `GuildMemberAdd` only contains 7 fields. It is missing modern guild member fields: `avatar`, `banner`, `premium_since`, `flags`, `pending`, `permissions`, `communication_disabled_until`, and `avatar_decoration_data`.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/events/GuildMemberAdd.kt:
@SerialName("avatar") val avatar: String? = null,
@SerialName("banner") val banner: String? = null,
@SerialName("premium_since") val premiumSince: String? = null,
@SerialName("flags") val flags: Int = 0,
@SerialName("pending") val pending: Boolean? = null,
@SerialName("permissions") val permissions: String? = null,
@SerialName("communication_disabled_until") val communicationDisabledUntil: String? = null,
@SerialName("avatar_decoration_data") val avatarDecorationData: AvatarDecorationData? = null
```

---

#### GW-033: `GuildMemberUpdate` Non-nullable `joined_at` and Missing Modern Attributes
- **Severity / Category**: High / Deserialization Crash & Missing Attributes
- **Documentation Reference**: `developers/events/gateway-events.mdx#guild-member-update-guild-member-update-event-fields`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/events/GuildMemberUpdate.kt:8-16`
- **Description**:
  1. `joined_at` is defined as non-nullable `val joinedAt: String`. Discord doc specifies `joined_at: ?ISO8601 timestamp`. If null, deserialization throws `SerializationException`.
  2. Missing fields: `avatar`, `banner`, `deaf`, `mute`, `communication_disabled_until`, `avatar_decoration_data`, and `collectibles`.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/events/GuildMemberUpdate.kt:
@Serializable
public data class GuildMemberUpdate(
    @SerialName("guild_id") val guildId: String,
    @SerialName("roles") val roles: List<String>,
    @SerialName("user") val user: User,
    @SerialName("nick") val nickname: String? = null,
    @SerialName("avatar") val avatar: String? = null,
    @SerialName("banner") val banner: String? = null,
    @SerialName("joined_at") val joinedAt: String? = null,
    @SerialName("premium_since") val boostedGuildSince: String? = null,
    @SerialName("deaf") val isDeaf: Boolean? = null,
    @SerialName("mute") val isMute: Boolean? = null,
    @SerialName("pending") val pendingMembershipScreening: Boolean? = null,
    @SerialName("communication_disabled_until") val communicationDisabledUntil: String? = null,
    @SerialName("avatar_decoration_data") val avatarDecorationData: AvatarDecorationData? = null
)
```

---

#### GW-034: `GuildMembersChunk` Missing `presences` and `nonce`
- **Severity / Category**: Medium / Missing Fields
- **Documentation Reference**: `developers/events/gateway-events.mdx#guild-members-chunk-guild-members-chunk-event-fields`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/events/GuildMembersChunk.kt:8-14`
- **Description**: `GuildMembersChunk` lacks `presences: List<PresenceUpdate>? = null` (returned when `presences = true` is passed to `RequestGuildMembers`) and `nonce: String? = null` (used to correlate chunk responses).
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/events/GuildMembersChunk.kt:
@SerialName("presences") val presences: List<PresenceUpdate>? = null,
@SerialName("nonce") val nonce: String? = null
```

---

#### GW-035: `GuildStickersUpdate` Misnamed Property `emojis`
- **Severity / Category**: Low / Naming Bug
- **Documentation Reference**: `developers/events/gateway-events.mdx#guild-stickers-update`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/events/GuildStickersUpdate.kt:10`
- **Description**: In `GuildStickersUpdate.kt:10`:
  `@SerialName("stickers") val emojis: List<Sticker>`
  The property is misnamed `emojis` instead of `stickers`.
- **Proposed Fix**: Rename property to `val stickers: List<Sticker>`.

---

#### GW-036: `GuildInviteCreate` Misnamed `target_user_type` and Missing Fields
- **Severity / Category**: Medium / Serialization Key Mismatch & Missing Fields
- **Documentation Reference**: `developers/events/gateway-events.mdx#invite-create-invite-create-event-fields`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/events/GuildInviteCreate.kt:16`
- **Description**:
  1. Serialized as `@SerialName("target_user_type") val targetUserType: Int? = null`. Discord API specification names this field `target_type: integer`.
  2. Missing `max_uses: Int`, `target_application: PartialApplication?`, `expires_at: String?`, and `role_ids: List<String>?`.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/events/GuildInviteCreate.kt:
@SerialName("target_type") val targetType: Int? = null,
@SerialName("max_uses") val maxUses: Int,
@SerialName("target_application") val targetApplication: PartialApplication? = null,
@SerialName("expires_at") val expiresAt: String? = null,
@SerialName("role_ids") val roleIds: List<String>? = null
```

---

#### GW-037: `MessageReactionAdd` / `Remove` Missing Super-Reaction & Reaction Type Fields
- **Severity / Category**: Medium / Missing Fields
- **Documentation Reference**: `developers/events/gateway-events.mdx#message-reaction-add-message-reaction-add-event-fields`, `developers/events/gateway-events.mdx#message-reaction-remove-message-reaction-remove-event-fields`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/events/MessageReaction.kt:9-25`
- **Description**:
  - `MessageReactionAdd` lacks `message_author_id: String?`, `burst: Boolean = false`, `burst_colors: List<String>? = null`, and `type: Int = 0`.
  - `MessageReactionRemove` lacks `burst: Boolean = false` and `type: Int = 0`.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/events/MessageReaction.kt:
// MessageReactionAdd:
@SerialName("message_author_id") val messageAuthorId: String? = null,
@SerialName("burst") val isBurst: Boolean = false,
@SerialName("burst_colors") val burstColors: List<String>? = null,
@SerialName("type") val reactionType: Int = 0

// MessageReactionRemove:
@SerialName("burst") val isBurst: Boolean = false,
@SerialName("type") val reactionType: Int = 0
```

---

#### GW-038: `TypingStart` Timestamp Field Typed as `String`
- **Severity / Category**: High / Deserialization Failure
- **Documentation Reference**: `developers/events/gateway-events.mdx#typing-start-typing-start-event-fields`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/events/TypingStart.kt:10`
- **Description**: In `TypingStart.kt:10`:
  `@SerialName("timestamp") val timestamp: String`
  Discord documentation explicitly specifies: `timestamp | integer | Unix time (in seconds) of when the user started typing`. When Discord dispatches a JSON integer, decoding into `String` throws `SerializationException`.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/events/TypingStart.kt:
@SerialName("timestamp") val timestampSeconds: Long
```

---

#### GW-039: `Hello` Event Model Requires Undocumented Non-optional `_trace`
- **Severity / Category**: High / Handshake Deserialization Crash
- **Documentation Reference**: `developers/events/gateway-events.mdx#hello-hello-structure`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/events/Hello.kt:7-10`
- **Description**: In `Hello.kt`:
  ```kotlin
  @Serializable
  public data class Hello(
      @SerialName("heartbeat_interval") val heartbeatInterval: Long,
      @SerialName("_trace") val trace: List<String>
  )
  ```
  Discord documentation for `Hello Structure` only specifies `heartbeat_interval: integer`. `_trace` is an undocumented internal debug field. Because `trace` lacks a default value (`= emptyList()`), if Discord omits `_trace`, the initial handshake throws `MissingFieldException` and the connection fails.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/events/Hello.kt:
@Serializable
public data class Hello(
    @SerialName("heartbeat_interval") val heartbeatInterval: Long,
    @SerialName("_trace") val trace: List<String> = emptyList()
)
```

---

#### GW-040: `Resumed` Model and Null Payload Dispatch Crash
- **Severity / Category**: High / Resume Completion Crash
- **Documentation Reference**: `developers/events/gateway-events.mdx#resumed`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/events/Resumed.kt:7`, `diskord-gateway/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/GatewaySession.kt:157-158`
- **Description**:
  1. In `Resumed.kt:7`, `trace` is required without default. Per Discord documentation, `Resumed` payload `d` is `null`.
  2. In `GatewaySession.kt:157-158`:
     `val dataPayload = gatewayMessage.dataPayload ?: throw DiscordCompatibilityException("Encountered DiscordEvent ${gatewayMessage.event} without event data")`
     Because `RESUMED` has `d: null`, this check throws `DiscordCompatibilityException`, crashing resumed connections right as event playback finishes.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/events/Resumed.kt:
@Serializable
public data class Resumed(@SerialName("_trace") val trace: List<String> = emptyList())

// In diskord-gateway/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/GatewaySession.kt:
if (discordEvent == DiscordEvent.RESUMED) {
    eventDispatcher.handleEvent(discordEvent, dataPayload ?: JsonObject(emptyMap()))
    return
}
```

---

### Category 5: Gateway Protocol Lifecycle & Session Management

#### GW-041: Protocol Inversion: Client Inverted Heartbeat ACK Response
- **Severity / Category**: Critical Bug / Protocol Violation
- **Documentation Reference**: `developers/events/gateway.mdx#heartbeat-requests`, `developers/events/gateway-events.mdx#heartbeat`
- **SDK Reference**: `diskord-gateway/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/GatewaySession.kt:86-88`
- **Description**: In `GatewaySession.kt`:
  ```kotlin
  OpCode.HEARTBEAT -> {
      send(GatewayMessage(OpCode.HEARTBEAT_ACK, null, null, null))
  }
  ```
  When Discord sends Opcode 1 (`HEARTBEAT`), the server is requesting an immediate heartbeat ping from the client. Discord documentation states:
  > "Upon receiving the event, your app should immediately send back another Heartbeat event without waiting the remainder of the current interval."
  Diskord responds with Opcode 11 (`HEARTBEAT_ACK`). In Discord's architecture, Opcode 11 is **server-to-client only**. Sending Opcode 11 to Discord is an invalid client action and can result in the server closing the WebSocket with 4001 (`Unknown opcode`) or 4002 (`Decode error`).
- **Proposed Fix**:
```kotlin
// In diskord-gateway/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/GatewaySession.kt:86-88:
OpCode.HEARTBEAT -> {
    val d = sequenceNumber?.let { JsonPrimitive(it) } ?: JsonNull
    send(GatewayMessage(OpCode.HEARTBEAT, d, null, null))
}
```

---

#### GW-042: Initial Heartbeat Suppression When `sequenceNumber` Is Null
- **Severity / Category**: Critical Bug / Zombie Connection Termination
- **Documentation Reference**: `developers/events/gateway-events.mdx#heartbeat` (line 180), `developers/events/gateway.mdx#sending-heartbeats` (line 148)
- **SDK Reference**: `diskord-gateway/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/GatewaySession.kt:143-145`
- **Description**: Discord documentation states:
  > "The inner d key is the last sequence number—s—received by the client. If you have not yet received one, send null."  
  > "If your app hasn't received any events yet, you can just pass null in the d field."
  In `GatewaySession.kt:143-145`:
  ```kotlin
  heartbeatJob = heartbeatScope.launch {
      while (this.isActive) {
          delay(hello.heartbeatInterval)
          if (sequenceNumber != null) {
              send(GatewayMessage(OpCode.HEARTBEAT, JsonPrimitive(sequenceNumber), null, null))
          }
      }
  }
  ```
  Because of the check `if (sequenceNumber != null)`, if the client connects and does not receive a dispatch event before `heartbeatInterval` elapses, **no heartbeat is sent at all**. Discord server interprets this as a dead connection and forcefully terminates the WebSocket.
- **Proposed Fix**:
```kotlin
// In diskord-gateway/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/GatewaySession.kt:143-145:
val payload = sequenceNumber?.let { JsonPrimitive(it) } ?: JsonNull
send(GatewayMessage(OpCode.HEARTBEAT, payload, null, null))
```

---

#### GW-043: Missing Heartbeat Jitter on First Connection
- **Severity / Category**: Medium / Protocol Spec Non-Compliance
- **Documentation Reference**: `developers/events/gateway.mdx#heartbeat-interval` (line 146)
- **SDK Reference**: `diskord-gateway/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/GatewaySession.kt:142`
- **Description**: Discord specification requires:
  > "Upon receiving the Hello event, your app should wait heartbeat_interval * jitter where jitter is any random value between 0 and 1, then send its first Heartbeat event."
  Diskord delays by the entire `hello.heartbeatInterval` before the first heartbeat without applying jitter, defeating Discord's Thundering Herd protection.
- **Proposed Fix**:
```kotlin
// In diskord-gateway/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/GatewaySession.kt:
heartbeatJob = heartbeatScope.launch {
    delay((hello.heartbeatInterval * kotlin.random.Random.nextDouble(0.0, 1.0)).toLong())
    sendHeartbeat()
    while (this.isActive) {
        delay(hello.heartbeatInterval)
        sendHeartbeat()
    }
}
```

---

#### GW-044: Missing Heartbeat ACK Timeout Detection (Zombied Sockets)
- **Severity / Category**: High / Dead Connection Detection Failure
- **Documentation Reference**: `developers/events/gateway.mdx#sending-heartbeats` (line 171)
- **SDK Reference**: `diskord-gateway/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/GatewaySession.kt:102-105`
- **Description**: Discord documentation states:
  > "If a client does not receive a heartbeat ACK between its attempts at sending heartbeats, this may be due to a failed or 'zombied' connection. The client should immediately terminate the connection with any close code besides 1000 or 1001, then reconnect and attempt to Resume."
  In `GatewaySession.kt:102-105`:
  ```kotlin
  OpCode.HEARTBEAT_ACK -> {
      // TODO: We should handle errors to do with a lack of heartbeat ack, possibly restart.
      // Additional note, I've not observed Discord actually sending heartbeats
  }
  ```
  Diskord never verifies that an ACK was received between heartbeat cycles. If the TCP connection is hung, the bot remains stuck indefinitely without reconnecting.
- **Proposed Fix**:
```kotlin
// In diskord-gateway/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/GatewaySession.kt:
private var lastHeartbeatAckReceived = true

private suspend fun sendHeartbeat() {
    if (!lastHeartbeatAckReceived) {
        logger.warn { "Heartbeat ACK not received between intervals; connection zombied, restarting." }
        restartConnection()
        return
    }
    lastHeartbeatAckReceived = false
    val payload = sequenceNumber?.let { JsonPrimitive(it) } ?: JsonNull
    send(GatewayMessage(OpCode.HEARTBEAT, payload, null, null))
}

// In receiveGatewayMessage:
OpCode.HEARTBEAT_ACK -> {
    lastHeartbeatAckReceived = true
}
```

---

#### GW-045: Outdated Gateway Protocol Version (`v=9` vs `v=10`)
- **Severity / Category**: High / Outdated API Version
- **Documentation Reference**: `developers/events/gateway.mdx#connecting-gateway-url-query-string-params` (line 116)
- **SDK Reference**: `diskord-gateway/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/SocketManager.kt:62`
- **Description**: In `SocketManager.kt:62`:
  ```kotlin
  this.url.parameters["v"] = "9"
  this.url.parameters["encoding"] = "json"
  ```
  Discord Gateway API v9 is deprecated. The current official standard is `v=10`. Pinning to `v=9` prevents modern gateway features and risks sunset disconnection.
- **Proposed Fix**:
```kotlin
// In diskord-gateway/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/SocketManager.kt:62:
this.url.parameters["v"] = "10"
```

---

#### GW-046: Ignoring `resume_gateway_url` When Resuming Sessions
- **Severity / Category**: High / Gateway Connection Architecture Violation
- **Documentation Reference**: `developers/events/gateway.mdx#ready-event` (line 220), `developers/events/gateway.mdx#resuming` (lines 260-261)
- **SDK Reference**: `diskord-gateway/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/GatewaySession.kt:163-165`, `SocketManager.kt:24-28`
- **Description**: Discord documentation specifies:
  > "resume_gateway_url is a WebSocket URL that your app should use when it Resumes after a disconnect. The resume_gateway_url should be used instead of the URL used when connecting. If your app doesn't use the resume_gateway_url when reconnecting, it will experience disconnects at a higher rate than normal."
  In `GatewaySession.kt`, `resume_gateway_url` is neither parsed nor retained, and `SocketManager` always reconnects to the initial `gatewayBotUrl.url`.
- **Proposed Fix**:
```kotlin
// In diskord-gateway/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/GatewaySession.kt:
private var resumeGatewayUrl: String? = null

if (discordEvent == DiscordEvent.READY) {
    val ready = defaultJson.decodeFromJsonElement<Ready>(dataPayload)
    sessionId = ready.sessionId
    resumeGatewayUrl = ready.resumeGatewayUrl
}

// Pass resumeGatewayUrl to SocketManager when attempting to resume.
```

---

#### GW-047: Invalid Session (Opcode 9) Resumability Ignored
- **Severity / Category**: High / Session Reconnection Logic Bug
- **Documentation Reference**: `developers/events/gateway-events.mdx#invalid-session` (line 517), `developers/events/gateway.mdx#resuming` (line 255)
- **SDK Reference**: `diskord-gateway/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/GatewaySession.kt:93-98`
- **Description**: Discord documentation states:
  > "The inner d key is a boolean that indicates whether the session may be resumable. If d is true, the client may attempt to resume the session after waiting a short delay (1-5 seconds)."
  In `GatewaySession.kt`:
  ```kotlin
  OpCode.INVALID_SESSION -> {
      logger.warn { "The session was invalid, falling back to new session behavior" }
      sessionId = null
      sequenceNumber = null
      restartConnection()
  }
  ```
  Diskord completely ignores the boolean payload `d` and always wipes `sessionId` and `sequenceNumber`, turning recoverable disconnects into full session destructions.
- **Proposed Fix**:
```kotlin
// In diskord-gateway/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/GatewaySession.kt:93-98:
OpCode.INVALID_SESSION -> {
    val resumable = gatewayMessage.dataPayload?.jsonPrimitive?.booleanOrNull ?: false
    if (!resumable) {
        sessionId = null
        sequenceNumber = null
    }
    delay(kotlin.random.Random.nextLong(1000, 5000))
    restartConnection()
}
```

---

#### GW-048: Binary Frame Handling Unimplemented (`TODO`)
- **Severity / Category**: Medium / Unsupported Frame Type
- **Documentation Reference**: `developers/events/gateway.mdx#encoding-and-compression`
- **SDK Reference**: `diskord-gateway/src/commonMain/kotlin/com/jessecorbett/diskord/api/gateway/SocketManager.kt:83`
- **Description**: In `SocketManager.kt:83`:
  ```kotlin
  is Frame.Binary -> TODO("Add support for binary formatted data")
  ```
  If Discord sends a binary WebSocket frame or compressed stream chunk, this throws a `NotImplementedError` and crashes the WebSocket connection.
- **Proposed Fix**: Support binary frames or cleanly decompress/ignore if unexpected.

---

## 4. Core REST Resources Discrepancy Catalog (`REST-CORE-001` – `REST-CORE-034`)

This module covers all discrepancies identified across Core REST resources: Channel, Message, Guild, Guild Template, Guild Scheduled Event, and Audit Log documentation (`developers/resources/channel.mdx`, `developers/resources/message.mdx`, `developers/resources/guild.mdx`, `developers/resources/guild-template.mdx`, `developers/resources/guild-scheduled-event.mdx`, `developers/resources/audit-log.mdx`).

---

### Category 1: Channel & Message Resources

#### REST-CORE-001: `ChannelClient.unpinMessage` Uses HTTP PUT Instead of DELETE
- **Severity / Category**: High / HTTP Method Inversion
- **Documentation Reference**: `developers/resources/channel.mdx#unpin-message` (Route: `DELETE /channels/{channel.id}/pins/{message.id}`)
- **SDK Reference**: `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/channel/ChannelClient.kt:647-649`
- **Description**: In `ChannelClient.kt`:
  ```kotlin
  public suspend fun unpinMessage(messageId: String) {
      PUT("/channels/$channelId/pins", "/$messageId").body<Unit>()
  }
  ```
  `unpinMessage` invokes HTTP `PUT` instead of `DELETE`. In Discord API v10, `PUT` is used to pin a message (`PUT /channels/{channel.id}/pins/{message.id}`), while unpinning requires `DELETE`. Calling `unpinMessage` in the SDK pins the message instead or results in a 405 Method Not Allowed / 400 Bad Request.
- **Proposed Fix**:
```kotlin
// In diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/channel/ChannelClient.kt:647-649:
public suspend fun unpinMessage(messageId: String) {
    DELETE("/channels/$channelId/pins", "/$messageId").body<Unit>()
}
```

---

#### REST-CORE-002: `ChannelClient.editPermissions` Drops Request Body
- **Severity / Category**: High / Broken REST Call
- **Documentation Reference**: `developers/resources/channel.mdx#edit-channel-permissions` (Route: `PUT /channels/{channel.id}/permissions/{overwrite.id}`, JSON body: `allow`, `deny`, `type`)
- **SDK Reference**: `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/channel/ChannelClient.kt:571-573`
- **Description**: In `ChannelClient.kt`:
  ```kotlin
  public suspend fun editPermissions(overwrite: Overwrite) {
      PUT("/channels/$channelId/permissions", "/${overwrite.id}").body<Unit>()
  }
  ```
  The function receives `overwrite: Overwrite` but never attaches it to the HTTP request body (`setBody(overwrite)` is omitted). The HTTP PUT request is dispatched with an empty payload, resulting in a Discord 400 Bad Request error.
- **Proposed Fix**:
```kotlin
// In diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/channel/ChannelClient.kt:571-573:
public suspend fun editPermissions(overwrite: Overwrite) {
    PUT("/channels/$channelId/permissions", "/${overwrite.id}") {
        setBody(overwrite)
    }.body<Unit>()
}
```

---

#### REST-CORE-003: `ChannelClient.getActiveThreads` Queries Nonexistent Channel Endpoint
- **Severity / Category**: High / Route Discrepancy
- **Documentation Reference**: `developers/resources/guild.mdx#list-active-guild-threads` (Route: `GET /guilds/{guild.id}/threads/active`), `developers/resources/channel.mdx` (Only archived thread endpoints exist under `/channels/{channel.id}/threads/archived/...`)
- **SDK Reference**: `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/channel/ChannelClient.kt:801`, `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/guild/GuildClient.kt`
- **Description**: In `ChannelClient.kt`:
  ```kotlin
  public suspend fun getActiveThreads(): ActiveThreads = GET("/channels/$channelId/threads/active").body()
  ```
  Discord API v10 has no route `GET /channels/{channel.id}/threads/active`. Active threads are retrieved at the guild level via `GET /guilds/{guild.id}/threads/active`. Calling `ChannelClient.getActiveThreads()` returns 404 Not Found. Furthermore, `GuildClient` lacks any method to query active threads.
- **Proposed Fix**:
```kotlin
// In diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/guild/GuildClient.kt:
public suspend fun getActiveThreads(): ActiveThreads = GET("/guilds/$guildId/threads/active").body()

// In ChannelClient.kt: Deprecate or remove getActiveThreads()
```

---

#### REST-CORE-004: Missing `GuildMediaChannel` Polymorphic Serializer for Channel Type 16
- **Severity / Category**: Critical Bug / Runtime Deserialization Crash
- **Documentation Reference**: `developers/resources/channel.mdx#channel-object-channel-types` (`GUILD_MEDIA = 16: channel that can only contain threads, similar to GUILD_FORUM`)
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/Channel.kt:248-281`
- **Description**: `ChannelType.GUILD_MEDIA(16)` is declared in the `ChannelType` enum (`Channel.kt:280`), but `Channel` is a sealed class hierarchy with explicit polymorphic `@SerialName("...")` subclasses. There is `@SerialName("15") public data class GuildForum`, but NO `@SerialName("16") public data class GuildMediaChannel`. When a bot receives a media channel payload in `getChannel()`, `getChannels()`, or gateway dispatch, `kotlinx.serialization` throws `SerializationException: Serializer for subclass '16' is not found in the polymorphic scope of 'Channel'`.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/Channel.kt:
@Serializable
@SerialName("16")
public data class GuildMediaChannel(
    @SerialName("id") override val id: String,
    @SerialName("guild_id") override val guildId: String? = null,
    @SerialName("position") override val position: Int,
    @SerialName("permission_overwrites") override val permissionOverwrites: List<Overwrite> = emptyList(),
    @SerialName("name") override val name: String,
    @SerialName("topic") override val topic: String? = null,
    @SerialName("nsfw") override val nsfw: Boolean? = null,
    @SerialName("last_message_id") override val lastMessageId: String? = null,
    @SerialName("rate_limit_per_user") override val rateLimitPerUser: Int? = null,
    @SerialName("parent_id") override val parentId: String? = null,
    @SerialName("last_pin_timestamp") override val lastPinTime: String? = null,
    @SerialName("available_tags") val availableTags: List<ForumTag> = emptyList(),
    @SerialName("default_reaction_emoji") val defaultReactionEmoji: DefaultReaction? = null,
    @SerialName("default_thread_rate_limit_per_user") val defaultThreadRateLimitPerUser: Int? = null,
    @SerialName("default_sort_order") val defaultSortOrder: Int? = null,
    @SerialName("default_forum_layout") val defaultForumLayout: Int? = null
) : Channel(), GuildText
```

---

#### REST-CORE-005: Missing Forum and Media Thread Creation Endpoint and Parameters
- **Severity / Category**: High / Feature Incompleteness
- **Documentation Reference**: `developers/resources/channel.mdx#start-thread-in-forum-or-media-channel` (Route: `POST /channels/{channel.id}/threads`, params: `name`, `auto_archive_duration`, `rate_limit_per_user`, `message`, `applied_tags`, `files`)
- **SDK Reference**: `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/channel/ChannelClient.kt:718-745`, `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/channel/CreateThread.kt`
- **Description**: Diskord only provides `createThreadFromMessage` (`POST /channels/{channel.id}/messages/{message.id}/threads`) and `createThread` with `CreateThreadWithType` (`POST /channels/{channel.id}/threads` for news/public/private threads). It lacks support for creating threads in Forum and Media channels which require a nested `message` object (`ForumThreadMessageParams`), `applied_tags`, and optional file attachments. Furthermore, `CreateThreadWithType` is missing `invitable` and `rate_limit_per_user`.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/channel/CreateThread.kt:
@Serializable
public data class CreateForumThread(
    @SerialName("name") val name: String,
    @SerialName("auto_archive_duration") val autoArchiveDuration: Int? = null,
    @SerialName("rate_limit_per_user") val rateLimitPerUser: Int? = null,
    @SerialName("message") val message: CreateForumThreadMessage,
    @SerialName("applied_tags") val appliedTags: List<String>? = null
)

// In ChannelClient.kt:
public suspend fun createForumThread(params: CreateForumThread): GuildThread =
    POST("/channels/$channelId/threads") { setBody(params) }.body()
```

---

#### REST-CORE-006: `ThreadMetadata` Missing `invitable` and `create_timestamp` Fields
- **Severity / Category**: Medium / Data Loss / Spec Desync
- **Documentation Reference**: `developers/resources/channel.mdx#thread-metadata-object` (`invitable: ?boolean`, `create_timestamp: ?iso8601 timestamp`)
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/Channel.kt:340-345`
- **Description**: `ThreadMetadata` in Diskord only defines:
  ```kotlin
  public data class ThreadMetadata(
      @SerialName("archived") val isArchived: Boolean,
      @SerialName("archiver_id") val archiverId: String? = null,
      @SerialName("auto_archive_duration") val autoArchiveDuration: Int,
      @SerialName("archive_timestamp") val archiveTimestamp: String,
      @SerialName("locked") val isLocked: Boolean
  )
  ```
  It lacks `invitable: Boolean? = null` (whether non-moderators can invite to private threads) and `create_timestamp: String? = null`.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/Channel.kt:
@SerialName("invitable") val invitable: Boolean? = null,
@SerialName("create_timestamp") val createTimestamp: String? = null
```

---

#### REST-CORE-007: `GuildForum` Model Missing Tags, Default Reactions, and Layout Fields
- **Severity / Category**: Medium / Spec Desync / Missing Forum Models
- **Documentation Reference**: `developers/resources/channel.mdx#channel-object-channel-structure`, `developers/resources/channel.mdx#forum-tag-object`, `developers/resources/channel.mdx#default-reaction-object`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/Channel.kt:250-262`
- **Description**: `GuildForum` in `Channel.kt` only defines standard text channel properties (`id`, `guildId`, `position`, `permissionOverwrites`, `name`, `topic`, `nsfw`, `lastMessageId`, `rateLimitPerUser`, `parentId`, `lastPinTime`). It completely omits forum-specific structures: `available_tags` (`List<ForumTag>`), `default_reaction_emoji` (`DefaultReaction?`), `default_thread_rate_limit_per_user` (`Int?`), `default_sort_order` (`Int?`), and `default_forum_layout` (`Int?`).
- **Proposed Fix**: Define `ForumTag` and `DefaultReaction` models and add these fields to `GuildForum` with default values.

---

#### REST-CORE-008: Missing Modern Message Pins API (`GET /channels/{channel.id}/messages/pins`)
- **Severity / Category**: Medium / API Modernization
- **Documentation Reference**: `developers/resources/channel.mdx#get-pinned-messages` (Route: `GET /channels/{channel.id}/messages/pins`, query params: `after`, `limit`, response: `items: List<MessagePin>`, `has_more: boolean`)
- **SDK Reference**: `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/channel/ChannelClient.kt:630`
- **Description**: `ChannelClient.getPinnedMessages()` only targets the legacy `/channels/$channelId/pins` endpoint returning `List<Message>`. Discord v10 introduced `GET /channels/{channel.id}/messages/pins` supporting pagination parameters and returning an object containing `items` (with pinned timestamp and message) and `has_more`.
- **Proposed Fix**: Add `getPinnedMessageItems` supporting pagination parameters (`after`, `limit`) and define the `MessagePinsResponse` model.

---

#### REST-CORE-009: `Reaction` Model Missing `count_details` and Burst Reaction Fields; `getMessageReactions` Missing Query Parameters
- **Severity / Category**: Medium / Spec Desync & Incomplete Query Parameters
- **Documentation Reference**: `developers/resources/message.mdx#reaction-object`, `developers/resources/message.mdx#reaction-count-details-object`, `developers/resources/channel.mdx#get-reactions` (query params: `type`, `after`, `limit`)
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/Reaction.kt:7-11`, `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/channel/ChannelClient.kt:464`
- **Description**:
  1. `Reaction` model in `Reaction.kt` is missing `count_details: ReactionCountDetails? = null`, `me_burst: Boolean = false`, and `burst_colors: List<String> = emptyList()`.
  2. In `ChannelClient.getMessageReactions`, the endpoint accepts query parameters `type` (`0` for normal, `1` for burst), `after: String?`, and `limit: Int?`, none of which are exposed.
- **Proposed Fix**: Add `ReactionCountDetails` data class, add missing fields to `Reaction`, and expose `type`, `after`, and `limit` on `ChannelClient.getMessageReactions`.

---

#### REST-CORE-010: `Message` Model Missing Modern Fields and `MessageType` Missing Enum Values
- **Severity / Category**: Medium / Data Loss / Enum Incompleteness
- **Documentation Reference**: `developers/resources/message.mdx#message-object-message-structure`, `developers/resources/message.mdx#message-object-message-types`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/Message.kt:12-65, 80-128`
- **Description**:
  1. `Message` model lacks `mention_channels: List<ChannelMention>?`, `application_id: String?`, `message_snapshots: List<MessageSnapshot>?` (used for message forwarding), `referenced_message: Message?`, `position: Int?`, `resolved: ResolvedData?`, and `call: MessageCall?`.
  2. `MessageType` enum lacks `PURCHASE_NOTIFICATION(44)`.
- **Proposed Fix**: Add missing fields with null defaults to `Message` data class. Add `PURCHASE_NOTIFICATION(44)` to `MessageType`.

---

#### REST-CORE-011: `MessageReference` Missing `type` and `fail_if_not_exists` Fields
- **Severity / Category**: Low to Medium / Spec Desync
- **Documentation Reference**: `developers/resources/message.mdx#message-reference-object-message-reference-structure`, `developers/resources/message.mdx#message-reference-types` (`0` DEFAULT, `1` FORWARD)
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/Message.kt:164-169`
- **Description**: `MessageReference` in Diskord only has `message_id`, `channel_id`, and `guild_id`. It lacks `type` (distinguishing replies from forwarded messages) and `fail_if_not_exists`.
- **Proposed Fix**: Add `@SerialName("type") val type: Int? = null` and `@SerialName("fail_if_not_exists") val failIfNotExists: Boolean? = null` to `MessageReference`.

---

#### REST-CORE-012: `ChannelClient.editMessage` Missing Multipart Files Support
- **Severity / Category**: Medium / Feature Incompleteness
- **Documentation Reference**: `developers/resources/channel.mdx#edit-message` (Route: `PATCH /channels/{channel.id}/messages/{message.id}`, supports `multipart/form-data` with `files[n]` and `attachments`)
- **SDK Reference**: `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/channel/ChannelClient.kt:536-548`
- **Description**: `ChannelClient.editMessage` only supports JSON bodies (`PATCH { setBody(messageEdit) }`). Unlike `createMessage`, it has no overload accepting `FileData` or multipart uploads, preventing bots from editing messages to add or replace file attachments.
- **Proposed Fix**: Add multipart overload for `editMessage`:
```kotlin
// In diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/channel/ChannelClient.kt:
public suspend fun editMessage(messageId: String, messageEdit: MessageEdit, files: List<FileData>): Message
```

---

#### REST-CORE-013: `ChannelClient.deleteVote` Implements Unsupported/Fictitious Endpoint
- **Severity / Category**: Medium / Dead Code / Nonexistent API Route
- **Documentation Reference**: `developers/resources/poll.mdx` (Official note: *"Apps are not allowed to vote on polls. No rights! :)"*)
- **SDK Reference**: `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/channel/ChannelClient.kt:909-911`
- **Description**: In `ChannelClient.kt`:
  ```kotlin
  public suspend fun deleteVote(messageId: String, answerId: String) {
      DELETE("/channels/$channelId/polls/$messageId/answers/$answerId").body<Unit>()
  }
  ```
  Discord API does not provide a bot endpoint to delete votes or cast votes on polls. Calling this endpoint produces a 404/403 error.
- **Proposed Fix**: Mark `deleteVote` as `@Deprecated("Discord API does not allow bot applications to cast or remove poll votes")` or remove it.

---

#### REST-CORE-014: `CreateMessage.attachments` Uses Response Model Instead of `AttachmentRequest`
- **Severity / Category**: Low to Medium / Model Confusion
- **Documentation Reference**: `developers/resources/channel.mdx#create-message-jsonform-params` (`attachments: array of partial attachment objects` with `id`, `filename`, `description`), `developers/resources/message.mdx#attachment-object`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/channel/CreateMessage.kt:23`
- **Description**: In `CreateMessage`:
  ```kotlin
  @SerialName("attachments") val attachments: List<Attachment>? = null
  ```
  `Attachment` is a response model requiring non-nullable fields such as `size`, `url`, `proxy_url`. When uploading new files or referencing uploaded attachments, Discord expects partial attachment metadata (`id`, `filename`, `description`). Using the full `Attachment` model forces developers to pass mock values for `size` and `url`.
- **Proposed Fix**: Introduce `AttachmentRequest` data class and update `CreateMessage` and `MessageEdit` to use `List<AttachmentRequest>`.

---

### Category 2: Guild Resources

#### REST-CORE-015: `GuildClient.updateOnboarding` HTTP Method Verification Resolution
- **Severity / Category**: Low / Documentation Discrepancy Resolution
- **Documentation Reference**: `developers/resources/guild.mdx#modify-guild-onboarding` (`<Route method="PUT">/guilds/{guild.id}/onboarding</Route>`)
- **SDK Reference**: `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/guild/GuildClient.kt:800`, `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/guild/PatchGuildOnboarding.kt`
- **Description**: Prior surveys suggested that `GuildClient.updateOnboarding` should use `PATCH` instead of `PUT`. Forensic verification of official Discord docs confirms that Discord uses `PUT /guilds/{guild.id}/onboarding`. Therefore, Diskord's use of HTTP `PUT` at `GuildClient.kt:800` is **correct and compliant**. However, the payload model is named `PatchGuildOnboarding` instead of `ModifyGuildOnboarding` or `PutGuildOnboarding`.
- **Proposed Fix**: Keep HTTP `PUT` method. Rename or alias `PatchGuildOnboarding` to `ModifyGuildOnboarding` to match official Discord naming.

---

#### REST-CORE-016: `CreateChannel` Overwrites SerialName Typo (`permissions_overwrites` vs `permission_overwrites`)
- **Severity / Category**: High / Payload Dropped by Discord
- **Documentation Reference**: `developers/resources/guild.mdx#create-guild-channel-json-params` (`permission_overwrites: array of overwrite objects`)
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/guild/CreateChannel.kt:17`
- **Description**: In `CreateChannel.kt`:
  ```kotlin
  @SerialName("permissions_overwrites") val overwrites: List<Overwrite> = emptyList()
  ```
  The serialized name is spelled `"permissions_overwrites"` (plural "permissions"). The Discord API expects `"permission_overwrites"` (singular "permission"). As a result, Discord silently ignores all channel permission overwrites supplied during channel creation.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/guild/CreateChannel.kt:17:
@SerialName("permission_overwrites") val overwrites: List<Overwrite> = emptyList()
```

---

#### REST-CORE-017: `CreateChannel` Missing Modern Channel Properties
- **Severity / Category**: Medium / Feature Incompleteness
- **Documentation Reference**: `developers/resources/guild.mdx#create-guild-channel-json-params` (`rtc_region`, `video_quality_mode`, `default_auto_archive_duration`, `default_reaction_emoji`, `available_tags`, `default_sort_order`, `default_forum_layout`, `default_thread_rate_limit_per_user`, `flags`)
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/guild/CreateChannel.kt:9-20`
- **Description**: `CreateChannel` only includes legacy fields (`name`, `type`, `topic`, `bitrate`, `user_limit`, `rate_limit_per_user`, `position`, `permissions_overwrites`, `parent_id`, `nsfw`). Creating forum channels, media channels, or voice channels with custom RTC regions and video quality modes is unsupported.
- **Proposed Fix**: Add missing fields (`rtc_region`, `video_quality_mode`, `default_auto_archive_duration`, `default_reaction_emoji`, `available_tags`, `default_sort_order`, `default_forum_layout`, `default_thread_rate_limit_per_user`, `flags`) with `null` defaults to `CreateChannel`.

---

#### REST-CORE-018: `GuildClient.updateMember` Discards Response Body (Returns Unit instead of GuildMember)
- **Severity / Category**: Medium / Data Loss / Spec Desync
- **Documentation Reference**: `developers/resources/guild.mdx#modify-guild-member` (Route: `PATCH /guilds/{guild.id}/members/{user.id}`, returns `200 OK with a guild member object`)
- **SDK Reference**: `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/guild/GuildClient.kt:204`
- **Description**: In `GuildClient.kt`:
  ```kotlin
  public suspend fun updateMember(userId: String, patchMember: PatchGuildMember) {
      PATCH("/guilds/$guildId/members", "/$userId") {
          setBody(patchMember)
      }.body<Unit>()
  }
  ```
  Discord API returns the updated `GuildMember` representation. Diskord discards it with `.body<Unit>()` and returns `Unit`, forcing callers to make a separate `getMember` request to inspect updated state.
- **Proposed Fix**:
```kotlin
// In diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/guild/GuildClient.kt:204:
public suspend fun updateMember(userId: String, patchMember: PatchGuildMember): GuildMember {
    return PATCH("/guilds/$guildId/members", "/$userId") {
        setBody(patchMember)
    }.body()
}
```

#### REST-CORE-019: Missing Guild Incident Actions Endpoint and `IncidentsData` Model
- **Severity / Category**: Medium / Feature Incompleteness
- **Documentation Reference**: `developers/resources/guild.mdx#modify-guild-incident-actions` (Route: `PUT /guilds/{guild.id}/incident-actions`), `developers/resources/guild.mdx#incidents-data-object` (`invites_disabled_until`, `dms_disabled_until`, `dm_spam_detected_at`, `raid_detected_at`)
- **SDK Reference**: `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/guild/GuildClient.kt`, `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/Guild.kt`
- **Description**: Discord introduced raid/incident protection controls allowing bots with `MANAGE_GUILD` to enable emergency lockdown (disabling invites and DMs). Diskord completely lacks `PUT /guilds/{guild.id}/incident-actions` and the `IncidentsData` model.
- **Proposed Fix**: Define `IncidentsData` and `ModifyGuildIncidentActions` data classes, and add `modifyIncidentActions` to `GuildClient.kt`.

---

#### REST-CORE-020: Missing Search Guild Messages Endpoint
- **Severity / Category**: Medium / Feature Incompleteness
- **Documentation Reference**: `developers/resources/guild.mdx#search-guild-messages` (Route: `GET /guilds/{guild.id}/messages/search`)
- **SDK Reference**: `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/guild/GuildClient.kt`
- **Description**: Discord API v10 provides `GET /guilds/{guild.id}/messages/search` allowing searching across guild messages with extensive query filters (`content`, `author_id`, `has`, `min_id`, `max_id`, etc.). This route is completely missing from `GuildClient`.
- **Proposed Fix**: Add `searchGuildMessages` to `GuildClient.kt` with a query filter builder.

---

#### REST-CORE-021: Missing Get Guild Role and Get Guild Role Member Counts Endpoints
- **Severity / Category**: Medium / Feature Incompleteness
- **Documentation Reference**: `developers/resources/guild.mdx#get-guild-role` (Route: `GET /guilds/{guild.id}/roles/{role.id}`), `developers/resources/guild.mdx#get-guild-role-member-counts` (Route: `GET /guilds/{guild.id}/roles/member-counts`)
- **SDK Reference**: `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/guild/GuildClient.kt:294-350`
- **Description**: `GuildClient` provides `getRoles()`, `createRole()`, `deleteRole()`, and `updateRole()`, but lacks individual role lookup (`GET /guilds/{guild.id}/roles/{role.id}`) and member counts breakdown (`GET /guilds/{guild.id}/roles/member-counts`).
- **Proposed Fix**: Add `getRole(roleId: String): Role` and `getRoleMemberCounts(): Map<String, Int>` to `GuildClient.kt`.

---

#### REST-CORE-022: Guild Prune Endpoint Semantics Inverted and Body Serialization Defect
- **Severity / Category**: High / Inverted API Contract & Protocol Inversion
- **Documentation Reference**: `developers/resources/guild.mdx#begin-guild-prune` (Route: `POST /guilds/{guild.id}/prune`, JSON body params: `days`, `compute_prune_count`, `include_roles`)
- **SDK Reference**: `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/guild/GuildClient.kt:479-497`
- **Description**: In `GuildClient.kt`:
  ```kotlin
  public suspend fun prune(days: Int = 7): Pruned {
      return POST("/guilds/$guildId/prune") {
          parameter("days", days)
          parameter("compute_prune_count", false)
      }.body()
  }

  public suspend fun pruneWithResult(days: Int = 7) {
      POST("/guilds/$guildId/prune") {
          parameter("days", days)
          parameter("compute_prune_count", true)
      }.body<Unit>()
  }
  ```
  Two severe issues:
  1. **Inverted semantics**: `prune` sets `compute_prune_count=false` but expects a deserialized return body (`Pruned`), whereas `pruneWithResult` sets `compute_prune_count=true` and ignores the result (`body<Unit>()`). When `compute_prune_count` is false, Discord returns `{"pruned": null}`, but when true, it returns `{"pruned": <number>}`.
  2. **Query parameters instead of JSON body**: Discord docs require `POST /guilds/{guild.id}/prune` parameters to be sent in the JSON request body, not URL query parameters.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/guild/GuildPruneRequest.kt:
@Serializable
public data class GuildPruneRequest(
    @SerialName("days") val days: Int = 7,
    @SerialName("compute_prune_count") val computePruneCount: Boolean = true,
    @SerialName("include_roles") val includeRoles: List<String> = emptyList()
)

// In diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/guild/GuildClient.kt:
public suspend fun prune(days: Int = 7, computePruneCount: Boolean = true, includeRoles: List<String> = emptyList()): Pruned {
    return POST("/guilds/$guildId/prune") {
        setBody(GuildPruneRequest(days, computePruneCount, includeRoles))
    }.body()
}
```

---

#### REST-CORE-023: Role Models Missing Role Colors Structure
- **Severity / Category**: Low to Medium / Spec Desync
- **Documentation Reference**: `developers/resources/guild.mdx#role-object-role-structure` (`colors: ?role colors object`), `developers/resources/guild.mdx#role-colors-object` (`primary_color`, `secondary_color`, `tertiary_color`)
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/Role.kt:21-34`, `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/guild/CreateGuildRole.kt`, `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/guild/PatchRole.kt`
- **Description**: Discord introduced `colors` on roles to support multi-tone / gradient role styling. `Role`, `CreateGuildRole`, and `PatchRole` only have single integer `color: Color`.
- **Proposed Fix**: Define `RoleColors` model and add `@SerialName("colors") val colors: RoleColors? = null` to `Role`, `CreateGuildRole`, and `PatchRole`.

---

#### REST-CORE-024: `Guild` and `PatchGuild` Missing Modern Guild Settings Fields
- **Severity / Category**: Medium / Data Loss / Spec Desync
- **Documentation Reference**: `developers/resources/guild.mdx#guild-object-guild-structure` (`max_stage_video_channel_users`, `premium_progress_bar_enabled`, `safety_alerts_channel_id`, `incidents_data`), `developers/resources/guild.mdx#modify-guild-json-params` (`discovery_splash`, `features`, `description`, `premium_progress_bar_enabled`, `safety_alerts_channel_id`)
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/Guild.kt:15-68`, `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/guild/PatchGuild.kt:8-23`
- **Description**: `Guild` model lacks `max_stage_video_channel_users: Int?`, `premium_progress_bar_enabled: Boolean`, `safety_alerts_channel_id: String?`, and `incidents_data: IncidentsData?`. `PatchGuild` lacks `features`, `discovery_splash`, `description`, `premium_progress_bar_enabled`, and `safety_alerts_channel_id`.
- **Proposed Fix**: Add missing fields with default values to `Guild` and `PatchGuild`.

---

#### REST-CORE-025: `OnboardingPrompt` and `PromptOption` IDs Prevent Creating New Prompts/Options
- **Severity / Category**: High / Serialization Schema Error
- **Documentation Reference**: `developers/resources/guild.mdx#onboarding-prompt-object` (`id` is generated by Discord on creation; when creating prompts in `Modify Guild Onboarding`, `id` is omitted or optional)
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/guild/GuildOnboarding.kt:19, 30`
- **Description**: In `GuildOnboarding.kt`, `id` is declared as non-nullable `String` without a default value in both `OnboardingPrompt` and `PromptOption`. When constructing new prompts or options for `GuildClient.updateOnboarding()`, callers cannot omit `id` or pass `null`, resulting in deserialization failures or rejected requests by Discord when pseudo IDs are provided.
- **Proposed Fix**: Change `id: String? = null` in both `OnboardingPrompt` and `PromptOption`.

---

### Category 3: Guild Templates & Scheduled Events

#### REST-CORE-026: Template Model Typo (`id_dirty` vs `is_dirty`) and Non-Nullable Boolean
- **Severity / Category**: High / Deserialization Failure Crash
- **Documentation Reference**: `developers/resources/guild-template.mdx#guild-template-object-guild-template-structure` (`is_dirty: ?boolean`)
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/Template.kt:19`
- **Description**: In `Template.kt`:
  ```kotlin
  @SerialName("id_dirty") val isNotSynchronized: Boolean
  ```
  Two severe issues:
  1. Typo in `@SerialName`: Discord documentation defines `is_dirty`, but Diskord wrote `"id_dirty"`.
  2. Non-nullable type: `is_dirty` can be `null` in Discord API responses.
  When deserializing any guild template where `id_dirty` is not in the JSON, Kotlinx Serialization throws `MissingFieldException: Field 'id_dirty' is required for type with serial name 'com.jessecorbett.diskord.api.common.Template', but it was missing`.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/Template.kt:19:
@SerialName("is_dirty") val isDirty: Boolean? = null
```

---

#### REST-CORE-027: `TemplateClient.createGuild` Omits Required Body and Endpoint Decommissioned
- **Severity / Category**: High / Decommissioned API & Empty Body Bug
- **Documentation Reference**: `developers/resources/guild-template.mdx#create-guild-from-guild-template` (Route: `POST /guilds/templates/{template.code}`, body params: `name: string`, `icon?: string`), `docs/change-log.mdx` (July 28, 2025: Bot guild creation endpoints decommissioned)
- **SDK Reference**: `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/template/TemplateClient.kt:33-35`
- **Description**: In `TemplateClient.kt`:
  ```kotlin
  public suspend fun createGuild(templateCode: String): Guild =
      POST("/guilds/templates", "/$templateCode").body()
  ```
  1. The SDK method takes no parameters and sends no JSON body, while Discord API required `name` in the payload (resulting in 400 Bad Request).
  2. Per Discord's official changelog (July 28, 2025), bot guild creation has been decommissioned. This endpoint is no longer accessible to bot tokens.
- **Proposed Fix**: Mark `createGuild` with `@Deprecated("Bot guild creation has been decommissioned by Discord")`.

---

#### REST-CORE-028: `GuildScheduledEvent` Models Lack `recurrence_rule` Support
- **Severity / Category**: Medium / Feature Incompleteness
- **Documentation Reference**: `developers/resources/guild-scheduled-event.mdx#guild-scheduled-event-object` (`recurrence_rule: ?guild scheduled event recurrence rule object`), `developers/resources/guild-scheduled-event.mdx#guild-scheduled-event-recurrence-rule-object` (`start_time`, `end_time`, `frequency`, `interval`, `by_weekday`, `by_n_weekday`, `by_month`, `by_month_day`, `by_year_day`, `count`)
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/guild/GuildScheduledEvent.kt:11-30`, `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/guild/CreateGuildScheduledEvent.kt`, `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/guild/PatchGuildScheduledEvent.kt`
- **Description**: Discord supports recurring guild scheduled events via `recurrence_rule`. The `GuildScheduledEvent`, `CreateGuildScheduledEvent`, and `PatchGuildScheduledEvent` models completely lack `recurrence_rule`, preventing bots from inspecting or creating recurring events.
- **Proposed Fix**: Define `GuildScheduledEventRecurrenceRule` model and add `recurrence_rule: GuildScheduledEventRecurrenceRule? = null` to event models.

---

### Category 4: Audit Logs

#### REST-CORE-029: `AuditLog` Model Missing `application_commands`, `auto_moderation_rules`, `scheduled_events`, `threads`
- **Severity / Category**: High / Incomplete Audit Response & Data Loss
- **Documentation Reference**: `developers/resources/audit-log.mdx#audit-log-object-audit-log-structure` (`application_commands`, `auto_moderation_rules`, `guild_scheduled_events`, `threads`)
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/AuditLog.kt:12-20`
- **Description**: In `AuditLog.kt`:
  ```kotlin
  @Serializable
  public data class AuditLog(
      @SerialName("webhooks") val webhooks: List<Webhook>,
      @SerialName("users") val users: List<User>,
      @SerialName("audit_log_entries") val auditLogEntries: List<AuditLogEntry>,
      @SerialName("integrations") val integrations: List<PartialGuildIntegration>
  )
  ```
  Discord API v10 returns referenced entities in audit logs so that IDs in audit entries can be resolved without secondary API calls. The `AuditLog` model completely omits:
  - `application_commands: List<ApplicationCommand> = emptyList()`
  - `auto_moderation_rules: List<AutoModerationRule> = emptyList()`
  - `guild_scheduled_events: List<GuildScheduledEvent> = emptyList()`
  - `threads: List<Channel> = emptyList()`
  Additionally, `PartialGuildIntegration` is missing `application_id`.
- **Proposed Fix**: Add missing list fields to `AuditLog` with `= emptyList()` defaults.

---

#### REST-CORE-030: `AuditLogActionType` Missing AutoMod Quarantine and Home Settings Actions
- **Severity / Category**: Medium / Enum Incompleteness
- **Documentation Reference**: `developers/resources/audit-log.mdx#audit-log-entry-object-audit-log-events` (`AUTO_MODERATION_QUARANTINE_USER = 146`, `HOME_SETTINGS_CREATE = 190`, `HOME_SETTINGS_UPDATE = 191`)
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/AuditLog.kt:37-80`
- **Description**: `AuditLogActionType` enum omits:
  - `AUTO_MODERATION_QUARANTINE_USER(146)`
  - `HOME_SETTINGS_CREATE(190)`
  - `HOME_SETTINGS_UPDATE(191)`
- **Proposed Fix**: Add these enum values to `AuditLogActionType`.

---

#### REST-CORE-031: `AuditLogEntry` Sealed Subclasses Missing for Modern Action Types (Parser Crash)
- **Severity / Category**: Critical Bug / Runtime Deserialization Crash
- **Documentation Reference**: `developers/resources/audit-log.mdx#audit-log-entry-object-audit-log-structure` (action types: `144`, `145`, `146`, `150`, `151`, `190`, `191`)
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/AuditLogEntry.kt`
- **Description**: `AuditLogEntry` is a sealed class hierarchy where each subclass corresponds to an action type (e.g., `@SerialName("140") data class AutoModerationRuleCreateEntry`). Subclasses for the following action types are completely missing from `AuditLogEntry.kt`:
  - `144`: `AUTO_MODERATION_FLAG_TO_CHANNEL`
  - `145`: `AUTO_MODERATION_USER_COMMUNICATION_DISABLED`
  - `146`: `AUTO_MODERATION_QUARANTINE_USER`
  - `150`: `CREATOR_MONETIZATION_REQUEST_CREATED`
  - `151`: `CREATOR_MONETIZATION_TERMS_ACCEPTED`
  - `190`: `HOME_SETTINGS_CREATE`
  - `191`: `HOME_SETTINGS_UPDATE`
  When a guild audit log contains any of these actions, `kotlinx.serialization` crashes with `SerializationException: Serializer for subclass '<action_type>' is not found in the polymorphic scope of 'AuditLogEntry'`.
- **Proposed Fix**: Add missing entry subclasses to `AuditLogEntry.kt` and implement an `UnknownEntry` fallback serializer for unrecognized action type discriminators.

---

#### REST-CORE-032: `AuditLogEntry.userId` Declared Non-Null Instead of Nullable
- **Severity / Category**: High / Runtime Deserialization Failure
- **Documentation Reference**: `developers/resources/audit-log.mdx#audit-log-entry-object-audit-log-structure` (`user_id: ?snowflake: ID of the user or app that made the changes`)
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/AuditLogEntry.kt:14`
- **Description**: In `AuditLogEntry.kt`:
  ```kotlin
  public abstract val userId: String
  ```
  And in its concrete subclasses:
  ```kotlin
  @SerialName("user_id") override val userId: String
  ```
  In Discord API v10, `user_id` is nullable (`?snowflake`). Certain actions triggered automatically by Discord system processes or automations have a null `user_id`. When Diskord encounters a null `user_id`, deserialization fails with `NullPointerException` or `SerializationException`.
- **Proposed Fix**: Change `userId: String` to `userId: String?` in `AuditLogEntry` and all its subclasses.

---

#### REST-CORE-033: `GuildClient.getAuditLog` Missing `after` Query Parameter
- **Severity / Category**: Low to Medium / Incomplete Query Parameters
- **Documentation Reference**: `developers/resources/audit-log.mdx#get-guild-audit-log-query-string-params` (`user_id`, `action_type`, `before`, `after`, `limit`)
- **SDK Reference**: `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/guild/GuildClient.kt:619-633`
- **Description**: In `GuildClient.kt`:
  ```kotlin
  public suspend fun getAuditLog(
      userId: String? = null,
      actionType: AuditLogActionType? = null,
      before: String? = null,
      limit: Int = 50
  ): AuditLog
  ```
  `getAuditLog` provides parameters for `userId`, `actionType`, `before`, and `limit`, but omits `after: String? = null`. Callers cannot paginate forwards in the audit log.
- **Proposed Fix**: Add `after: String? = null` parameter to `GuildClient.getAuditLog`.

---

#### REST-CORE-034: `AuditLogChange` Polymorphic Deserializer Lacks Unknown Key Fallback
- **Severity / Category**: High / Deserialization Failure Risk
- **Documentation Reference**: `developers/resources/audit-log.mdx#audit-log-change-object`, `developers/resources/audit-log.mdx#audit-log-change-key`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/AuditLogChange.kt:10-25`
- **Description**: `AuditLogChange` is defined as a sealed class with `@JsonContentPolymorphicSerializer` matching specific keys (`"name"`, `"icon_hash"`, etc.). Whenever Discord introduces a new audit log key (such as `flags`, `status`, `applied_tags`), receiving that entry throws a `SerializationException`, breaking audit log fetching for the entire guild.
- **Proposed Fix**: Add an `UnknownAuditLogChange(val key: String, val rawOldValue: JsonElement?, val rawNewValue: JsonElement?)` fallback branch in the custom serializer for `AuditLogChange`.

---

## 5. Specialized REST Resources & Interactions Discrepancy Catalog (`REST-SPEC-001` – `REST-SPEC-044`)

This module covers all discrepancies identified across Specialized REST resources and Interactions: Users, Applications, Role Connection Metadata, Soundboard, Subscriptions, Lobbies, Voice States, OAuth2, Webhooks, Invites, Stage Instances, Auto Moderation, Monetization (Entitlements, SKUs), Application Commands, Interactions, and Components.

---

### Category 1: User & Application Management

#### REST-SPEC-001: Missing `UserClient` Class and Application Role Connection Endpoints
- **Severity / Category**: High / Missing Resource Client
- **Documentation Reference**: `developers/resources/user.mdx#get-current-user`, `developers/resources/user.mdx#get-current-user-application-role-connection`, `developers/resources/user.mdx#update-current-user-application-role-connection`, `developers/resources/user.mdx#delete-current-user-application-role-connection`
- **SDK Reference**: Missing `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/user/UserClient.kt`; partial methods scattered in `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/global/GlobalClient.kt:73-85, 142`
- **Description**: Diskord lacks a dedicated `UserClient` class. User operations are partially located in `GlobalClient` (`getUser`, `modifyUser`, `getUserConnections`). Furthermore, the official Discord endpoints for Application Role Connections are completely missing:
  - `GET /users/@me/applications/{application.id}/role-connection`
  - `PUT /users/@me/applications/{application.id}/role-connection`
  - `DELETE /users/@me/applications/{application.id}/role-connection`
- **Proposed Fix**: Create a dedicated `UserClient` class supporting both `@me` and scoped user contexts, and implement the application role connection endpoints:
```kotlin
// In diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/user/UserClient.kt:
package com.jessecorbett.diskord.api.user

import com.jessecorbett.diskord.api.common.ApplicationRoleConnection
import com.jessecorbett.diskord.api.common.User
import com.jessecorbett.diskord.api.common.UserConnection
import com.jessecorbett.diskord.internal.client.RestClient
import com.jessecorbett.diskord.util.DiskordInternals
import io.ktor.client.call.body
import io.ktor.client.request.setBody

@OptIn(DiskordInternals::class)
public class UserClient(public val userId: String = "@me", client: RestClient) : RestClient by client {
    public suspend fun getUser(): User = GET("/users/$userId").body()
    public suspend fun modifyCurrentUser(user: ModifyUser): User = PATCH("/users/@me") { setBody(user) }.body()
    public suspend fun getUserConnections(): List<UserConnection> = GET("/users/@me/connections").body()
    public suspend fun getApplicationRoleConnection(applicationId: String): ApplicationRoleConnection =
        GET("/users/@me/applications/$applicationId/role-connection").body()
    public suspend fun updateApplicationRoleConnection(
        applicationId: String,
        connection: UpdateApplicationRoleConnection
    ): ApplicationRoleConnection =
        PUT("/users/@me/applications/$applicationId/role-connection") { setBody(connection) }.body()
    public suspend fun deleteApplicationRoleConnection(applicationId: String): Unit =
        DELETE("/users/@me/applications/$applicationId/role-connection").body()
}
```

---

#### REST-SPEC-002: `ModifyUser` Non-nullable `username` and Missing `banner` Field
- **Severity / Category**: Medium / Missing Field & Mismatched Model
- **Documentation Reference**: `developers/resources/user.mdx#modify-current-user-json-params`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/global/ModifyUser.kt:7-10`
- **Description**: `ModifyUser` defines `username` as a required non-nullable parameter (`val username: String`), and lacks the `banner` image modification field. In the Discord API, all fields for `PATCH /users/@me` (`username`, `avatar`, `banner`) are optional. Requiring `username` forces callers to fetch the user first just to change the avatar or banner.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/global/ModifyUser.kt:
@Serializable
public data class ModifyUser(
    @SerialName("username") val username: String? = null,
    @SerialName("avatar") val base64AvatarData: String? = null,
    @SerialName("banner") val base64BannerData: String? = null
)
```

---

#### REST-SPEC-003: `UserConnection` Missing Modern Fields and Serialization Rigidity
- **Severity / Category**: Medium / Missing Fields & Spec Desync
- **Documentation Reference**: `developers/resources/user.mdx#connection-object-connection-structure`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/UserConnection.kt:7-13`
- **Description**: `UserConnection` lacks several fields returned by Discord v10:
  - `verified`: `Boolean`
  - `friend_sync`: `Boolean`
  - `show_activity`: `Boolean`
  - `two_way_link`: `Boolean`
  - `visibility`: `Int` (`0` for None, `1` for Everyone)
  Additionally, `revoked` is a non-optional boolean in Diskord (`val revoked: Boolean`) while Discord documentation specifies `revoked?` as optional, and `integrations` is non-null `List<GuildIntegration>` while Discord specifies an optional array of partial server integrations.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/UserConnection.kt:
@Serializable
public data class UserConnection(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("type") val type: String,
    @SerialName("revoked") val revoked: Boolean? = null,
    @SerialName("integrations") val integrations: List<PartialGuildIntegration> = emptyList(),
    @SerialName("verified") val isVerified: Boolean = false,
    @SerialName("friend_sync") val friendSync: Boolean = false,
    @SerialName("show_activity") val showActivity: Boolean = false,
    @SerialName("two_way_link") val twoWayLink: Boolean = false,
    @SerialName("visibility") val visibility: ConnectionVisibility = ConnectionVisibility.NONE
)
```

---

#### REST-SPEC-004: `User` Model Missing `primary_guild` and `collectibles`
- **Severity / Category**: Medium / Missing Fields
- **Documentation Reference**: `developers/resources/user.mdx#user-object-user-structure`, `developers/resources/user.mdx#user-object-user-primary-guild`, `developers/resources/user.mdx#collectibles-collectible-structure`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/User.kt:9-27`
- **Description**: The `User` data model is missing modern fields:
  - `primary_guild`: `UserPrimaryGuild?` containing server tag and identity information (`identity_guild_id`, `identity_enabled`, `tag`, `badge`).
  - `collectibles`: `Collectibles?` containing profile collectibles such as `nameplate` (`sku_id`, `asset`, `label`, `palette`).
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/User.kt:
@SerialName("primary_guild") val primaryGuild: UserPrimaryGuild? = null,
@SerialName("collectibles") val collectibles: Collectibles? = null

@Serializable
public data class UserPrimaryGuild(
    @SerialName("identity_guild_id") val identityGuildId: String? = null,
    @SerialName("identity_enabled") val identityEnabled: Boolean? = null,
    @SerialName("tag") val tag: String? = null,
    @SerialName("badge") val badge: String? = null
)

@Serializable
public data class Collectibles(
    @SerialName("nameplate") val nameplate: Nameplate? = null
)

@Serializable
public data class Nameplate(
    @SerialName("sku_id") val skuId: String,
    @SerialName("asset") val asset: String,
    @SerialName("label") val label: String? = null,
    @SerialName("palette") val palette: String
)
```

---

#### REST-SPEC-005: `UserFlag` Missing `CERTIFIED_MODERATOR` and `BOT_HTTP_INTERACTIONS` Bitmasks
- **Severity / Category**: Low to Medium / Missing Bitmask Value
- **Documentation Reference**: `developers/resources/user.mdx#user-object-user-flags`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/UserFlag.kt:11-25`
- **Description**: `UserFlag` enum is missing two flags:
  - `CERTIFIED_MODERATOR`: bit `1 << 18` (`0x00040000`) - "Moderator Programs Alumni"
  - `BOT_HTTP_INTERACTIONS`: bit `1 << 19` (`0x00080000`) - "Bot uses only HTTP interactions and is shown in the online member list"
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/UserFlag.kt:
public enum class UserFlag(internal val mask: Int) {
    // ... existing flags ...
    CERTIFIED_MODERATOR(0x00040000),
    BOT_HTTP_INTERACTIONS(0x00080000);
}
```

---

#### REST-SPEC-006: Missing `ApplicationClient` Class and Application Resource Endpoints
- **Severity / Category**: High / Missing Resource Client
- **Documentation Reference**: `developers/resources/application.mdx#get-current-application`, `developers/resources/application.mdx#edit-current-application`
- **SDK Reference**: Missing `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/application/ApplicationClient.kt`; missing `Application` model in `diskord-models`
- **Description**: Diskord does not implement `ApplicationClient` or any REST endpoints for managing the bot's application:
  - `GET /applications/@me` (Get Current Application)
  - `PATCH /applications/@me` (Edit Current Application)
  There is also no full `Application` model in `:diskord-models` (only a stripped-down `IntegrationApplication` and `MessageApplication`).
- **Proposed Fix**: Create `ApplicationClient.kt` and model `Application.kt` with fields `bot_public`, `bot_require_code_grant`, `verify_key`, `interactions_endpoint_url`, `tags`, `install_params`, `integration_types_config`, etc.

---

#### REST-SPEC-007: Missing Application Activity Instance Endpoint and Model
- **Severity / Category**: High / Missing Endpoint & Model
- **Documentation Reference**: `developers/resources/application.mdx#get-application-activity-instance`
- **SDK Reference**: Missing in `diskord-rest` and `diskord-models`
- **Description**: Discord provides `GET /applications/{application.id}/activity-instances/{instance_id}` to retrieve active Activity instance metadata (preventing duplicate or unwanted activity sessions). Neither the endpoint nor the `ActivityInstance` model (`application_id`, `instance_id`, `launch_id`, `location`, `users`) exists in Diskord.
- **Proposed Fix**: Add endpoint in `ApplicationClient` and create `ActivityInstance` data models:
```kotlin
public suspend fun getActivityInstance(instanceId: String): ActivityInstance =
    GET("/applications/$applicationId/activity-instances/$instanceId").body()
```

---

#### REST-SPEC-008: Missing Application Role Connection Metadata Endpoints and Models
- **Severity / Category**: High / Missing Endpoint & Models
- **Documentation Reference**: `developers/resources/application-role-connection-metadata.mdx#get-application-role-connection-metadata-records`, `developers/resources/application-role-connection-metadata.mdx#update-application-role-connection-metadata-records`
- **SDK Reference**: Missing in `diskord-rest` and `diskord-models`
- **Description**: Diskord has zero support for Application Role Connection Metadata:
  - `GET /applications/{application.id}/role-connections/metadata`
  - `PUT /applications/{application.id}/role-connections/metadata`
  Missing data classes `ApplicationRoleConnectionMetadata` (`type`, `key`, `name`, `name_localizations`, `description`, `description_localizations`) and enum `ApplicationRoleConnectionMetadataType` (1 through 8).
- **Proposed Fix**: Add methods to `ApplicationClient` and declare `ApplicationRoleConnectionMetadata` and `ApplicationRoleConnectionMetadataType`.

---

#### REST-SPEC-009: Missing Application Emojis Endpoints (5 Endpoints)
- **Severity / Category**: High / Missing Endpoints
- **Documentation Reference**: `developers/resources/emoji.mdx#list-application-emojis`, `developers/resources/emoji.mdx#get-application-emoji`, `developers/resources/emoji.mdx#create-application-emoji`, `developers/resources/emoji.mdx#modify-application-emoji`, `developers/resources/emoji.mdx#delete-application-emoji`
- **SDK Reference**: Missing in `diskord-rest` (Guild emojis exist in `GuildClient:187-191`, but application emojis do not exist anywhere)
- **Description**: Discord allows apps to have global custom emojis registered directly under the application:
  - `GET /applications/{application.id}/emojis`
  - `GET /applications/{application.id}/emojis/{emoji.id}`
  - `POST /applications/{application.id}/emojis`
  - `PATCH /applications/{application.id}/emojis/{emoji.id}`
  - `DELETE /applications/{application.id}/emojis/{emoji.id}`
  None of these 5 endpoints are implemented in Diskord.
- **Proposed Fix**: Implement application emoji CRUD on `ApplicationClient`:
```kotlin
public suspend fun getEmojis(): ApplicationEmojisResponse = GET("/applications/$applicationId/emojis").body()
public suspend fun getEmoji(emojiId: String): Emoji = GET("/applications/$applicationId/emojis/$emojiId").body()
public suspend fun createEmoji(emoji: CreateApplicationEmoji): Emoji = POST("/applications/$applicationId/emojis") { setBody(emoji) }.body()
public suspend fun updateEmoji(emojiId: String, emoji: PatchApplicationEmoji): Emoji = PATCH("/applications/$applicationId/emojis/$emojiId") { setBody(emoji) }.body()
public suspend fun deleteEmoji(emojiId: String): Unit = DELETE("/applications/$applicationId/emojis/$emojiId").body()
```

---

### Category 2: Soundboard, Subscriptions, Lobbies, Voice & OAuth2

#### REST-SPEC-010: Missing `SoundboardClient` Class and Audio Resource Endpoints (7 Endpoints)
- **Severity / Category**: High / Missing Resource Client
- **Documentation Reference**: `developers/resources/soundboard.mdx`
- **SDK Reference**: Missing `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/soundboard/SoundboardClient.kt`
- **Description**: Discord soundboard audio system is completely absent from Diskord SDK:
  - `POST /channels/{channel.id}/send-soundboard-sound`
  - `GET /soundboard-default-sounds`
  - `GET /guilds/{guild.id}/soundboard-sounds`
  - `GET /guilds/{guild.id}/soundboard-sounds/{sound.id}`
  - `POST /guilds/{guild.id}/soundboard-sounds`
  - `PATCH /guilds/{guild.id}/soundboard-sounds/{sound.id}`
  - `DELETE /guilds/{guild.id}/soundboard-sounds/{sound.id}`
  Missing data models: `SoundboardSound`, `SendSoundboardSound`, `CreateSoundboardSound`, `PatchSoundboardSound`.
- **Proposed Fix**: Create `SoundboardClient` and corresponding data models.

---

#### REST-SPEC-011: Missing `SubscriptionClient` Class and Monetization Endpoints
- **Severity / Category**: High / Missing Resource Client
- **Documentation Reference**: `developers/resources/subscription.mdx`
- **SDK Reference**: Missing `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/monetization/SubscriptionClient.kt`
- **Description**: While `EntitlementClient` handles entitlements and SKUs, Discord's recurring payment Subscriptions resource is completely unrepresented:
  - `GET /skus/{sku.id}/subscriptions`
  - `GET /skus/{sku.id}/subscriptions/{subscription.id}`
  Missing data classes `Subscription` (`id`, `user_id`, `sku_ids`, `entitlement_ids`, `renewal_sku_ids`, `current_period_start`, `current_period_end`, `status`, `canceled_at`, `country`) and enum `SubscriptionStatus` (`ACTIVE(0)`, `INACTIVE(1)`, `ENDING(2)`).
- **Proposed Fix**: Implement `SubscriptionClient(skuId: String, client: RestClient)` and `Subscription.kt` models.

---

#### REST-SPEC-012: Missing `LobbyClient` Class and Matchmaking Endpoints (15+ Endpoints)
- **Severity / Category**: High / Missing Resource Client
- **Documentation Reference**: `developers/resources/lobby.mdx`
- **SDK Reference**: Missing `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/lobby/LobbyClient.kt`
- **Description**: Diskord completely lacks support for the Lobby matchmaking REST resource (15+ endpoints):
  - `POST /lobbies`, `PUT /lobbies`, `GET /lobbies/{id}`, `PATCH /lobbies/{id}`, `DELETE /lobbies/{id}`
  - `PUT /lobbies/{id}/members/{user.id}`, `POST /lobbies/{id}/members/bulk`, `DELETE /lobbies/{id}/members/{user.id}`, `DELETE /lobbies/{id}/members/@me`
  - `PATCH /lobbies/{id}/channel-linking`, `POST /lobbies/{id}/messages`, `GET /lobbies/{id}/messages`, `PUT /lobbies/{id}/messages/{id}/moderation-metadata`
  - Missing models `Lobby`, `LobbyMember`, `LobbyMemberFlags`.
- **Proposed Fix**: Create `LobbyClient.kt` and supporting data models in `:diskord-models`.

---

#### REST-SPEC-013: Poll Endpoint Architecture and Fictitious Vote Deletion
- **Severity / Category**: Medium / Architecture Mismatch & Unsupported Endpoint
- **Documentation Reference**: `developers/resources/poll.mdx#poll-endpoints`
- **SDK Reference**: `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/channel/ChannelClient.kt:677-693`
- **Description**:
  1. Poll endpoints (`expirePoll`, `getAnswerVoters`, `deleteVote`) are in `ChannelClient` rather than a dedicated `PollClient`.
  2. `deleteVote` in `ChannelClient.kt:692` implements `DELETE /channels/{channelId}/polls/{messageId}/answers/{answerId}`. However, Discord documentation explicitly states: *"Apps are not allowed to vote on polls. No rights! :)"*. Bots cannot self-vote or delete their own vote via this path; this endpoint only exists for user OAuth tokens.
- **Proposed Fix**: Deprecate or document the user-token constraint on `deleteVote`, and introduce a clean `PollClient` sub-client or extension.

---

#### REST-SPEC-014: Missing Voice State REST Endpoints in `GuildClient` (4 Endpoints)
- **Severity / Category**: High / Missing Endpoints
- **Documentation Reference**: `developers/resources/voice.mdx#get-current-user-voice-state`, `developers/resources/voice.mdx#get-user-voice-state`, `developers/resources/voice.mdx#modify-current-user-voice-state`, `developers/resources/voice.mdx#modify-user-voice-state`
- **SDK Reference**: Missing in `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/guild/GuildClient.kt`
- **Description**: `GuildClient` has no methods for voice state inspection or modification:
  - `GET /guilds/{guild.id}/voice-states/@me`
  - `GET /guilds/{guild.id}/voice-states/{user.id}`
  - `PATCH /guilds/{guild.id}/voice-states/@me` (Modify Current User Voice State - suppressing or requesting to speak in Stage channels)
  - `PATCH /guilds/{guild.id}/voice-states/{user.id}` (Modify User Voice State - server muting/suppressing members)
- **Proposed Fix**: Add the 4 methods to `GuildClient.kt`:
```kotlin
public suspend fun getCurrentUserVoiceState(): VoiceState = GET("/guilds/$guildId/voice-states/@me").body()
public suspend fun getUserVoiceState(userId: String): VoiceState = GET("/guilds/$guildId/voice-states/$userId").body()
public suspend fun modifyCurrentUserVoiceState(patch: PatchCurrentUserVoiceState): Unit =
    PATCH("/guilds/$guildId/voice-states/@me") { setBody(patch) }.body()
public suspend fun modifyUserVoiceState(userId: String, patch: PatchUserVoiceState): Unit =
    PATCH("/guilds/$guildId/voice-states/$userId") { setBody(patch) }.body()
```

---

#### REST-SPEC-015: `VoiceState` Missing `request_to_speak_timestamp` and KDoc Clarification
- **Severity / Category**: Medium / Missing Field
- **Documentation Reference**: `developers/resources/voice.mdx#voice-state-object-voice-state-structure`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/VoiceState.kt:7-20`
- **Description**: `VoiceState` is missing `@SerialName("request_to_speak_timestamp") val requestToSpeakTimestamp: String? = null`. This field is vital for Stage channel speaker queues. Additionally, line 19 names `@SerialName("suppress") val userIsMutedByCurrentUser: Boolean`, which is semantically inaccurate (suppress denotes whether the user's permission to speak is denied by the server/stage instance, not muted locally by the current user).
- **Proposed Fix**: Add `requestToSpeakTimestamp` and alias/correct `suppress`.

---

#### REST-SPEC-016: Missing OAuth2 Information Endpoints in `GlobalClient`
- **Severity / Category**: High / Missing Endpoints & Models
- **Documentation Reference**: `developers/topics/oauth2.mdx#get-current-bot-application-information`, `developers/topics/oauth2.mdx#get-current-authorization-information`
- **SDK Reference**: Missing in `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/global/GlobalClient.kt`
- **Description**: Discord provides two essential OAuth2 verification endpoints:
  - `GET /oauth2/applications/@me` (returns bot's application object)
  - `GET /oauth2/@me` (returns current authorization info: `application`, `scopes`, `expires`, `user`)
  Neither exists in `GlobalClient`.
- **Proposed Fix**: Add `getCurrentBotApplication()` and `getCurrentAuthorizationInfo()` to `GlobalClient`.

---

### Category 3: Webhooks

#### REST-SPEC-017: Critical Bug: `WebhookType` Enum Ordinal Mismatch (Off-by-One)
- **Severity / Category**: Critical Bug / Enum Ordinal Mismatch
- **Documentation Reference**: `developers/resources/webhook.mdx#webhook-object-webhook-types`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/Webhook.kt:22-33`
- **Description**: `WebhookType` enum codes are off-by-one and missing type 3:
  - Diskord defines: `INCOMING(0)`, `CHANNEL_FOLLOWER(1)`
  - Discord API spec defines: `INCOMING(1)`, `CHANNEL_FOLLOWER(2)`, `APPLICATION(3)`
  Consequences: Incoming webhooks (Discord code 1) deserialize as `CHANNEL_FOLLOWER`. Channel Follower webhooks (Discord code 2) deserialize as `UNKNOWN`. Application webhooks (Discord code 3) deserialize as `UNKNOWN`.
- **Proposed Fix**: Correct the enum codes in `Webhook.kt`:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/Webhook.kt:
@Serializable(with = WebhookTypeSerializer::class)
public enum class WebhookType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    INCOMING(1),
    CHANNEL_FOLLOWER(2),
    APPLICATION(3)
}
```

---

#### REST-SPEC-018: `Webhook` Model Non-nullable `channel_id` Crash and Missing Fields
- **Severity / Category**: High / Deserialization Failure & Missing Fields
- **Documentation Reference**: `developers/resources/webhook.mdx#webhook-object-webhook-structure`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/Webhook.kt:9-19`
- **Description**:
  1. `channel_id` is declared non-nullable (`val channelId: String`), but Discord specification marks it as `?snowflake` (`null` for interaction/application webhooks or unattached webhooks). Deserializing an application webhook with null `channel_id` throws a `SerializationException`.
  2. Missing fields:
     - `url`: `String?` (the url used for executing the webhook)
     - `source_guild`: `PartialGuild?` (for Channel Follower webhooks)
     - `source_channel`: `PartialChannel?` (for Channel Follower webhooks)
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/Webhook.kt:
@Serializable
public data class Webhook(
    @SerialName("id") val id: String,
    @SerialName("type") val type: WebhookType,
    @SerialName("guild_id") val guildId: String? = null,
    @SerialName("channel_id") val channelId: String? = null,
    @SerialName("user") val user: User? = null,
    @SerialName("name") val defaultName: String?,
    @SerialName("avatar") val defaultAvatarHash: String?,
    @SerialName("token") val token: String? = null,
    @SerialName("application_id") val applicationId: String? = null,
    @SerialName("url") val url: String? = null,
    @SerialName("source_guild") val sourceGuild: PartialGuild? = null,
    @SerialName("source_channel") val sourceChannel: PartialChannel? = null
)
```

---

#### REST-SPEC-019: `WebhookClient.execute` Missing `with_components` Query Parameter
- **Severity / Category**: Medium / Missing Query Parameter
- **Documentation Reference**: `developers/resources/webhook.mdx#execute-webhook-query-string-params`
- **SDK Reference**: `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/webhook/WebhookClient.kt:97-110`
- **Description**: `WebhookClient.execute()` only supports `wait` and `thread_id` query params. It is missing `with_components: Boolean = false`. Without setting `with_components=true`, Discord ignores any interactive components sent in non-application-owned webhook requests.
- **Proposed Fix**: Add `withComponents: Boolean = false` to `execute()` and append `&with_components=$withComponents` to the query string when true.

---

#### REST-SPEC-020: Missing GitHub and Slack Compatible Webhook Execution Endpoints
- **Severity / Category**: Medium / Missing Endpoints
- **Documentation Reference**: `developers/resources/webhook.mdx#execute-github-compatible-webhook`, `developers/resources/webhook.mdx#execute-slack-compatible-webhook`
- **SDK Reference**: `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/webhook/WebhookClient.kt`
- **Description**: Missing endpoints for executing third-party webhooks:
  - `POST /webhooks/{webhook.id}/{webhook.token}/github`
  - `POST /webhooks/{webhook.id}/{webhook.token}/slack`
- **Proposed Fix**: Add `executeGitHub(webhookToken: String, payload: String, ...)` and `executeSlack(webhookToken: String, payload: String, ...)` to `WebhookClient.kt`.

---

#### REST-SPEC-021: `CreateWebhookMessage` Missing Forum Thread and Poll Fields, Flags Type Inversion
- **Severity / Category**: Medium / Missing Fields & Type Inversion
- **Documentation Reference**: `developers/resources/webhook.mdx#execute-webhook-jsonform-params`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/webhook/CreateWebhookMessage.kt:24-35`
- **Description**:
  1. `CreateWebhookMessage` is missing `thread_name: String? = null` (required when posting to forum/media channels to create a new thread), `applied_tags: List<String>? = null` (tag IDs to apply to created forum thread), `poll: CreatePoll? = null`, and `attachments: List<AttachmentRequest>? = null`.
  2. `flags` is wrongly typed as `InteractionCommandCallbackDataFlags` instead of a message flags type (supporting `SUPPRESS_EMBEDS`, `SUPPRESS_NOTIFICATIONS`, `IS_COMPONENTS_V2`).
- **Proposed Fix**: Add the missing properties to `CreateWebhookMessage.kt`.

---

#### REST-SPEC-022: `PatchWebhookMessage` Missing Flags, Polls, and `with_components` Query Param
- **Severity / Category**: Medium / Missing Fields & Query Parameter
- **Documentation Reference**: `developers/resources/webhook.mdx#edit-webhook-message-query-string-params`, `developers/resources/webhook.mdx#edit-webhook-message-jsonform-params`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/webhook/PatchWebhookMessage.kt:11-19`, `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/webhook/WebhookClient.kt:142-152`
- **Description**:
  1. `PatchWebhookMessage` is missing `flags: Int? = null` (`SUPPRESS_EMBEDS`, `IS_COMPONENTS_V2`) and `poll: CreatePoll? = null`.
  2. `WebhookClient.updateWebhookMessage()` does not accept `withComponents: Boolean = false` query parameter.
- **Proposed Fix**: Update `PatchWebhookMessage` and add `withComponents` parameter to `WebhookClient.updateWebhookMessage()`.

---

### Category 4: Invites & Stage Instances

#### REST-SPEC-023: `CreateInvite` SerialName Typos (`target_user` & `target_user_type`)
- **Severity / Category**: Critical Bug / SerialName Typo
- **Documentation Reference**: `developers/resources/channel.mdx#create-channel-invite-json-params`, `developers/resources/invite.mdx#invite-object-invite-target-types`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/channel/CreateInvite.kt:12-13`
- **Description**: In `CreateInvite`:
  - `@SerialName("target_user") val targetUserId: String? = null` -> Discord API field name is `target_user_id`!
  - `@SerialName("target_user_type") val targetUserType: Int? = null` -> Discord API field name is `target_type`!
  - Additionally, `target_application_id: String? = null` is completely missing.
  Because of this typo, Discord ignores both parameters when creating voice/stream invites.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/channel/CreateInvite.kt:
@Serializable
public data class CreateInvite(
    @SerialName("max_age") val expiresInSeconds: Int = 86400,
    @SerialName("max_uses") val maxUses: Int = 0,
    @SerialName("temporary") val temporaryMembership: Boolean = false,
    @SerialName("unique") val doNotAttemptReuse: Boolean = false,
    @SerialName("target_type") val targetType: Int? = null,
    @SerialName("target_user_id") val targetUserId: String? = null,
    @SerialName("target_application_id") val targetApplicationId: String? = null
)
```

---

#### REST-SPEC-024: `Invite` Model SerialName Mismatch and Missing Fields
- **Severity / Category**: Medium / Missing Fields & SerialName Mismatch
- **Documentation Reference**: `developers/resources/invite.mdx#invite-object-invite-structure`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/Invite.kt:8-17`
- **Description**:
  1. Line 16: `@SerialName("target_user_type") val targetUserType: Int? = null` -> Discord API field name is `target_type`.
  2. Missing fields in `Invite`:
     - `type`: `Int` (`0` GUILD, `1` GROUP_DM, `2` FRIEND)
     - `target_application`: `IntegrationApplication?`
     - `expires_at`: `String?`
     - `guild_scheduled_event`: `GuildScheduledEvent?`
     - `flags`: `Int?` (`IS_GUEST_INVITE = 1 << 0`)
     - `roles`: `List<PartialRole>?`
  3. `InviteMetadata`: Discord returns `uses`, `max_uses`, `max_age`, `temporary`, `created_at` at the root of the invite payload, not nested inside an artificial `invite_metadata` object.
- **Proposed Fix**: Correct `Invite.kt` to flatten metadata and include all documented fields.

---

#### REST-SPEC-025: Missing Targeted Invite Endpoints (5 Endpoints)
- **Severity / Category**: High / Missing Endpoints
- **Documentation Reference**: `developers/resources/invite.mdx#remove-target-user`, `developers/resources/invite.mdx#update-target-users`, `developers/resources/invite.mdx#bulk-add-target-users`, `developers/resources/invite.mdx#bulk-delete-target-users`, `developers/resources/invite.mdx#get-target-users-job-status`
- **SDK Reference**: `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/invite/InviteClient.kt:18-35`
- **Description**: Discord provides 5 endpoints for targeted invites:
  - `DELETE /invites/{invite.code}/target-users/{user.id}`
  - `PUT /invites/{invite.code}/target-users`
  - `POST /invites/{invite.code}/target-users/bulk-add`
  - `POST /invites/{invite.code}/target-users/bulk-delete`
  - `GET /invites/{invite.code}/target-users/job-status`
  None of these exist in `InviteClient`.
- **Proposed Fix**: Add the 5 target user management endpoints to `InviteClient.kt`.

---

#### REST-SPEC-026: `StagePrivacyLevel.PUBLIC` and `discoverable_disabled` Deprecated
- **Severity / Category**: Low / Deprecation Notice
- **Documentation Reference**: `developers/resources/stage-instance.mdx#stage-instance-object-privacy-level`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/stage/StageInstance.kt:20-24`
- **Description**: In Discord v10, `StagePrivacyLevel.PUBLIC (1)` is deprecated (stage discovery has been discontinued; all new stage instances must be `GUILD_ONLY = 2`). `StageInstance.discoverable_disabled` is also deprecated. Diskord lacks deprecation notices and still exposes `PUBLIC(1)`.
- **Proposed Fix**: Mark `PUBLIC(1)` and `discoverableDisabled` as `@Deprecated`.

---

### Category 5: Auto Moderation

#### REST-SPEC-027: `AutoModerationEventType` Missing `MEMBER_UPDATE(2)`
- **Severity / Category**: Medium / Missing Enum Value
- **Documentation Reference**: `developers/resources/auto-moderation.mdx#auto-moderation-rule-object-event-types`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/automod/AutoModerationRule.kt:24-27`
- **Description**: `AutoModerationEventType` only contains `MESSAGE_SEND(1)`. Discord documentation specifies `MEMBER_UPDATE(2)` (when a member edits their profile).
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/automod/AutoModerationRule.kt:
public enum class AutoModerationEventType(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    MESSAGE_SEND(1),
    MEMBER_UPDATE(2)
}
```

---

#### REST-SPEC-028: `AutoModerationRule` Non-nullable `triggerMetadata` Deserialization Crash
- **Severity / Category**: Critical Bug / Deserialization Failure
- **Documentation Reference**: `developers/resources/auto-moderation.mdx#auto-moderation-rule-object-auto-moderation-rule-structure`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/automod/AutoModerationRule.kt:16`
- **Description**: `AutoModerationRule` defines `triggerMetadata` as non-nullable (`val triggerMetadata: TriggerMetadata`). For rules with trigger type `SPAM(3)`, trigger metadata is not applicable and may be null or omitted in API responses, causing deserialization failures.
- **Proposed Fix**:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/automod/AutoModerationRule.kt:16:
@SerialName("trigger_metadata") val triggerMetadata: TriggerMetadata? = null
```

---

### Category 6: Monetization (SKUs & Entitlements)

#### REST-SPEC-029: `EntitlementClient` Missing `getEntitlement` and `exclude_deleted` Query Parameter
- **Severity / Category**: High / Missing Endpoint & Query Parameter
- **Documentation Reference**: `developers/resources/entitlement.mdx#get-entitlement`, `developers/resources/entitlement.mdx#list-entitlements-query-string-params`
- **SDK Reference**: `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/monetization/EntitlementClient.kt:25-44`
- **Description**:
  1. Missing `getEntitlement(entitlementId: String): Entitlement` (`GET /applications/{app.id}/entitlements/{entitlement.id}`).
  2. `getEntitlements()` is missing query parameter `exclude_deleted: Boolean = true` (defaults to true in Discord API).
- **Proposed Fix**: Add `getEntitlement()` and add `excludeDeleted: Boolean? = null` parameter to `getEntitlements()`.

---

#### REST-SPEC-030: `Entitlement` Missing `subscription_id` Field
- **Severity / Category**: Medium / Missing Field
- **Documentation Reference**: `developers/resources/entitlement.mdx#entitlement-object-entitlement-example`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/monetization/Entitlement.kt:9-20`
- **Description**: `Entitlement` is missing `subscription_id: String? = null` (ID of the parent subscription, present for `APPLICATION_SUBSCRIPTION`).
- **Proposed Fix**: Add `@SerialName("subscription_id") val subscriptionId: String? = null` to `Entitlement.kt`.

---

#### REST-SPEC-031: `Sku` Missing `SkuFlags` Constants and Modern Fields
- **Severity / Category**: Medium / Missing Bitmask Constants & Fields
- **Documentation Reference**: `developers/resources/sku.mdx#sku-object-sku-flags`, `developers/resources/sku.mdx#sku-object-sku-structure`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/monetization/Entitlement.kt:48-55`
- **Description**: `Sku` defines `flags: Int = 0` as a raw integer without typed bitmask constants (`AVAILABLE = 1 << 2`, `GUILD_SUBSCRIPTION = 1 << 7`, `USER_SUBSCRIPTION = 1 << 8`). Also missing fields `dependent_sku_id: String?`, `access_type: Int?`, `features: List<String>?`, `release_date: String?`, `show_age_gate: Boolean?`.
- **Proposed Fix**: Create `SkuFlags` bitmask class and add missing fields to `Sku.kt`.

---

### Category 7: Interactions & Message Components

#### REST-SPEC-032: Critical Bug: `MessageComponentSerializer` Fatal Crash on Modern Components (Types 9–23)
- **Severity / Category**: Critical Bug / Fatal Runtime Crash
- **Documentation Reference**: `developers/components/reference.mdx#component-object-component-types`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/internal/MessageComponentSerializer.kt:8-20`, `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/Message.kt:185-290`
- **Description**: Diskord only recognizes component types 1 to 8. It is completely missing all modern layout and content components (types 9-23):
  - 9: `Section`
  - 10: `TextDisplay`
  - 11: `Thumbnail`
  - 12: `MediaGallery`
  - 13: `File`
  - 14: `Separator`
  - 17: `Container`
  - 18: `Label`
  - 19: `FileUpload`
  - 21: `RadioGroup`
  - 22: `CheckboxGroup`
  - 23: `Checkbox`
  Furthermore, `MessageComponentSerializer.kt:18` contains `else -> error("Unknown MessageComponent $type")`. Any incoming message containing any modern component instantly crashes the client with `IllegalStateException`!
- **Proposed Fix**: Implement classes for types 9 through 23, add an `UnknownComponent(override val type: Int)` fallback, and remove the fatal `error(...)` call:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/internal/MessageComponentSerializer.kt:
public object MessageComponentSerializer : JsonContentPolymorphicSerializer<MessageComponent>(MessageComponent::class) {
    override fun selectDeserializer(element: JsonElement): DeserializationStrategy<MessageComponent> {
        return when (val type = element.jsonObject["type"]?.jsonPrimitive?.intOrNull) {
            1 -> ActionRow.serializer()
            2 -> Button.serializer()
            3 -> TextSelectMenu.serializer()
            4 -> TextInput.serializer()
            5 -> UserSelectMenu.serializer()
            6 -> RoleSelectMenu.serializer()
            7 -> MentionableSelectMenu.serializer()
            8 -> ChannelSelectMenu.serializer()
            9 -> Section.serializer()
            10 -> TextDisplay.serializer()
            11 -> Thumbnail.serializer()
            12 -> MediaGallery.serializer()
            13 -> FileComponent.serializer()
            14 -> Separator.serializer()
            17 -> Container.serializer()
            18 -> LabelComponent.serializer()
            19 -> FileUpload.serializer()
            21 -> RadioGroup.serializer()
            22 -> CheckboxGroup.serializer()
            23 -> Checkbox.serializer()
            else -> UnknownComponent.serializer()
        }
    }
}
```

---

#### REST-SPEC-033: `ButtonStyle` Missing `Premium(6)` and `Button.sku_id` Field
- **Severity / Category**: Medium / Missing Enum Value & Field
- **Documentation Reference**: `developers/components/reference.mdx#button-button-styles`, `developers/components/reference.mdx#premium-buttons`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/Message.kt:200-209, 292-300`
- **Description**:
  1. `ButtonStyle` is missing `Premium(6)`.
  2. `Button` is missing `@SerialName("sku_id") public val skuId: String? = null` (required for premium style buttons that trigger in-app purchases).
  3. `Button` is missing optional component identifier `id: Int? = null`.
- **Proposed Fix**: Add `Premium(6)` to `ButtonStyle` and `sku_id` / `id` to `Button`.

---

#### REST-SPEC-034: Select Menus Missing `default_values` Field
- **Severity / Category**: Medium / Missing Field
- **Documentation Reference**: `developers/components/reference.mdx#user-select-user-select-structure`, `developers/components/reference.mdx#user-select-select-default-value-structure`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/Message.kt:248-290`
- **Description**: `UserSelectMenu`, `RoleSelectMenu`, `MentionableSelectMenu`, and `ChannelSelectMenu` lack the `default_values` field (`List<SelectDefaultValue>? = null`). Default values allow developers to pre-populate selections with existing users, roles, or channels.
- **Proposed Fix**: Add `SelectDefaultValue(id: String, type: String)` model and include `default_values: List<SelectDefaultValue>? = null` across auto-populating select menu classes.

---

#### REST-SPEC-035: `Command` Missing `name_localizations` Field
- **Severity / Category**: Medium / Missing Field
- **Documentation Reference**: `developers/interactions/application-commands.mdx#application-command-object-application-command-structure`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/interaction/command/Command.kt:13-29`
- **Description**: `Command` defines `@SerialName("description_localizations") val localizedDescriptions: Map<String, String>? = emptyMap()`, but is completely missing `@SerialName("name_localizations") val localizedNames: Map<String, String>? = null`. Localized names are sent by Discord when `with_localizations=true`.
- **Proposed Fix**: Add `@SerialName("name_localizations") val localizedNames: Map<String, String>? = null` to `Command.kt`.

---

#### REST-SPEC-036: `CommandPermissionsType` Missing `Channel(3)`
- **Severity / Category**: Medium / Missing Enum Value
- **Documentation Reference**: `developers/interactions/application-commands.mdx#application-command-permissions-object-application-command-permission-type`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/interaction/command/Command.kt:54-58`
- **Description**: `CommandPermissionsType` only defines `Role(1)` and `User(2)`. Discord API defines `1 = ROLE`, `2 = USER`, `3 = CHANNEL`. Channel permissions cannot be deserialized or configured.
- **Proposed Fix**: Add `Channel(3)` to `CommandPermissionsType`.

---

#### REST-SPEC-037: `CommandType` Missing `PRIMARY_ENTRY_POINT(4)` and `handler` Property
- **Severity / Category**: Medium / Missing Enum Value & Property
- **Documentation Reference**: `developers/interactions/application-commands.mdx#application-command-object-application-command-types`, `developers/interactions/application-commands.mdx#application-command-object-entry-point-command-handler-types`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/interaction/command/CommandType.kt:7-14`, `Command.kt:13-29`, `CreateCommand.kt:12-24`
- **Description**:
  1. `CommandType` only defines `ChatInput(1)`, `User(2)`, `Message(3)`. It is missing `PRIMARY_ENTRY_POINT(4)` (the primary launch command for Embedded Activities).
  2. `Command`, `CreateCommand`, and `PatchCommand` are missing `handler: EntryPointCommandHandlerType? = null` (`1` APP_HANDLER, `2` DISCORD_LAUNCH_ACTIVITY).
- **Proposed Fix**: Add `PRIMARY_ENTRY_POINT` to `CommandType` and `handler` to command models.

---

#### REST-SPEC-038: `CommandOptionType` Missing `Attachment(11)`
- **Severity / Category**: Medium / Missing Enum Value
- **Documentation Reference**: `developers/interactions/application-commands.mdx#application-command-object-application-command-option-type`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/interaction/command/CommandOptionType.kt:7-28`
- **Description**: `CommandOptionType` enum only lists types 1 through 10. Type 11, `Attachment`, is missing, even though `AttachmentOption` is implemented in `CommandOption.kt:50`.
- **Proposed Fix**: Add `@SerialName("11") Attachment` to `CommandOptionType.kt`.

---

#### REST-SPEC-039: `CreateCommand` Mandatory Description Breaks Context Menu Commands
- **Severity / Category**: Critical Bug / API Rejection Error
- **Documentation Reference**: `developers/interactions/application-commands.mdx#application-command-object-application-command-structure`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/interaction/CreateCommand.kt:15`
- **Description**: In `CreateCommand`, `val description: String` is mandatory. However, Discord rejects creation of `USER(2)` and `MESSAGE(3)` context menu commands if `description` is provided or non-empty! Callers attempting to register context menu commands are forced to pass dummy strings or empty strings, causing Discord API 400 Bad Request errors.
- **Proposed Fix**: Make `description` nullable with default null in `CreateCommand`:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/interaction/CreateCommand.kt:
@SerialName("description") val description: String? = null
```

---

#### REST-SPEC-040: `CommandClient` Missing `with_localizations` Query Parameter
- **Severity / Category**: Medium / Missing Query Parameter
- **Documentation Reference**: `developers/interactions/application-commands.mdx#get-global-application-commands-query-string-params`, `developers/interactions/application-commands.mdx#get-guild-application-commands-query-string-params`
- **SDK Reference**: `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/interaction/CommandClient.kt:18, 72`
- **Description**: `getGlobalCommands()` and `getGuildCommands()` do not support the query parameter `with_localizations: Boolean = false`. When false, Discord sends `name_localized`; when true, Discord sends full localization maps `name_localizations` and `description_localizations`.
- **Proposed Fix**: Add `withLocalizations: Boolean = false` to both methods and pass `?with_localizations=$withLocalizations`.

---

#### REST-SPEC-041: `InteractionResponse` Discriminator Corruption & Missing `with_response` Return
- **Severity / Category**: Critical Bug / Discriminator Corruption & Missing Callback Return
- **Documentation Reference**: `developers/interactions/receiving-and-responding#interaction-response-object`, `developers/interactions/receiving-and-responding#create-interaction-response-query-string-params`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/interaction/callback/InteractionResponse.kt:20`, `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/interaction/InteractionClient.kt:21-28`
- **Description**:
  1. `InteractionResponse.kt:20` defines `@JsonClassDiscriminator("typeString")`. This emits an unneeded JSON property `"typeString": "4"` alongside the integer property `"type": 4`. While some Discord endpoints tolerate unknown keys, this deviates from the official schema.
  2. `InteractionClient.createInteractionResponse()` always returns `Unit` (expecting 204 No Content). It does not support `with_response: Boolean = false`. When `with_response=true`, Discord returns HTTP 200 with `InteractionCallbackResponse` (containing the created interaction response message ID and resource).
- **Proposed Fix**: Remove faulty class discriminator in favor of a clean serializer, and add `withResponse` parameter and return type to `createInteractionResponse()`.

---

#### REST-SPEC-042: `Interaction` Base and Subclasses Missing `entitlements`, `channel`, `attachment_size_limit`
- **Severity / Category**: Medium / Missing Fields
- **Documentation Reference**: `developers/interactions/receiving-and-responding#interaction-object-interaction-structure`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/interaction/Interaction.kt:13-21, 35-163`
- **Description**: Base `Interaction` and all concrete subclasses (`InteractionPing`, `ApplicationCommand`, `MessageComponent`, `AutocompletePrompt`, `ModalSubmit`) lack:
  - `entitlements`: `List<Entitlement>` (crucial for Monetization entitlement checking in interaction handlers)
  - `channel`: `PartialChannel?` (the channel the interaction was triggered from)
  - `attachment_size_limit`: `Int?`
- **Proposed Fix**: Add `entitlements`, `channel`, and `attachmentSizeLimit` to `Interaction` and its subclasses.

---

#### REST-SPEC-043: Critical Bug: `MessageComponent.Data` Runtime Type Inversion (`component_type` String vs Int)
- **Severity / Category**: Critical Bug / Runtime Type Inversion
- **Documentation Reference**: `developers/interactions/receiving-and-responding#message-component-data-structure`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/interaction/Interaction.kt:121`
- **Description**: In `MessageComponent.Data`:
  ```kotlin
  @SerialName("component_type") public val type: String
  ```
  Discord API sends `component_type` as an **integer** (e.g. `2` for Button, `3` for String Select). Because Diskord expects a `String`, parsing any component interaction payload received from Gateway or Webhook fails with `SerializationException: Expected string, found number`!
- **Proposed Fix**: Change type to `Int`:
```kotlin
// In diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/interaction/Interaction.kt:121:
@SerialName("component_type") public val type: Int
```

---

### Category 8: Emojis & Stickers

#### REST-SPEC-044: `Sticker` Removed `asset` Field Crash, Missing `GIF(4)`, Missing `getStickerPack`
- **Severity / Category**: Critical Bug / Deserialization Risk & Missing Enum Value
- **Documentation Reference**: `developers/resources/sticker.mdx#sticker-object-sticker-structure`, `developers/resources/sticker.mdx#sticker-object-sticker-format-types`, `developers/resources/sticker.mdx#get-sticker-pack`
- **SDK Reference**: `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/common/Sticker.kt:28, 47-52`, `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/global/GlobalClient.kt:168`
- **Description**:
  1. `Sticker.kt:28` requires `@SerialName("asset") val hash: String`. The `asset` field was removed from the official Discord Sticker specification. If absent in payloads, deserialization fails unless defaulted.
  2. `StickerFormat` is missing `GIF(4)`.
  3. `GlobalClient` provides `getStickerPacks()` (`GET /sticker-packs`) but is missing `getStickerPack(packId: String): StickerPack` (`GET /sticker-packs/{pack.id}`).
- **Proposed Fix**: Default `hash: String = ""` or make nullable, add `GIF(4)` to `StickerFormat`, and implement `getStickerPack(packId: String)` in `GlobalClient`.

---

### Category 9: Application Identity Profiles

#### REST-SPEC-045: Missing Application Identity Profile Resource and Endpoints (5 Endpoints)
- **Severity / Category**: High / Missing Resource
- **Documentation Reference**: `developers/resources/application-identity-profile.mdx`
- **SDK Reference**: Missing from `diskord-rest` and `diskord-models` (specifically missing `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/application/ApplicationIdentityProfileClient.kt` and `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/application/ApplicationIdentityProfile.kt`)
- **Description**: Discord API provides the Application Identity Profile resource (`developers/resources/application-identity-profile.mdx`) to associate game statistics and external account identities with Discord users, powering Game Stats Widgets on user profiles. The Diskord SDK currently has **0 client methods and 0 data models** representing this resource.

  All 5 documented REST endpoints are missing from the SDK:
  1. `PATCH /applications/{application_id}/users/{user_id}/identities/{provider_issued_user_id}/profile` (Modify User Application Profile): Updates or creates (with provider type `NONE`) profile data on the matching identity record. Requires bot token and user authorization with `application_identities.write` OAuth2 scope. Returns `201 Created` on first write and `204 No Content` on subsequent updates. Path parameters: `application_id` (snowflake), `user_id` (snowflake), `provider_issued_user_id` (string). Request JSON body: optional `username` (string, max 1024 characters), optional `data` (profile data object, fully replaced on each PATCH, max 10 KB serialized limit).
  2. `GET /applications/{application_id}/users/{user_id}/identities/{provider_issued_user_id}/profile` (Get User Application Profile): Retrieves the stored Application Identity Profile for the specified user and application identity. Returns the `Application Identity Profile` object (`username`, `metadata`, `data`).
  3. `GET /users/{user_id}/application-identities/{application_id}` (Get User Application Identity): Discovers all external account identities (`provider_type`, `provider_issued_user_id`, optional `provider_id`) associated with a given Discord user for the application. Returns `{"identities": [Application Identity]}`.
  4. `GET /applications/{application_id}/application-identities/{provider_type}/{provider_issued_user_id}` (Get Application Identity by External ID): Resolves Discord user identity from external account credentials. Accepts optional query parameter `provider_id` to disambiguate. Returns `{"identities": [Application Identity]}`.
  5. `POST /users/{user_id}/application-identities/{application_id}/{provider_type}/{provider_issued_user_id}/delete` (Delete User Application Identity): Deletes a specific application identity record and its associated profile data. Accepts optional JSON parameter `provider_id`. Returns `204 No Content`.

  Missing Data Models:
  - `ApplicationIdentity` (`user_id`: String?, `provider_type`: String, `provider_id`: String?, `provider_issued_user_id`: String)
  - `ApplicationIdentitiesResponse` (`identities`: List<ApplicationIdentity>)
  - `ApplicationIdentityProfile` (`username`: String?, `metadata`: JsonElement?, `data`: ProfileData?)
  - `ProfileData` (`primary`: PrimaryProfileData?, `dynamic`: List<DynamicField>?)
  - `PrimaryProfileData` (18 standard game stats fields: `season`, `rank_name`, `rank_image`, `highest_rank`, `highest_rank_image`, `featured_played_character`, `featured_played_character_image`, `playtime_hours`, `total_wins`, `current_period_wins`, `total_games`, `current_period_games`, `total_kills`, `current_period_kills`, `total_assists`, `current_period_assists`, `total_deaths`, `current_period_deaths`)
  - `ProfileMedia` (`url`: String)
  - `DynamicField` (types: 1 = String, 2 = Number, 3 = Media; with `name`: String, max 30 fields, 100 character name limit)
  - `ModifyApplicationIdentityProfile` (`username`: String? = null, `data`: ProfileData? = null)
  - `DeleteApplicationIdentityRequest` (`provider_id`: String? = null)
- **Proposed Fix**:
  1. Add data models in `diskord-models/src/commonMain/kotlin/com/jessecorbett/diskord/api/application/ApplicationIdentityProfile.kt`:
```kotlin
package com.jessecorbett.diskord.api.application

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
public data class ApplicationIdentity(
    @SerialName("user_id") val userId: String? = null,
    @SerialName("provider_type") val providerType: String,
    @SerialName("provider_id") val providerId: String? = null,
    @SerialName("provider_issued_user_id") val providerIssuedUserId: String
)

public typealias ApplicationUserIdentity = ApplicationIdentity

@Serializable
public data class ApplicationIdentitiesResponse(
    @SerialName("identities") val identities: List<ApplicationIdentity> = emptyList()
)

@Serializable
public data class ApplicationIdentityProfile(
    @SerialName("username") val username: String? = null,
    @SerialName("metadata") val metadata: JsonElement? = null,
    @SerialName("data") val data: ProfileData? = null
)

@Serializable
public data class ProfileData(
    @SerialName("primary") val primary: PrimaryProfileData? = null,
    @SerialName("dynamic") val dynamic: List<DynamicField>? = null
)

@Serializable
public data class PrimaryProfileData(
    @SerialName("season") val season: String? = null,
    @SerialName("rank_name") val rankName: String? = null,
    @SerialName("rank_image") val rankImage: ProfileMedia? = null,
    @SerialName("highest_rank") val highestRank: String? = null,
    @SerialName("highest_rank_image") val highestRankImage: ProfileMedia? = null,
    @SerialName("featured_played_character") val featuredPlayedCharacter: String? = null,
    @SerialName("featured_played_character_image") val featuredPlayedCharacterImage: ProfileMedia? = null,
    @SerialName("playtime_hours") val playtimeHours: Double? = null,
    @SerialName("total_wins") val totalWins: Int? = null,
    @SerialName("current_period_wins") val currentPeriodWins: Int? = null,
    @SerialName("total_games") val totalGames: Int? = null,
    @SerialName("current_period_games") val currentPeriodGames: Int? = null,
    @SerialName("total_kills") val totalKills: Int? = null,
    @SerialName("current_period_kills") val currentPeriodKills: Int? = null,
    @SerialName("total_assists") val totalAssists: Int? = null,
    @SerialName("current_period_assists") val currentPeriodAssists: Int? = null,
    @SerialName("total_deaths") val totalDeaths: Int? = null,
    @SerialName("current_period_deaths") val currentPeriodDeaths: Int? = null
)

@Serializable
public data class ProfileMedia(
    @SerialName("url") val url: String
)

@Serializable
public data class DynamicField(
    @SerialName("type") val type: Int, // 1 = String, 2 = Number, 3 = Media
    @SerialName("name") val name: String,
    @SerialName("value") val value: JsonElement
)

@Serializable
public data class ModifyApplicationIdentityProfile(
    @SerialName("username") val username: String? = null,
    @SerialName("data") val data: ProfileData? = null
)

@Serializable
public data class DeleteApplicationIdentityRequest(
    @SerialName("provider_id") val providerId: String? = null
)
```

  2. Create `ApplicationIdentityProfileClient` in `diskord-rest/src/commonMain/kotlin/com/jessecorbett/diskord/api/application/ApplicationIdentityProfileClient.kt`:
```kotlin
package com.jessecorbett.diskord.api.application

import com.jessecorbett.diskord.api.internal.RestClient
import io.ktor.client.call.body
import io.ktor.client.request.setBody

public class ApplicationIdentityProfileClient(
    private val applicationId: String,
    private val client: RestClient
) {
    public suspend fun modifyProfile(
        userId: String,
        providerIssuedUserId: String,
        request: ModifyApplicationIdentityProfile
    ) {
        client.PATCH("/applications/$applicationId/users/$userId/identities/$providerIssuedUserId/profile") {
            setBody(request)
        }.body<Unit>()
    }

    public suspend fun getProfile(
        userId: String,
        providerIssuedUserId: String
    ): ApplicationIdentityProfile {
        return client.GET("/applications/$applicationId/users/$userId/identities/$providerIssuedUserId/profile").body()
    }

    public suspend fun getUserIdentities(userId: String): List<ApplicationIdentity> {
        val response: ApplicationIdentitiesResponse = client.GET("/users/$userId/application-identities/$applicationId").body()
        return response.identities
    }

    public suspend fun getIdentityByExternalId(
        providerType: String,
        providerIssuedUserId: String,
        providerId: String? = null
    ): List<ApplicationIdentity> {
        val query = if (providerId != null) "?provider_id=$providerId" else ""
        val response: ApplicationIdentitiesResponse = client.GET("/applications/$applicationId/application-identities/$providerType/$providerIssuedUserId$query").body()
        return response.identities
    }

    public suspend fun deleteIdentity(
        userId: String,
        providerType: String,
        providerIssuedUserId: String,
        providerId: String? = null
    ) {
        client.POST("/users/$userId/application-identities/$applicationId/$providerType/$providerIssuedUserId/delete") {
            if (providerId != null) {
                setBody(DeleteApplicationIdentityRequest(providerId))
            }
        }.body<Unit>()
    }
}
```

---

## 6. Comprehensive Resource-by-Resource Master Catalog Table

The following master catalog consolidates all 127 verified discrepancies across all modules, providing a unified index for tracking, triage, and verification.

| Discrepancy ID | Domain / Resource | Severity | Category | Summary Description | Target SDK File |
|---|---|---|---|---|---|
| `GW-001` | Gateway Protocol | High | Missing Opcode | Missing Opcode 31 (`REQUEST_SOUNDBOARD_SOUNDS`) | `GatewayMessage.kt` |
| `GW-002` | Gateway Protocol | High | Missing Opcode | Missing Opcode 43 (`REQUEST_CHANNEL_INFO`) | `GatewayMessage.kt` |
| `GW-003` | Gateway Protocol | Low | Docs Mismatch | KDoc inaccuracies for Opcode 1 and Opcode 4 | `GatewayMessage.kt` |
| `GW-004` | Gateway Lifecycle | **Critical** | Reconnection Loop | Infinite reconnect loop on fatal close codes (4004, 4014, etc.) | `SocketManager.kt` |
| `GW-005` | Gateway Lifecycle | Medium | Missing Metadata | Missing `isReconnectable` property on `WebSocketCloseCode` | `WebSocketCloseCode.kt` |
| `GW-006` | Gateway Intents | **Critical** | Privileged Intent | Missing privileged `MESSAGE_CONTENT` intent (`1 << 15`) | `GatewayIntent.kt` |
| `GW-007` | Gateway Intents | High | Missing Intent | Missing `GUILD_SCHEDULED_EVENTS` intent (`1 << 16`) | `GatewayIntent.kt` |
| `GW-008` | Gateway Intents | High | Missing Intent | Missing `AUTO_MODERATION_CONFIGURATION` intent (`1 << 20`) | `GatewayIntent.kt` |
| `GW-009` | Gateway Intents | High | Missing Intent | Missing `AUTO_MODERATION_EXECUTION` intent (`1 << 21`) | `GatewayIntent.kt` |
| `GW-010` | Gateway Intents | High | Missing Intent | Missing `GUILD_MESSAGE_POLLS` intent (`1 << 24`) | `GatewayIntent.kt` |
| `GW-011` | Gateway Intents | High | Missing Intent | Missing `DIRECT_MESSAGE_POLLS` intent (`1 << 25`) | `GatewayIntent.kt` |
| `GW-012` | Gateway Intents | Medium | Naming Mismatch | Outdated intent name `GUILD_BANS` vs canonical `GUILD_MODERATION` | `GatewayIntent.kt` |
| `GW-013` | Gateway Intents | Medium | Naming Mismatch | Outdated intent name `GUILD_EMOJI_AND_STICKERS` vs `GUILD_EXPRESSIONS` | `GatewayIntent.kt` |
| `GW-014` | Gateway Bot Framework | High | Intent Logic Bug | `GatewayIntentsComputer` adds `GUILD_MESSAGES` instead of `GUILD_MEMBERS` | `GatewayIntentsComputer.kt` |
| `GW-015` | Gateway Intents | Medium | Dead Operator | `GatewayIntents.plus` and `minus` operators return Unit (no-op) | `GatewayIntent.kt` |
| `GW-016` | Gateway Intents | Medium | Crash Bug | `GatewayIntents.of` crashes on empty collections | `GatewayIntent.kt` |
| `GW-017` | Gateway Send Commands | **Critical** | Protocol Bug | `UpdateVoiceState` non-nullable channelId prevents disconnect, has bad limit | `UpdateVoiceState.kt` |
| `GW-018` | Gateway Events | **Critical** | Deserialization Crash | `VoiceServerUpdate` non-nullable `endpoint` crashes on voice failovers | `VoiceServerUpdate.kt` |
| `GW-019` | Gateway Lifecycle | High | Missing Field | `Ready` event missing `resume_gateway_url` and `application` | `Ready.kt` |
| `GW-020` | Gateway Send Commands | Medium | Deprecated Syntax | `Identify` uses deprecated `$` property prefix, nullable intents | `Identify.kt` |
| `GW-021` | Gateway Send Commands | Medium | Missing Parameter | `RequestGuildMembers` missing `user_ids` field | `RequestGuildMembers.kt` |
| `GW-022` | Gateway Send Commands | High | Missing Command | Missing command models for Opcode 31 and Opcode 43 | `commands/` |
| `GW-023` | Gateway Presence | Medium | Missing Enum & Typo | `ActivityType` missing `WATCHING(3)` and descriptor typo | `UserStatusActivity.kt` |
| `GW-024` | Gateway Presence | Medium | Type Mismatch | `UserStatusActivity.createdAt` typed as String instead of Long | `UserStatusActivity.kt` |
| `GW-025` | Gateway Presence | Low | Missing Field | `ClientStatus` missing `vr` session platform | `PresenceUpdate.kt` |
| `GW-026` | Gateway EventDispatcher | **Critical** | Event Routing Bug | `onGuildRoleCreate` mistakenly wired to `GUILD_BAN_REMOVE` | `EventDispatcher.kt` |
| `GW-027` | Gateway EventDispatcher | **Critical** | Deserialization Crash | `onMessageUpdate` wired to `Message` instead of `MessageUpdate` | `EventDispatcher.kt` |
| `GW-028` | Gateway EventDispatcher | High | Missing Hooks | Missing EventDispatcher listener hooks for Integration events | `EventDispatcher.kt` |
| `GW-029` | Gateway Dispatch Events | High | Missing Events | 32 modern Gateway dispatch events missing from `DiscordEvent` | `DiscordEvent.kt` |
| `GW-030` | Gateway Events | **Critical** | Connection Crash | `CreatedGuildSerializer` crashes on missing optional `unavailable` key | `CreatedGuild.kt` |
| `GW-031` | Gateway Events | Medium | Missing Fields | `AvailableGuildExtras` missing scheduled events and soundboard sounds | `CreatedGuild.kt` |
| `GW-032` | Gateway Events | Medium | Missing Fields | `GuildMemberAdd` missing 8 modern guild member fields | `GuildMemberAdd.kt` |
| `GW-033` | Gateway Events | High | Deserialization Crash | `GuildMemberUpdate` non-nullable `joined_at` and missing modern fields | `GuildMemberUpdate.kt` |
| `GW-034` | Gateway Events | Medium | Missing Fields | `GuildMembersChunk` missing `presences` and `nonce` | `GuildMembersChunk.kt` |
| `GW-035` | Gateway Events | Low | Property Typo | `GuildStickersUpdate` property misnamed `emojis` instead of `stickers` | `GuildStickersUpdate.kt` |
| `GW-036` | Gateway Events | Medium | Key Typo | `GuildInviteCreate` misnamed `target_user_type` instead of `target_type` | `GuildInviteCreate.kt` |
| `GW-037` | Gateway Events | Medium | Missing Fields | Message reaction events missing super-reaction (`burst`) fields | `MessageReaction.kt` |
| `GW-038` | Gateway Events | High | Deserialization Crash | `TypingStart.timestamp` typed as String instead of Long seconds | `TypingStart.kt` |
| `GW-039` | Gateway Events | High | Handshake Crash | `Hello` event requires undocumented non-optional `_trace` | `Hello.kt` |
| `GW-040` | Gateway Events | High | Handshake Crash | `Resumed` crashes on null `d` payload and non-optional `_trace` | `Resumed.kt` |
| `GW-041` | Gateway Protocol | **Critical** | Protocol Inversion | Server heartbeat ping answered with invalid client Opcode 11 | `GatewaySession.kt` |
| `GW-042` | Gateway Protocol | **Critical** | Connection Death | Initial heartbeat suppressed when sequenceNumber is null | `GatewaySession.kt` |
| `GW-043` | Gateway Protocol | Medium | Spec Non-compliance | Missing heartbeat jitter on initial connection | `GatewaySession.kt` |
| `GW-044` | Gateway Protocol | High | Zombie Sockets | Missing heartbeat ACK timeout detection for hung sockets | `GatewaySession.kt` |
| `GW-045` | Gateway Protocol | High | Deprecated Version | Gateway URL pinned to deprecated `v=9` instead of `v=10` | `SocketManager.kt` |
| `GW-046` | Gateway Protocol | High | Architecture Bug | Reconnect ignores `resume_gateway_url` sent in `Ready` | `GatewaySession.kt` |
| `GW-047` | Gateway Protocol | High | Session Wiped | Invalid session resumability flag ignored; valid sessions wiped | `GatewaySession.kt` |
| `GW-048` | Gateway Protocol | Medium | Missing Feature | Binary WebSocket frames unhandled (`TODO`) | `SocketManager.kt` |
| `REST-CORE-001` | Channel REST | High | HTTP Verb Inversion | `unpinMessage` uses PUT instead of DELETE | `ChannelClient.kt` |
| `REST-CORE-002` | Channel REST | High | Dropped Payload | `editPermissions` drops `overwrite` body payload | `ChannelClient.kt` |
| `REST-CORE-003` | Channel REST | High | Route Discrepancy | `getActiveThreads` queries nonexistent channel route instead of guild | `ChannelClient.kt` |
| `REST-CORE-004` | Channel Models | **Critical** | Deserialization Crash | Missing `GuildMediaChannel` (type 16) polymorphic serializer | `Channel.kt` |
| `REST-CORE-005` | Channel REST | High | Missing Endpoint | Missing forum and media thread creation endpoint | `ChannelClient.kt` |
| `REST-CORE-006` | Channel Models | Medium | Missing Fields | `ThreadMetadata` missing `invitable` and `create_timestamp` | `Channel.kt` |
| `REST-CORE-007` | Channel Models | Medium | Missing Models | `GuildForum` missing tags, default reactions, and layout settings | `Channel.kt` |
| `REST-CORE-008` | Channel REST | Medium | Outdated Endpoint | Missing modern pins endpoint (`GET /channels/{id}/messages/pins`) | `ChannelClient.kt` |
| `REST-CORE-009` | Message REST | Medium | Missing Fields | `Reaction` missing burst fields; `getMessageReactions` missing params | `Reaction.kt` |
| `REST-CORE-010` | Message Models | Medium | Missing Fields | `Message` missing forward snapshots, mention channels; missing type 44 | `Message.kt` |
| `REST-CORE-011` | Message Models | Low | Missing Fields | `MessageReference` missing `type` and `fail_if_not_exists` | `Message.kt` |
| `REST-CORE-012` | Message REST | Medium | Feature Gap | `editMessage` lacks multipart files attachment support | `ChannelClient.kt` |
| `REST-CORE-013` | Poll REST | Medium | Dead Code | `deleteVote` implements bot-unsupported vote deletion endpoint | `ChannelClient.kt` |
| `REST-CORE-014` | Message Models | Low | Model Confusion | `CreateMessage.attachments` uses response model instead of request | `CreateMessage.kt` |
| `REST-CORE-015` | Guild REST | Low | Docs Resolution | `updateOnboarding` verified compliant with PUT; model name alias | `GuildClient.kt` |
| `REST-CORE-016` | Guild REST | High | SerialName Typo | `CreateChannel` overwrites typo (`permissions_overwrites`) | `CreateChannel.kt` |
| `REST-CORE-017` | Guild REST | Medium | Missing Fields | `CreateChannel` missing RTC region, video mode, forum tags | `CreateChannel.kt` |
| `REST-CORE-018` | Guild REST | Medium | Discarded Response | `updateMember` discards updated `GuildMember` response body | `GuildClient.kt` |
| `REST-CORE-019` | Guild REST | Medium | Missing Endpoint | Missing incident actions endpoint and `IncidentsData` model | `GuildClient.kt` |
| `REST-CORE-020` | Guild REST | Medium | Missing Endpoint | Missing search guild messages endpoint (`GET .../messages/search`) | `GuildClient.kt` |
| `REST-CORE-021` | Guild REST | Medium | Missing Endpoint | Missing get role and get role member counts endpoints | `GuildClient.kt` |
| `REST-CORE-022` | Guild REST | **Critical** | Inverted Contract | `prune` semantics inverted and query params sent instead of body | `GuildClient.kt` |
| `REST-CORE-023` | Guild Models | Low | Missing Structure | Role models missing modern `colors` structure | `Role.kt` |
| `REST-CORE-024` | Guild Models | Medium | Missing Fields | `Guild` and `PatchGuild` missing modern guild settings fields | `Guild.kt` |
| `REST-CORE-025` | Guild Models | High | Non-nullable ID | Onboarding prompt/option IDs non-nullable, preventing creation | `GuildOnboarding.kt` |
| `REST-CORE-026` | Template Models | High | SerialName Typo | Template model typo (`id_dirty` vs `is_dirty`) and non-nullable | `Template.kt` |
| `REST-CORE-027` | Template REST | High | Decommissioned | `createGuild` omits required body; bot guild creation decommissioned | `TemplateClient.kt` |
| `REST-CORE-028` | Event Models | Medium | Missing Model | `GuildScheduledEvent` models lack `recurrence_rule` support | `GuildScheduledEvent.kt` |
| `REST-CORE-029` | Audit Log Models | High | Missing Fields | `AuditLog` missing commands, automod rules, scheduled events | `AuditLog.kt` |
| `REST-CORE-030` | Audit Log Models | Medium | Missing Enum | `AuditLogActionType` missing quarantine and home settings actions | `AuditLog.kt` |
| `REST-CORE-031` | Audit Log Models | **Critical** | Deserialization Crash | Missing sealed subclasses for action types 144–146, 150–151, 190–191 | `AuditLogEntry.kt` |
| `REST-CORE-032` | Audit Log Models | High | Nullability Crash | `AuditLogEntry.userId` non-null crashes when system actions have null user | `AuditLogEntry.kt` |
| `REST-CORE-033` | Audit Log REST | Low | Incomplete Query | `GuildClient.getAuditLog` missing `after` query parameter | `GuildClient.kt` |
| `REST-CORE-034` | Audit Log Models | High | Deserialization Risk | `AuditLogChange` polymorphic serializer lacks unknown key fallback | `AuditLogChange.kt` |
| `REST-SPEC-001` | User REST | High | Missing Client | Missing `UserClient` and application role connection endpoints | `UserClient.kt` |
| `REST-SPEC-002` | User Models | Medium | Nullability Bug | `ModifyUser.username` non-nullable and missing `banner` | `ModifyUser.kt` |
| `REST-SPEC-003` | User Models | Medium | Missing Fields | `UserConnection` missing verified, friend_sync, visibility | `UserConnection.kt` |
| `REST-SPEC-004` | User Models | Medium | Missing Models | `User` missing `primary_guild` and `collectibles` | `User.kt` |
| `REST-SPEC-005` | User Models | Low | Missing Bitmask | `UserFlag` missing certified moderator and http interactions flags | `UserFlag.kt` |
| `REST-SPEC-006` | Application REST | High | Missing Client | Missing `ApplicationClient` and application management endpoints | `ApplicationClient.kt` |
| `REST-SPEC-007` | Application REST | High | Missing Endpoint | Missing get application activity instance endpoint and model | `ApplicationClient.kt` |
| `REST-SPEC-008` | Application REST | High | Missing Endpoint | Missing role connection metadata endpoints and models | `ApplicationClient.kt` |
| `REST-SPEC-009` | Emoji REST | High | Missing Endpoints | Missing application custom emojis CRUD endpoints (5 endpoints) | `ApplicationClient.kt` |
| `REST-SPEC-010` | Soundboard REST | High | Missing Client | Missing `SoundboardClient` and soundboard endpoints (7 endpoints) | `SoundboardClient.kt` |
| `REST-SPEC-011` | Monetization REST | High | Missing Client | Missing `SubscriptionClient` and subscription endpoints | `SubscriptionClient.kt` |
| `REST-SPEC-012` | Lobby REST | High | Missing Client | Missing `LobbyClient` and lobby matchmaking endpoints (15+ endpoints) | `LobbyClient.kt` |
| `REST-SPEC-013` | Poll REST | Medium | Invalid Endpoint | Poll vote deletion endpoint unsupported for bot applications | `ChannelClient.kt` |
| `REST-SPEC-014` | Voice REST | High | Missing Endpoints | Missing voice state REST endpoints in `GuildClient` (4 endpoints) | `GuildClient.kt` |
| `REST-SPEC-015` | Voice Models | Medium | Missing Field | `VoiceState` missing `request_to_speak_timestamp` | `VoiceState.kt` |
| `REST-SPEC-016` | OAuth2 REST | High | Missing Endpoints | Missing OAuth2 bot application and current auth endpoints | `GlobalClient.kt` |
| `REST-SPEC-017` | Webhook Models | **Critical** | Ordinal Mismatch | `WebhookType` enum codes off-by-one; type 3 missing | `Webhook.kt` |
| `REST-SPEC-018` | Webhook Models | High | Deserialization Crash | `Webhook.channelId` non-nullable crashes on application webhooks | `Webhook.kt` |
| `REST-SPEC-019` | Webhook REST | Medium | Missing Query Param | `WebhookClient.execute` missing `with_components` parameter | `WebhookClient.kt` |
| `REST-SPEC-020` | Webhook REST | Medium | Missing Endpoints | Missing GitHub and Slack compatible webhook execution routes | `WebhookClient.kt` |
| `REST-SPEC-021` | Webhook Models | Medium | Missing Fields | `CreateWebhookMessage` missing thread name, tags, poll, flags mismatch | `CreateWebhookMessage.kt` |
| `REST-SPEC-022` | Webhook REST | Medium | Missing Fields | `PatchWebhookMessage` missing flags, polls, with_components | `PatchWebhookMessage.kt` |
| `REST-SPEC-023` | Invite Models | **Critical** | SerialName Typo | `CreateInvite` typos (`target_user` & `target_user_type`) | `CreateInvite.kt` |
| `REST-SPEC-024` | Invite Models | Medium | SerialName Mismatch | `Invite` model serial name mismatch and missing fields | `Invite.kt` |
| `REST-SPEC-025` | Invite REST | High | Missing Endpoints | Missing targeted invite management endpoints (5 endpoints) | `InviteClient.kt` |
| `REST-SPEC-026` | Stage Models | Low | Deprecation Notice | `StagePrivacyLevel.PUBLIC` and `discoverable_disabled` deprecated | `StageInstance.kt` |
| `REST-SPEC-027` | AutoMod Models | Medium | Missing Enum | `AutoModerationEventType` missing `MEMBER_UPDATE(2)` | `AutoModerationRule.kt` |
| `REST-SPEC-028` | AutoMod Models | **Critical** | Deserialization Crash | `AutoModerationRule.triggerMetadata` non-null crashes on SPAM rules | `AutoModerationRule.kt` |
| `REST-SPEC-029` | Monetization REST | High | Missing Endpoint | `EntitlementClient` missing `getEntitlement` and `exclude_deleted` | `EntitlementClient.kt` |
| `REST-SPEC-030` | Monetization Models | Medium | Missing Field | `Entitlement` missing `subscription_id` field | `Entitlement.kt` |
| `REST-SPEC-031` | Monetization Models | Medium | Missing Bitmask | `Sku` missing typed `SkuFlags` constants and modern fields | `Entitlement.kt` |
| `REST-SPEC-032` | Components Models | **Critical** | Fatal Crash | Component serializer throws fatal `error` on types 9–23 | `MessageComponentSerializer.kt` |
| `REST-SPEC-033` | Components Models | Medium | Missing Enum & Field | `ButtonStyle` missing `Premium(6)` and button `sku_id` field | `Message.kt` |
| `REST-SPEC-034` | Components Models | Medium | Missing Field | Select menus missing `default_values` field | `Message.kt` |
| `REST-SPEC-035` | Command Models | Medium | Missing Field | `Command` missing `name_localizations` field | `Command.kt` |
| `REST-SPEC-036` | Command Models | Medium | Missing Enum | `CommandPermissionsType` missing `Channel(3)` | `Command.kt` |
| `REST-SPEC-037` | Command Models | Medium | Missing Enum & Field | `CommandType` missing `PRIMARY_ENTRY_POINT(4)` and `handler` | `CommandType.kt` |
| `REST-SPEC-038` | Command Models | Medium | Missing Enum | `CommandOptionType` missing `Attachment(11)` | `CommandOptionType.kt` |
| `REST-SPEC-039` | Command Models | **Critical** | Validation Failure | Mandatory `description` breaks context menu commands (User/Message) | `CreateCommand.kt` |
| `REST-SPEC-040` | Command REST | Medium | Missing Query Param | `CommandClient` missing `with_localizations` query parameter | `CommandClient.kt` |
| `REST-SPEC-041` | Interaction REST | **Critical** | Schema Corruption | InteractionResponse class discriminator corruption & missing callback | `InteractionResponse.kt` |
| `REST-SPEC-042` | Interaction Models | Medium | Missing Fields | Interaction models missing `entitlements`, `channel`, attachment limit | `Interaction.kt` |
| `REST-SPEC-043` | Interaction Models | **Critical** | Type Inversion | `MessageComponent.Data.type` String instead of Int crashes parser | `Interaction.kt` |
| `REST-SPEC-044` | Sticker Models | **Critical** | Deserialization Risk | Removed `asset` field crashes, missing GIF format, missing pack route | `Sticker.kt` |
| `REST-SPEC-045` | Application Identity | High | Missing Resource | Missing Application Identity Profile Resource & 5 endpoints | Missing from `diskord-rest` / `diskord-models` |

---

## 7. Prioritized Remediation Roadmap

The 127 cataloged discrepancies have been organized into four disciplined execution waves to maximize stability and prevent regressions.

```
+--------------------------------------------------------------------------------+
| WAVE 1: Critical Runtime Crashes & Fatal Protocol Bugs (P0 - Immediate)        |
| - Infinite reconnection loops on fatal close codes                             |
| - Deserialization crashes (polymorphic serializers, non-null fields)          |
| - Fatal event routing inversions & protocol inversions                         |
+---------------------------------------+----------------------------------------+
                                        |
                                        v
+--------------------------------------------------------------------------------+
| WAVE 2: HTTP Verb / Request Body Inversions & Broken Operations (P1)           |
| - HTTP method mismatches (PUT vs DELETE on unpinning)                          |
| - Dropped request bodies (channel permission overwrites)                       |
| - Inverted semantics & query parameter serialization errors (guild prune)     |
+---------------------------------------+----------------------------------------+
                                        |
                                        v
+--------------------------------------------------------------------------------+
| WAVE 3: Missing Clients, Endpoints & Gateway Dispatch Events (P2)              |
| - 6 missing client classes (UserClient, ApplicationClient, SoundboardClient...) |
| - 32 missing Gateway dispatch events & EventDispatcher listener hooks          |
| - 25+ missing REST endpoints across core and specialized resources             |
+---------------------------------------+----------------------------------------+
                                        |
                                        v
+--------------------------------------------------------------------------------+
| WAVE 4: Model Completeness, Modern Features & Hardening (P3)                   |
| - Missing optional fields on core models (Message, User, Guild, Interaction)   |
| - Modern UI components (types 9-23) and unknown component fallback             |
| - Bitmask constants, localizations, and audit log change fallbacks             |
+--------------------------------------------------------------------------------+
```

### Wave 1: Critical Runtime Crashes & Fatal Protocol Bugs (P0 - Immediate)
*Objective: Eliminate all fatal runtime exceptions, unhandled disconnections, and Cloudflare/Discord IP rate limit bans.*

1. **Gateway Socket Loop Fix**: Update `SocketManager.kt` to inspect `WebSocketCloseCode.isReconnectable` and immediately break the reconnection loop on codes 4004, 4010, 4011, 4012, 4013, 4014 (`GW-004`, `GW-005`).
2. **Gateway Protocol Inversion**: Fix `GatewaySession.kt` to respond to Opcode 1 (`HEARTBEAT`) with Opcode 1 (`HEARTBEAT`) instead of invalid Opcode 11 (`HEARTBEAT_ACK`) (`GW-041`), and ensure heartbeats fire when `sequenceNumber` is null (`GW-042`).
3. **Event Dispatcher Cross-Wiring**: Re-wire `EventDispatcher.onGuildRoleCreate` to `DiscordEvent.GUILD_ROLE_CREATE` instead of `GUILD_BAN_REMOVE` (`GW-026`).
4. **Message Update Deserialization**: Wire `EventDispatcher.onMessageUpdate` to `MessageUpdate.serializer()` instead of requiring full `Message` payloads (`GW-027`).
5. **Guild Create Crash**: Fix `CreatedGuildSerializer.kt` to safely read `unavailable` via `json["unavailable"]?.jsonPrimitive?.booleanOrNull ?: false` (`GW-030`).
6. **Voice Connection Crashes**: Make `VoiceServerUpdate.endpoint` nullable (`GW-018`) and make `UpdateVoiceState.channelId` nullable while removing the invalid `limit` field (`GW-017`).
7. **Privileged Intent Addition**: Add `MESSAGE_CONTENT(0x00008000, privileged = true)` to `GatewayIntent.kt` (`GW-006`).
8. **Polymorphic Serializer Crashes**:
   - Add `GuildMediaChannel` (type 16) polymorphic subclass to `Channel.kt` (`REST-CORE-004`).
   - Add unknown component fallback and types 9–23 to `MessageComponentSerializer.kt` (`REST-SPEC-032`).
   - Add missing sealed subclasses (144–146, 150–151, 190–191) to `AuditLogEntry.kt` (`REST-CORE-031`).
   - Fix `AuditLogEntry.userId` nullability (`REST-CORE-032`).
   - Fix `AutoModerationRule.triggerMetadata` nullability (`REST-SPEC-028`).
9. **Component Interaction Type Inversion**: Change `MessageComponent.Data.type` from `String` to `Int` (`REST-SPEC-043`).
10. **Webhook Ordinal Alignment**: Correct `WebhookType` enum codes to `INCOMING(1)`, `CHANNEL_FOLLOWER(2)`, `APPLICATION(3)` (`REST-SPEC-017`).

---

### Wave 2: HTTP Verb / Request Body Inversions & Broken Operations (P1)
*Objective: Restore functional correctness to existing REST methods and repair broken API contracts.*

1. **HTTP Method Inversion**: Fix `ChannelClient.unpinMessage` to use HTTP `DELETE` instead of `PUT` (`REST-CORE-001`).
2. **Dropped Request Body**: Fix `ChannelClient.editPermissions` to attach `setBody(overwrite)` to the HTTP PUT request (`REST-CORE-002`).
3. **Guild Pruning Contract**: Refactor `GuildClient.prune` to send parameters in JSON body and correct inverted result semantics (`REST-CORE-022`).
4. **SerialName Typos**:
   - Fix `CreateChannel.overwrites` to `@SerialName("permission_overwrites")` (`REST-CORE-016`).
   - Fix `CreateInvite` to `@SerialName("target_user_id")` and `@SerialName("target_type")` (`REST-SPEC-023`).
   - Fix `Template` to `@SerialName("is_dirty")` (`REST-CORE-026`).
5. **Context Menu Command Registration**: Make `CreateCommand.description` nullable with default null (`REST-SPEC-039`).
6. **Interaction Callback Discriminator**: Remove faulty `@JsonClassDiscriminator("typeString")` from `InteractionResponse.kt` (`REST-SPEC-041`).
7. **Discarded REST Responses**: Update `GuildClient.updateMember` to return updated `GuildMember` (`REST-CORE-018`).
8. **Thread Member Intent Logic**: Fix `GatewayIntentsComputer.onThreadMembersUpdatePrivileged` to request `GUILD_MEMBERS` (`GW-014`).

---

### Wave 3: Missing Clients, Endpoints & Gateway Dispatch Events (P2)
*Objective: Expand SDK coverage to all official Discord API v10 endpoints and modern Gateway dispatch events.*

1. **New Resource Clients**:
   - Create `UserClient` supporting `@me` and application role connection endpoints (`REST-SPEC-001`).
   - Create `ApplicationClient` supporting application configuration and application custom emojis (`REST-SPEC-006`, `REST-SPEC-009`).
   - Create `SoundboardClient` supporting soundboard playback and audio CRUD (`REST-SPEC-010`).
   - Create `SubscriptionClient` supporting app subscriptions (`REST-SPEC-011`).
   - Create `LobbyClient` supporting multiplayer matchmaking lobbies (`REST-SPEC-012`).
   - Create `ApplicationIdentityProfileClient` (or expand `ApplicationClient`) supporting game stats profiles and application identities across 5 endpoints (`REST-SPEC-045`).
2. **Gateway Dispatch Events**:
   - Add 32 modern dispatch events to `DiscordEvent` enum (`GW-029`).
   - Add integration event listener hooks to `EventDispatcher` (`GW-028`).
   - Add opcodes 31 (`REQUEST_SOUNDBOARD_SOUNDS`) and 43 (`REQUEST_CHANNEL_INFO`) with command models (`GW-001`, `GW-002`, `GW-022`).
   - Add modern intents: `GUILD_SCHEDULED_EVENTS`, `AUTO_MODERATION_CONFIGURATION`, `AUTO_MODERATION_EXECUTION`, `GUILD_MESSAGE_POLLS`, `DIRECT_MESSAGE_POLLS` (`GW-007`–`GW-011`).
3. **Core REST Endpoint Additions**:
   - Add `getActiveThreads` to `GuildClient` (`REST-CORE-003`).
   - Add forum/media thread creation to `ChannelClient` (`REST-CORE-005`).
   - Add role lookup, role member counts, search guild messages, and incident actions to `GuildClient` (`REST-CORE-019`–`REST-CORE-021`).
   - Add voice state REST endpoints to `GuildClient` (`REST-SPEC-014`).
   - Add targeted invite management endpoints to `InviteClient` (`REST-SPEC-025`).

---

### Wave 4: Model Completeness, Modern Features & Hardening (P3)
*Objective: Attain 100% data schema parity, deprecate outdated symbols, and harden against future API evolution.*

1. **Model Field Completeness**:
   - Update `Message` with message snapshots, mention channels, call data (`REST-CORE-010`).
   - Update `Guild` and `PatchGuild` with modern guild settings and incidents (`REST-CORE-024`).
   - Update `User` with `primary_guild` and `collectibles` (`REST-SPEC-004`).
   - Update `Interaction` with `entitlements` and `channel` (`REST-SPEC-042`).
   - Update `Webhook` with `source_guild` and `source_channel` (`REST-SPEC-018`).
2. **Component & Button Enhancements**:
   - Add `Premium(6)` to `ButtonStyle` and `sku_id` to `Button` (`REST-SPEC-033`).
   - Add `default_values` to Select Menus (`REST-SPEC-034`).
3. **Gateway Resiliency**:
   - Implement `resume_gateway_url` handling in `GatewaySession` and `SocketManager` (`GW-019`, `GW-046`).
   - Implement heartbeat ACK timeout detection for dead sockets (`GW-044`).
   - Update gateway connection string to `v=10` (`GW-045`).
   - Implement initial connection heartbeat jitter (`GW-043`).
   - Preserve session on resumable Opcode 9 invalid session (`GW-047`).
4. **Defensive Serialization**:
   - Add `UnknownAuditLogChange` fallback serializer (`REST-CORE-034`).
   - Add `UnknownEntry` fallback for audit log entries.
   - Clean up deprecated intent aliases (`GUILD_MODERATION`, `GUILD_EXPRESSIONS`) (`GW-012`, `GW-013`).

---

## 8. Verification & Testability Notes

To ensure high-fidelity implementation of the proposed remediation steps, each category of fixes must be accompanied by dedicated automated test coverage.

### 8.1 Automated Test Suites

1. **Polymorphic Serialization Verification**:
   - Add unit tests asserting deserialization of `Channel` JSON payloads containing `"type": 16` (`GuildMediaChannel`).
   - Add unit tests asserting deserialization of `MessageComponent` payloads containing unknown types (`type: 99`) and all new types (9 through 23), ensuring no `IllegalStateException` or `SerializationException` is thrown.
   - Add unit tests asserting deserialization of `AuditLog` payloads containing new action types (144, 145, 146, 150, 151, 190, 191) and unmapped action keys.
2. **HTTP Verb & Route Verification**:
   - Using Ktor `MockEngine`, assert that `ChannelClient.unpinMessage` issues an HTTP request with `HttpMethod.Delete` targeting `/channels/{id}/pins/{message_id}`.
   - Assert that `ChannelClient.editPermissions` attaches the serialized `Overwrite` body to the HTTP PUT request.
   - Assert that `GuildClient.prune` sends an HTTP POST request with a serialized JSON body containing `days`, `compute_prune_count`, and `include_roles`.
3. **Gateway Socket Lifecycle Simulation**:
   - Mock WebSocket connection closures with close codes 4004 and 4014, asserting that `SocketManager.open()` halts immediately and logs fatal errors without executing subsequent reconnection loops.
   - Mock Opcode 1 (`HEARTBEAT`) received from the gateway and verify that `GatewaySession` transmits Opcode 1 (`HEARTBEAT`) containing the current sequence number, **not** Opcode 11 (`HEARTBEAT_ACK`).
   - Mock `READY` payload containing `resume_gateway_url` and verify that subsequent reconnection attempts target that URL.
4. **Bitmask & Operator Verification**:
   - Assert that `GatewayIntents.plus` and `minus` return new instances with the proper combined bitmask values (`(GatewayIntents(1) + listOf(GatewayIntent.GUILD_MEMBERS)).value == 3`).
   - Assert that `GatewayIntents.of(emptyList())` returns `GatewayIntents(0)` without throwing `UnsupportedOperationException`.

---

## 9. Conclusion

This discrepancy audit establishes the definitive baseline of divergence between the official Discord API v10 specification and the Diskord Kotlin Multiplatform SDK. Addressing these 127 cataloged items across the 4 prioritized remediation waves will elevate Diskord into a production-grade, fully compliant SDK capable of supporting modern Discord bot development.
