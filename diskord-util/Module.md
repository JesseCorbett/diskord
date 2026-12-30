# Module diskord-util

High-level utilities, sharding management, interaction command synchronization, and model/CDN/permission/file extensions built on `diskord-models`, `diskord-rest`, and `diskord-gateway`.

# Package com.jessecorbett.diskord

`AutoGateway` for automatically discovering shard counts, staggering shard startup according to `session_start_limit.max_concurrency`, and aggregating dispatch events from all shards into a single `SharedFlow<GatewayDispatchEvent>`.

# Package com.jessecorbett.diskord.util

Cross-platform utilities and extensions:
- **Colors & Formatting**: `Colors` palette, RGB/hex helpers, Markdown spoilers/mentions, and Discord relative timestamps (`TimeExtensions`).
- **CDN URLs**: Extension helpers for avatar, icon, banner, emoji, sticker, and splash URLs (`CdnExtensions`).
- **Permissions**: Effective channel permission computation (`computePermissions`) applying `@everyone`, role, and member overwrite precedence.
- **Files**: Multiplatform `kotlinx-io` `Path` and `ByteArray` conversions to `FileData` / Base64 (`FileConversion`, `Bytes`) plus thin JVM `java.io.File` / `java.nio.file.Path` wrappers.
- **Model & Client Extensions**: Ergonomic helpers on `Message`, `User`, `ChannelClient`, and `GlobalClient`.

# Package com.jessecorbett.diskord.util.interaction

`InteractionRegistrar` and fluent multi-scope declaration DSL (`registerInteractions`, `syncGlobalCommands`, `syncGuildCommands`) that diffs declared commands against Discord and only issues `POST`/`PATCH`/`DELETE` when changes are needed.
