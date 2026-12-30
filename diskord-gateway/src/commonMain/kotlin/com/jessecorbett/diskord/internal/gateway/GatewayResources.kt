package com.jessecorbett.diskord.internal.gateway

import io.ktor.client.engine.*

internal expect fun websocketClient(): HttpClientEngineFactory<HttpClientEngineConfig>

internal expect val platformOsName: String
