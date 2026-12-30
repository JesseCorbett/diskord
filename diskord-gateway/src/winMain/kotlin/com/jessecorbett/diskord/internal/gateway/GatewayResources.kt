package com.jessecorbett.diskord.internal.gateway

import io.ktor.client.engine.*
import io.ktor.client.engine.winhttp.*

internal actual fun websocketClient(): HttpClientEngineFactory<HttpClientEngineConfig> = WinHttp

internal actual val platformOsName: String = "Windows"
