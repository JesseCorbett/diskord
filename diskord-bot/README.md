# diskord-bot

Modern Kotlin Multiplatform Discord bot DSL built on `diskord-models`, `diskord-rest`, `diskord-gateway`, and `diskord-util`.

- **SharedFlow event streams**: Every gateway event is exposed as a lazily-deserialized `SharedFlow<T>` (`replay = 0`) backed by a single root gateway `SharedFlow<GatewayDispatchEvent>`. Accessing an event property automatically records its required `GatewayIntent`s.
- **Typed Interactions DSL**: Slash commands, subcommand groups, context menus, typed option delegates, autocomplete, components, and modals — backed by `InteractionRegistrar`.

## Quick Start

```kotlin
import com.jessecorbett.diskord.api.common.ButtonStyle
import com.jessecorbett.diskord.api.gateway.model.GatewayIntent
import com.jessecorbett.diskord.bot.bot
import com.jessecorbett.diskord.bot.message.ModalFieldKey
import com.jessecorbett.diskord.util.Colors
import com.jessecorbett.diskord.util.isFromUser
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

suspend fun main() = bot(System.getenv("DISCORD_TOKEN")) {
    +GatewayIntent.MESSAGE_CONTENT

    events {
        // Isolated handler helper (SupervisorJob per invocation)
        on(channelCreate) { channel ->
            println("Channel created: ${channel.id}")
        }

        // Or collect any SharedFlow directly with standard Flow operators
        messageCreate
            .filter { it.isFromUser && it.content == "hi bot" }
            .onEach { message -> println("Hello ${message.author.username}!") }
            .launchIn(botScope)
    }

    interactions {
        slashCommand("roll", "Roll dice") {
            val sides by integer("sides", "Number of sides") {
                minValue = 2
                maxValue = 100
            }
            val count by optionalInteger("count", "Number of dice") {
                minValue = 1
                maxValue = 10
            }
            val label by optionalString("label", "Optional label")

            handle {
                val rolls = List((count() ?: 1L).toInt()) { (1..sides()).random() }
                val prefix = label()?.let { "**$it**: " } ?: ""
                respond("$prefix${rolls.joinToString(", ")} (Total: ${rolls.sum()})")
            }
        }

        slashCommand("docs", "Search Kotlin topics") {
            val topics = listOf("coroutines", "serialization", "multiplatform", "flows")
            val topic by string("topic", "Topic name") {
                autocomplete {
                    topics.filter { it.contains(focusedValue, ignoreCase = true) }
                }
            }

            handle {
                respond {
                    ephemeral()
                    embed {
                        title = "Topic: ${topic()}"
                        description = "Documentation summary for `${topic()}`."
                        color = Colors.CORNFLOWERBLUE
                    }
                }
            }
        }

        slashCommand("ticket", "Open a support ticket") {
            handle {
                respond {
                    content = "Choose an action:"
                    actionRow {
                        button("ticket:create", "Create Ticket", style = ButtonStyle.Primary)
                        button("ticket:cancel", "Cancel", style = ButtonStyle.Danger)
                    }
                }
            }
        }

        button("ticket:create") {
            lateinit var subject: ModalFieldKey
            lateinit var details: ModalFieldKey
            showModal(
                customId = "ticket:modal:${component.id}",
                title = "Create Support Ticket",
                onSubmit = {
                    respond("Created ticket **${this[subject]}**\n${this[details].orEmpty()}", ephemeral = true)
                }
            ) {
                subject = shortText("subject", "Subject", placeholder = "Short summary")
                details = paragraphText("details", "Details", required = false)
            }
        }

        buttonPrefix("ticket:") {
            updateMessage("Ticket action: `$customId`")
        }
    }
}
```

## Controllable Lifecycle

Use `buildBot(token) { ... }` when integrating with an application framework or managing startup/shutdown manually:

```kotlin
import com.jessecorbett.diskord.api.common.UserStatus
import com.jessecorbett.diskord.api.gateway.model.ActivityType
import com.jessecorbett.diskord.api.gateway.model.UserStatusActivity
import com.jessecorbett.diskord.bot.buildBot

val myBot = buildBot(token) {
    events {
        on(ready) { ready ->
            println("Serving ${ready.guilds.size} servers")
        }
    }
    onError { error ->
        println("Unhandled bot error: ${error.message}")
    }
}

myBot.start()
myBot.setStatus(
    status = UserStatus.ONLINE,
    activity = UserStatusActivity(name = "Diskord", type = ActivityType.GAME)
)
// ...
myBot.block() // or myBot.stop()
```
