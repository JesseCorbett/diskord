package com.jessecorbett.diskord.internal.gateway

internal actual val DEBUG_MODE: Boolean by lazy {
    System.getProperty("com.jessecorbett.diskord.debug")?.toBoolean() ?: false
}
