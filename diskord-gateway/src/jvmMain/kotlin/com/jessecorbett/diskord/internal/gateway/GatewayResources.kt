package com.jessecorbett.diskord.internal.gateway

import io.ktor.client.engine.*
import io.ktor.client.engine.cio.*

internal actual fun websocketClient(): HttpClientEngineFactory<HttpClientEngineConfig> = CIO

internal actual val platformOsName: String
    get() = System.getProperty("os.name") ?: "JVM"
