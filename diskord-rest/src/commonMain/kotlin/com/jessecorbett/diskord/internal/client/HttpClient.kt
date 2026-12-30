package com.jessecorbett.diskord.internal.client

import com.jessecorbett.diskord.internal.httpClient
import com.jessecorbett.diskord.util.DEBUG_MODE
import io.ktor.client.*
import io.ktor.client.engine.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.plugins.logging.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json

private val AUTH_HEADER_REGEX = Regex(
    """(^|\n)([ \t]*(?:->\s*)?Authorization:\s*(?:Bot|Bearer|Basic)\s+)[^\r\n]+""",
    setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE)
)

internal fun redactAuthorizationHeaders(message: String): String =
    AUTH_HEADER_REGEX.replace(message, "$1$2<token hidden>")

private fun HttpClientConfig<*>.configure(json: Json, block: HttpClientConfig<*>.() -> Unit) {
    install(Logging) {
        logger = object : Logger {
            private val delegate = Logger.DEFAULT
            override fun log(message: String) {
                delegate.log(redactAuthorizationHeaders(message))
            }
        }
        level = if (DEBUG_MODE) {
            LogLevel.ALL
        } else {
            LogLevel.INFO
        }
    }
    install(ContentNegotiation) {
        json(json)
    }

    expectSuccess = false
    block()
}

internal fun buildClient(
    json: Json,
    engine: HttpClientEngine? = null,
    block: HttpClientConfig<*>.() -> Unit
): HttpClient = if (engine != null) {
    HttpClient(engine) { configure(json, block) }
} else {
    HttpClient(httpClient()) { configure(json, block) }
}
