package com.jessecorbett.diskord.util

import com.jessecorbett.diskord.api.common.FileData

/**
 * Converts a [ByteArray] to a [FileData] object.
 *
 * @param filename the name of the file
 * @param contentType the content type of the file
 * @param offset the offset to start reading from
 * @param length the length to read until
 *
 * @return the [FileData] representing this file
 */
public fun ByteArray.toFileData(
    filename: String,
    contentType: String? = null,
    offset: Int = 0,
    length: Int = size - offset
): FileData {
    val slice = if (offset == 0 && length == size) this else copyOfRange(offset, offset + length)
    return FileData(slice, filename, contentType)
}

/**
 * Converts a UTF-8 [String] to a [FileData] object (useful for uploading text, JSON, CSV, or logs).
 *
 * @param filename the name of the file
 * @param contentType the content type of the file (defaults to `"text/plain; charset=utf-8"`)
 *
 * @return the [FileData] representing this text payload
 */
public fun String.toFileData(
    filename: String,
    contentType: String = "text/plain; charset=utf-8"
): FileData = encodeToByteArray().toFileData(filename, contentType)
