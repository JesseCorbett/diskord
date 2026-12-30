package com.jessecorbett.diskord.internal.gateway

import io.ktor.client.engine.*
import io.ktor.client.engine.js.*

internal actual fun websocketClient(): HttpClientEngineFactory<HttpClientEngineConfig> = Js

internal actual val platformOsName: String = "WasmJS"
