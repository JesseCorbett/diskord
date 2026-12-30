package com.jessecorbett.diskord.util

import com.jessecorbett.diskord.api.channel.ChannelClient
import com.jessecorbett.diskord.api.common.FileData
import com.jessecorbett.diskord.api.common.Message
import kotlinx.io.Buffer
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * Reads the contents of this [Path] as a [ByteArray].
 */
public fun Path.toByteArray(): ByteArray {
    return SystemFileSystem.source(this).buffered().use { it.readByteArray() }
}

/**
 * Encodes the contents of this [Path] as a Base64 [String].
 */
@OptIn(ExperimentalEncodingApi::class)
public fun Path.toBase64(): String {
    return Base64.encode(toByteArray())
}

/**
 * Reads this [Path] into a [FileData] object for multipart upload.
 */
public fun Path.toFileData(contentType: String? = null): FileData {
    val buffer = Buffer()
    SystemFileSystem.source(this).buffered().use { source ->
        source.transferTo(buffer)
    }
    return FileData(buffer, name, contentType)
}

/**
 * Calls [ChannelClient.createMessage] with a file from the local filesystem.
 */
public suspend fun ChannelClient.sendFile(path: Path, comment: String = ""): Message {
    return sendFile(path.toFileData(), comment)
}
