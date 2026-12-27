# diskord-bot

Modern Kotlin Multiplatform Discord bot DSL built directly on `diskord-models`, `diskord-rest`, `diskord-gateway`, and `diskord-util`.

## Quick Start

```kotlin
import com.jessecorbett.diskord.api.gateway.model.GatewayIntent
import com.jessecorbett.diskord.bot.bot
import com.jessecorbett.diskord.util.Colors
import com.jessecorbett.diskord.util.isFromUser

suspend fun main() = bot(System.getenv("DISCORD_TOKEN")) {
    intents {
        +GatewayIntent.MESSAGE_CONTENT
    }

    slashCommand("roll", "Roll dice") {
        val sides = intOption("sides", "Number of sides", minValue = 2, maxValue = 100)
        val count = intOption("count", "Number of dice", minValue = 1, maxValue = 10).optional(default = 1)
        val label = stringOption("label", "Optional label").optional()

        execute {
            val rolls = List(count.value) { (1..sides.value).random() }
            val prefix = label.value?.let { "**$it**: " } ?: ""
            reply("$prefix${rolls.joinToString(", ")} (Total: ${rolls.sum()})")
        }
    }

    slashCommand("docs", "Search Kotlin topics") {
        val topics = listOf("coroutines", "serialization", "multiplatform", "flows")
        val topic = stringOption("topic", "Topic name") {
            autocomplete { query ->
                topics.filter { it.contains(query, ignoreCase = true) }
                    .take(25)
                    .map { choice(it) }
            }
        }

        execute {
            reply(ephemeral = true) {
                embed {
                    title = "Topic: ${topic.value}"
                    description = "Documentation summary for `${topic.value}`."
                    color = Colors.CORNFLOWERBLUE
                }
            }
        }
    }

    slashCommand("ticket", "Open a support ticket") {
        execute {
            reply("Choose an action:") {
                components {
                    row {
                        primaryButton("ticket:create", "Create Ticket")
                        dangerButton("ticket:cancel", "Cancel")
                    }
                }
            }
        }
    }

    onButton("ticket:create") {
        showModal("Create Support Ticket") {
            val subject = shortText("subject", "Subject", placeholder = "Short summary")
            val details = paragraphText("details", "Details", required = false)

            onSubmit {
                reply("Created ticket **${subject.value}**\n${details.value}", ephemeral = true)
            }
        }
    }

    onButtonPrefix("ticket:") { action ->
        updateMessage("Ticket action: `$action`")
    }

    events {
        onMessageCreate { message ->
            if (message.isFromUser && message.content == "hi bot") {
                message.reply("Hello ${message.author.mention}!")
            }
        }
    }
}
```

## Controllable Lifecycle

Use `diskordBot(token) { ... }` when integrating with an application framework or managing startup/shutdown manually:

```kotlin
val myBot = diskordBot(token) {
    onReady { ready ->
        bot.setStatus("Serving ${ready.guilds.size} servers")
    }
    onError { error ->
        logger.error(error.cause) { "Unhandled error in ${error.source}" }
    }
}

myBot.start()
// ...
myBot.awaitClose() // or myBot.stop()
```
