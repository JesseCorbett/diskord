package com.jessecorbett.diskord.api.common

import kotlinx.io.Buffer
import kotlinx.io.Source
import kotlinx.io.readByteArray

public data class FileData(
    val packet: Source,
    val filename: String,
    val contentType: String? = null
) {
    private var cachedBytes: ByteArray? = null

    public constructor(
        bytes: ByteArray,
        filename: String,
        contentType: String? = null
    ) : this(
        packet = Buffer().apply { write(bytes) },
        filename = filename,
        contentType = contentType
    ) {
        cachedBytes = bytes
    }

    /**
     * Reads and caches the underlying file bytes so multipart uploads can safely replay on HTTP 429 retries.
     */
    public fun readBytesReplayable(): ByteArray {
        cachedBytes?.let { return it }
        val bytes = packet.readByteArray()
        cachedBytes = bytes
        return bytes
    }
}
