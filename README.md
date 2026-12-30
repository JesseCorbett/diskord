# Diskord - A Kotlin Discord SDK
[![Maven Central](https://img.shields.io/maven-central/v/com.jessecorbett/diskord-bot.svg?label=Maven%20Central)](https://search.maven.org/search?q=g:%22com.jessecorbett%22%20AND%20a:%22diskord-bot%22)
[![Discord](https://img.shields.io/discord/424046347428167688.svg?style=flat-square)](https://discord.gg/UPTWsZ5)

A multiplatform Kotlin client for Discord bots with a simple and concise DSL supporting JVM, JS (Node.js & Browser), WasmJS (Node.js & Browser), macOS (Apple Silicon), Linux (x64 & Arm64), and Windows (x64) (plus WasmWasi for `diskord-models`)

Built as a lean client using coroutines that gets the intricacies of rate limits, async, and data models out of your way in a clean and easy to use SDK

[Documentation available here](https://diskord.gitlab.io/diskord/)

Using Diskord? Drop by our [discord server](https://discord.gg/UPTWsZ5)

## How do I import this?

It is strongly recommended to use Gradle version 9 or higher. JVM consumers require **Java 25** (latest LTS) or higher.

```kotlin
// Kotlin build.gradle.kts
repositories {
    mavenCentral()
}

dependencies {
    implementation("com.jessecorbett:diskord-bot:6.0.0")
}
```

Note: The `diskord-bot` artifact bundles `slf4j-simple` to provide basic logging to STDOUT with no
configuration (the lower-level `diskord-rest`, `diskord-gateway`, and `diskord-util` artifacts only depend on `slf4j-api`).
This can be excluded in favor of your own slf4j logger using gradle exclusion:

```kotlin
// Kotlin build.gradle.kts
configurations {
  implementation {
    exclude("org.slf4j", "slf4j-simple")
  }
}
```

The library is split into modular multiplatform artifacts:

- `diskord-models` — Data models, serialization, enums, and gateway/interaction payloads.
- `diskord-rest` — Typed Ktor REST clients for the Discord HTTP API.
- `diskord-gateway` — WebSocket gateway client emitting a single root `SharedFlow<GatewayDispatchEvent>`.
- `diskord-util` — `AutoGateway`, `InteractionRegistrar`, and model/permission/CDN utilities.
- `diskord-bot` — High-level `SharedFlow` event streams, typed interaction/autocomplete/component/modal DSL, and bot lifecycle. [Read more](https://github.com/JesseCorbett/diskord/blob/main/diskord-bot/README.md)

## How do I use this?

[Dokka documentation](https://diskord.gitlab.io/diskord/)

For an example project you can easily clone to get started, look at the [diskord-starter repo.](https://gitlab.com/diskord/diskord-starter)

There are also a collection of examples in the [diskord-examples repo.](https://gitlab.com/diskord/diskord-examples)

### Simple Example

```kotlin
import com.jessecorbett.diskord.api.common.ButtonStyle
import com.jessecorbett.diskord.api.gateway.model.GatewayIntent
import com.jessecorbett.diskord.bot.bot
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

suspend fun main() = bot(TOKEN) {
    +GatewayIntent.MESSAGE_CONTENT

    // Lazy, typed SharedFlow event streams (intents are auto-inferred from accessed flows)
    events {
        on(ready) {
            println("Logged in as ${it.user.username}")
        }

        // Or collect any event stream directly with standard Kotlin Flow operators
        messageCreate
            .filter { it.content == "!ping" }
            .onEach { it.reply("Pong!") }
            .launchIn(botScope)
    }

    // Typed interactions DSL (auto-synced via InteractionRegistrar)
    interactions {
        slashCommand("echo", "Makes the bot say something") {
            val message by optionalString("message", "The message") {
                autocomplete {
                    listOf("hello", "world", "diskord").filter { it.startsWith(focusedValue, ignoreCase = true) }
                }
            }
            handle {
                respond {
                    text(message() ?: "The message was null, because it is optional")
                    actionRow {
                        button(customId = "ack:echo", label = "Got it", style = ButtonStyle.Secondary)
                    }
                }
            }
        }

        commandGroup("emoji", "Send an emoji to the server") {
            subgroup("smile", "Smile emoji") {
                subcommand("slight", "A slight smile emoji") {
                    handle {
                        respond("🙂")
                    }
                }
            }

            subcommand("shh", "The shh emoji") {
                val secret by boolean("secret", "Send the emoji secretly")
                handle {
                    respond {
                        text("🤫")
                        if (secret()) ephemeral()
                    }
                }
            }
        }

        button("ack:echo") {
            updateMessage("Acknowledged!")
        }
    }
}
```

### Common Use Cases

#### Components V2 Layouts, Polls & File Uploads

```kotlin
import com.jessecorbett.diskord.util.Colors
import com.jessecorbett.diskord.util.toFileData

slashCommand("report", "Post a formatted report with an attachment") {
    handle {
        respond {
            container(accentColor = Colors.BLURPLE) {
                section {
                    text("## Daily Status\nAll systems operational.")
                    thumbnail("https://example.com/status.png")
                }
                separator()
                file("uptime=99.99%\n".toFileData("status.txt"))
            }
        }
    }
}

slashCommand("vote", "Create a poll") {
    handle {
        respond {
            poll("Favorite JVM language?", durationHours = 24) {
                answer("Kotlin")
                answer("Java")
            }
        }
    }
}
```

#### Interactive Modals & One-Shot Handlers

```kotlin
import com.jessecorbett.diskord.bot.message.ModalBooleanKey
import com.jessecorbett.diskord.bot.message.ModalFieldKey

slashCommand("feedback", "Submit feedback") {
    handle {
        lateinit var summary: ModalFieldKey
        lateinit var urgent: ModalBooleanKey

        showModal("feedback:form", "Send Feedback", onSubmit = {
            respond("Received: **${this[summary]}** (urgent=${this[urgent]})", ephemeral = true)
        }) {
            summary = shortText("summary", "Summary", placeholder = "What happened?")
            urgent = checkbox("urgent", "Mark as urgent")
        }
    }
}
```

#### Context Menus, Message Helpers & Direct REST Access

```kotlin
events {
    on(messageCreate) { msg ->
        if (msg.content.startsWith("!discuss ")) {
            msg.react("🧵")
            msg.createThread(msg.content.removePrefix("!discuss "))
        }
    }
}

interactions {
    userCommand("Inspect User") {
        handle {
            // Every interaction context and BotEvents exposes typed REST client factories
            val member = guildId?.let { guild(it).getMember(targetUser.id) }
            respond("User: ${targetUser.username} (roles: ${member?.roleIds?.size ?: 0})", ephemeral = true)
        }
    }
}
```


## FAQ
* Does this support voice chat?
    * No, voice chat is not supported at this time (see [UNIMPLEMENTED.md](UNIMPLEMENTED.md) for the full list of deferred features). If you need voice, I recommend checking out another SDK.
* Can I contact you to ask a question/contribute to the project/report a bug?
    * [We've got a discord server for just that](https://discord.gg/UPTWsZ5)
