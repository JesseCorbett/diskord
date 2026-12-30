package com.jessecorbett.diskord.util

import com.jessecorbett.diskord.api.common.FileData
import kotlinx.io.files.Path as KxPath
import java.io.File
import java.nio.file.Path

/**
 * Converts a [File] to a [ByteArray].
 *
 * @return a [ByteArray] version of the file.
 */
public fun File.toByteArray(): ByteArray = KxPath(path).toByteArray()

/**
 * Converts a [File] to a base64 encoded [String].
 *
 * @return a base64 encoded version of the file.
 */
public fun File.toBase64(): String = KxPath(path).toBase64()

/**
 * Converts a [File] to a [FileData] object.
 *
 * @return the [FileData] representing this file
 */
public fun File.toFileData(contentType: String? = null): FileData = KxPath(path).toFileData(contentType)

/**
 * Converts a [Path] to a [FileData] object.
 *
 * @return the [FileData] representing this file
 */
public fun Path.toFileData(contentType: String? = null): FileData = KxPath(toString()).toFileData(contentType)
