package com.jessecorbett.diskord.api.common

import kotlinx.io.Source

public data class FileData(
    val packet: Source,
    val filename: String,
    val contentType: String? = null
)
