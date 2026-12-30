# Unimplemented Discord Features

Diskord covers Discord's REST API v10, Bot Gateway dispatch events, Interactions, and Components V2 across all Kotlin Multiplatform targets (`jvm`, `js`, `wasmJs`, `macosArm64`, `linuxX64`, `linuxArm64`, `mingwX64`, and `wasmWasi` for `diskord-models`).

The items below are intentionally not yet implemented—primarily because they require platform-specific native/crypto libraries, media pipelines, or out-of-scope web/game flows.

---

## Voice Gateway & Audio (DAVE E2EE)
- **Status**: Deferred (not planned for 6.0.0).
- **What is implemented**:
  - Gateway `VOICE_STATE_UPDATE` (OpCode 4) via `GatewaySession.updateVoiceState(...)` and `VOICE_STATE_UPDATE` / `VOICE_SERVER_UPDATE` / `VOICE_CHANNEL_EFFECT_SEND` / `VOICE_CHANNEL_STATUS_UPDATE` / `VOICE_CHANNEL_START_TIME_UPDATE` dispatch events.
  - REST voice regions, stage instances, and soundboard endpoints.
- **What is missing**:
  - Voice WebSocket Gateway (v8) connection, UDP IP discovery, RTP/RTCP framing, Opus audio encoding/decoding, and Discord's mandatory **DAVE (MLS) end-to-end encryption** protocol.
- **Why**: Requires native/FFI bindings for Opus, libsodium/AEAD, and MLS across all KMP targets.

## HTTP Webhook Events & HTTP Interactions Signature Verification
- **Status**: Models implemented; cryptographic request verification not implemented.
- **What is implemented**:
  - All Webhook Event payload models in `com.jessecorbett.diskord.api.webhook.WebhookEvent` (`PING`, `APPLICATION_AUTHORIZED`, `APPLICATION_DEAUTHORIZED`, `ENTITLEMENT_*`, `LOBBY_MESSAGE_*`, `GAME_DIRECT_MESSAGE_*`) and full `Interaction` / `InteractionResponse` models.
- **What is missing**:
  - Built-in Ed25519 request signature verification for the `X-Signature-Ed25519` and `X-Signature-Timestamp` headers required by Discord for HTTP-based Interactions and Webhook Events endpoints.
  - An embedded HTTP server adapter (users bring their own server such as Ktor Server, Spring, etc.).
- **Why**: Verifying Ed25519 across JVM, JS, Wasm, and Native requires either adding a multiplatform cryptography dependency or platform-specific crypto implementations.

## Gateway Transport Compression (`zlib-stream` / `zstd-stream`)
- **Status**: Not implemented.
- **What is implemented**:
  - Uncompressed JSON Gateway transport (`v=10&encoding=json`) with client-side outbound send rate limiting (120 events / 60s per shard).
- **What is missing**:
  - Streaming decompression for `compress=zlib-stream` or `compress=zstd-stream`.
- **Why**: Requires per-platform native/JS/Wasm/JVM zlib or zstd streaming decompression bindings.

## OAuth2 Token Exchange, PKCE, and Revocation Client
- **Status**: Partially implemented (bot/bearer info only).
- **What is implemented**:
  - `ApplicationClient.getCurrentAuthorizationInformation()` (`GET /oauth2/@me`) and `ApplicationClient.getCurrentBotApplicationInformation()` (`GET /oauth2/applications/@me`).
- **What is missing**:
  - Authorization URL builder, `POST /oauth2/token` code exchange & refresh flow, PKCE helpers, and `POST /oauth2/token/revoke`.
- **Why**: Diskord focuses primarily on bot-token applications; OAuth2 web flows are typically handled by web frameworks or dedicated OAuth clients.

## Discord Social SDK & Embedded App SDK (Activities)
- **Status**: Server-side REST/event models implemented; client SDKs out of scope.
- **What is implemented**:
  - Server-side REST endpoints (`LobbyClient`, `ApplicationClient` activity instances and application identity profiles), `PrimaryEntryPoint` command DSL, and `LaunchActivity` interaction response.
- **What is missing**:
  - In-game client RPC/Social SDK and browser Embedded App SDK bindings (separate Discord C++/JS SDKs).
