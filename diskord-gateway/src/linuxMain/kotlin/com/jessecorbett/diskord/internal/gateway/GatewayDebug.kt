package com.jessecorbett.diskord.internal.gateway

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString
import platform.posix.getenv

@OptIn(ExperimentalForeignApi::class)
internal actual val DEBUG_MODE: Boolean by lazy {
    getenv("DISKORD_DEBUG")?.toKString()?.toBoolean() ?: false
}
