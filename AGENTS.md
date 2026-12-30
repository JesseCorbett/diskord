# AGENTS.md — Diskord Developer & Agent Guide

This document provides repository context, conventions, and testing philosophy for agents and contributors working on **Diskord** (a Kotlin Multiplatform Discord API v10 SDK).

---

## Repository Layout & Module Architecture

Modules are strictly layered from low-level models up to the high-level bot DSL:

1. **`diskord-models`**: Pure `@Serializable` data models, bitflags, enums, REST/Gateway/Interaction/Webhook Event payloads, and `FileData`. No HTTP or WebSocket runtime.
2. **`diskord-rest`**: Typed Ktor HTTP clients (`ChannelClient`, `GuildClient`, `InteractionClient`, `WebhookClient`, `ApplicationClient`, etc.) and `RestClient` with per-route/global rate limiting and automatic 429 retry.
3. **`diskord-gateway`**: Ktor WebSocket client (`SocketManager`, `GatewaySession`, `GatewaySendRateLimiter`) emitting a single root `SharedFlow<GatewayDispatchEvent>`.
4. **`diskord-util`**: Higher-level KMP utilities built on `diskord-rest` and `diskord-gateway` — `AutoGateway` (multi-shard management), `InteractionRegistrar` / `CommandComparison`, `CdnExtensions`, `SnowflakeExtensions`, `Permissions` calculator, `ModelExtensions`, `TimeExtensions`, and `kotlinx-io` `FileConversion`.
5. **`diskord-bot`**: High-level bot framework — `bot { }` / `buildBot { }`, lazy `SharedFlow` `BotEvents` with automatic intent inference, `RestClients`, typed `InteractionsBuilder` / `InteractionRouter`, and pure **Components V2** `MessageBuilder` / `ModalBuilder` DSL.
6. **`diskord-integration-tests`**: Opt-in live end-to-end tests against Discord using `diskord-bot` (skipped unless `TEST_BOT_TOKEN`, `TEST_GUILD_ID`, and `TEST_CHANNEL_ID` are set).

---

## Kotlin Multiplatform Targets & Constraints

- **Targets**: `jvm` (Java 25), `js` (Node.js & Browser), `wasmJs` (Node.js & Browser), `macosArm64("mac")`, `linuxX64`, `linuxArm64`, `mingwX64("win")`, plus `wasmWasi` on `diskord-models` only (Ktor lacks `wasmWasi`).
- **Stay pure KMP in `commonMain`**:
  - Do not add JVM-only APIs or non-KMP libraries without explicit approval.
  - Watch out for JS/Wasm regex differences: never use inline flags like `(?im)` in `Regex(...)`; use `setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE)`.
  - Use `kotlinx-io` (`Path`, `Buffer`, `Source`) and `kotlin.time` (`Instant`, `Duration`, `TimeSource.Monotonic`) in `commonMain`.
  - Keep `slf4j-simple` **only** in `diskord-bot`'s `jvmMain` (intentional default logger for bot users); lower-level modules must depend only on `slf4j-api` / `kotlin-logging`.

---

## Discord API & Code Conventions

- **API Version**: Discord API v10 (`https://discord.com/api/v10`, Gateway `v=10&encoding=json`).
- **Reference Docs**: See [UNIMPLEMENTED.md](UNIMPLEMENTED.md) for intentionally deferred features (Voice Gateway / DAVE E2EE, Ed25519 HTTP signature verification, Gateway `zlib`/`zstd` compression, OAuth2 token exchange, Social SDK) and [RELEASE.md](RELEASE.md) for versioning and CI/CD.
- **Components V2 Only in `diskord-bot`**: `MessageBuilder` always sets `IS_COMPONENTS_V2` (`1 shl 15`). Do not re-introduce legacy Components V1 or embed builders in the bot DSL.
- **Serialization Pitfall (`omitNullsJson`)**: REST/Interaction endpoints frequently serialize with `omitNulls = true` (`encodeDefaults = false`). Any required Discord wire field that has a Kotlin default value (such as `type`, `TextInput.style`, `MenuActionItem.style`) **must** be annotated with `@EncodeDefault(EncodeDefault.Mode.ALWAYS)`.
- **Multipart Uploads**: Always read `FileData` via `readBytesReplayable()` in REST clients so HTTP 429 retries replay the full file payload instead of an exhausted `Source`.
- **Gateway Control Frames**: `HEARTBEAT`, `IDENTIFY`, and `RESUME` must never be head-of-line blocked behind rate-limited normal gateway commands.

---

## Testing Philosophy

1. **Given-When-Then (GWT) Happy-Path & Realistic-Input Coverage**:
   - Every high-level API built on top of the low-level clients (`diskord-util`, `diskord-bot`) should have clear Given-When-Then unit tests covering happy paths and realistic user inputs (e.g. optional/default parameters, partial autocomplete strings, concurrent users opening the same modal, paginated responses, multipart uploads).
   - When fixing a bug, always add a regression test that would have failed before the fix.
2. **Fast, Deterministic, Offline Unit Tests**:
   - Use Ktor `MockEngine`, fake `GatewaySocket`, `MutableSharedFlow`, and `kotlin.time.TestTimeSource` — never make real network calls or use long real-time sleeps in unit tests.
   - Keep `commonTest` smoke tests (like `MultiplatformBotSmokeTest`) exercising real initialization paths so JS/Wasm/Native runtime issues (e.g. static initializer or regex errors) are caught automatically.
3. **Verification Commands**:
   - Run `./gradlew check` to compile and test all modules across all configured KMP targets.
   - Run `./gradlew dokkaGeneratePublicationHtml` whenever modifying public API docs or `Module.md` files.
   - Never push to remote repositories or cut release tags unless explicitly asked by the user.
