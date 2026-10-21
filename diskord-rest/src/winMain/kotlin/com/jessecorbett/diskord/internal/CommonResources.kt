package com.jessecorbett.diskord.internal

import io.ktor.client.engine.*
import io.ktor.client.engine.winhttp.*

internal actual fun httpClient(): HttpClientEngineFactory<HttpClientEngineConfig> = WinHttp
