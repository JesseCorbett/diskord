package com.jessecorbett.diskord.internal

import io.ktor.client.engine.*

internal const val defaultUserAgentUrl = "https://github.com/JesseCorbett/diskord"
internal const val defaultUserAgentVersion = "6.0.0"

internal expect fun httpClient(): HttpClientEngineFactory<HttpClientEngineConfig>
