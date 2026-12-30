package com.jessecorbett.diskord.internal.gateway

import io.ktor.client.engine.*
import io.ktor.client.engine.darwin.*

internal actual fun websocketClient(): HttpClientEngineFactory<HttpClientEngineConfig> = Darwin

internal actual val platformOsName: String = "macOS"
