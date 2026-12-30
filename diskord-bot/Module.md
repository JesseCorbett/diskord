# Module diskord-bot

High-level, idiomatic Kotlin Multiplatform Discord bot framework and DSL.

On JVM, `diskord-bot` is the only Diskord artifact that bundles `org.slf4j:slf4j-simple` (with a sensible default `simplelogger.properties`) so bots log cleanly out of the box without extra setup.

# Package com.jessecorbett.diskord.bot

Bot entry points (`bot`, `buildBot`), lifecycle management (`DiskordBot`, `BotBuilder`), and the shared `RestClients` interface providing access to all 17 REST clients plus Components V2 `ChannelClient.sendMessage` / `sendReply` helpers.

# Package com.jessecorbett.diskord.bot.events

`BotEvents` exposing every Discord Gateway dispatch event as a lazily-deserialized `SharedFlow<T>` (`replay = 0`) with automatic `GatewayIntent` inference, isolated `on(...)` handler helpers, `RestClients`, and `Message` reply/delete convenience extensions.

# Package com.jessecorbett.diskord.bot.interaction

Typed Interactions DSL (`InteractionsBuilder`, `InteractionRouter`, `SlashCommandBuilder`, `CommandGroupBuilder`, `UserCommandBuilder`, `MessageCommandBuilder`), type-safe option delegates with autocomplete (`CommandOptions`), and interaction responder contexts (`SlashCommandContext`, `UserCommandContext`, `MessageCommandContext`, `ComponentContext`, `ModalSubmitContext`, `AutocompleteContext`).

# Package com.jessecorbett.diskord.bot.message

Pure Discord **Components V2** message and modal builders (`MessageBuilder`, `ContainerBuilder`, `SectionBuilder`, `ActionRowBuilder`, `OverflowMenuBuilder`, `MediaGalleryBuilder`, `CollapsibleBuilder`, `ModalBuilder`) with `IS_COMPONENTS_V2` set automatically, multipart `FileData` staging, `Label`-wrapped modal fields, and typed modal field keys.
