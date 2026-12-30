# Module diskord

Diskord is a modular Kotlin Multiplatform SDK for the Discord API v10 built on Kotlin Coroutines, `kotlinx.serialization`, and Ktor.

## Architecture & Artifacts

Most users should start with `diskord-bot`, which transitively includes the lower-level modules:

| Module | Purpose |
| :--- | :--- |
| `diskord-models` | Serializable Discord API v10 data models, Components V2, bitfield flags, enums, and gateway/interaction payloads. |
| `diskord-rest` | Rate-limit-aware Ktor HTTP clients covering all Discord REST endpoints. |
| `diskord-gateway` | Resilient WebSocket gateway client emitting a single FIFO-ordered `SharedFlow<GatewayDispatchEvent>`. |
| `diskord-util` | `AutoGateway` sharding manager, `InteractionRegistrar` command synchronization, permissions computation, CDN URLs, and `kotlinx-io` file helpers. |
| `diskord-bot` | High-level bot DSL with lazily-deserialized `SharedFlow` event streams, auto-inferred intents, typed interactions, Components V2 builders, and `RestClients`. |

## Supported Targets

All 5 modules target
- **JVM (Java 25+)**
- **JS (Node.js & Browser)**
- **WasmJS (Node.js & Browser)**
- **macOS (`macosArm64`)**
- **Linux (`linuxX64` & `linuxArm64`)**
- **Windows (`mingwX64`)**

`diskord-models` additionally targets **WasmWasi (`wasmWasi`)**.
