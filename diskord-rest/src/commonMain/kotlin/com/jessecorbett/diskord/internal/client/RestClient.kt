package com.jessecorbett.diskord.internal.client

import com.jessecorbett.diskord.api.DiscordUserType
import com.jessecorbett.diskord.api.exceptions.*
import com.jessecorbett.diskord.internal.defaultUserAgentUrl
import com.jessecorbett.diskord.internal.defaultUserAgentVersion
import com.jessecorbett.diskord.internal.epochMillisNow
import com.jessecorbett.diskord.util.DiskordInternals
import com.jessecorbett.diskord.util.defaultJson
import com.jessecorbett.diskord.util.omitNullsJson
import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.client.*
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.request.*
import io.ktor.client.request.forms.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.ceil
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val DISCORD_API_URL = "https://discord.com/api/v10"
private const val MAX_RATE_LIMIT_RETRIES = 5

private val logger = KotlinLogging.logger {}

private data class RateLimitInfo(val limit: Int, val remaining: Int, val resetAtMillis: Long)

private suspend fun delayForRateLimit(delayMillis: Long) {
    if (delayMillis <= 0L) return

    when {
        delayMillis < 5000 -> logger.debug { "Delaying API call to satisfy low rate limit reset of ${delayMillis}ms" }
        delayMillis in 5000..10000 -> logger.info { "Delaying API call to satisfy rate limit reset of ${delayMillis}ms" }
        delayMillis > 10000 -> logger.info { "Delaying API call to satisfy high rate limit reset of ${delayMillis}ms. If you frequently encounter this consider reducing API calls" }
    }

    delay(delayMillis.milliseconds)
}

/**
 * Sets the `X-Audit-Log-Reason` header with URL-encoded UTF-8 content per Discord API specification.
 */
@DiskordInternals
public fun HttpRequestBuilder.auditLogReason(reason: String?) {
    if (reason != null) {
        header("X-Audit-Log-Reason", reason.encodeURLParameter(spaceToPlus = false))
    }
}

private fun extractMajorResource(path: String): String {
    val segments = path.trimStart('/').split('/')
    if (segments.size >= 2) {
        return when (segments[0]) {
            "channels", "guilds" -> "${segments[0]}/${segments[1]}"
            "webhooks" -> if (segments.size >= 3) "webhooks/${segments[1]}/${segments[2]}" else "webhooks/${segments[1]}"
            else -> path
        }
    }
    return path
}

public interface RestClient {
    @DiskordInternals
    public suspend fun GET(
        majorPath: String,
        minorPath: String = "",
        rateKey: String = majorPath,
        block: HttpRequestBuilder.() -> Unit = {}
    ): HttpResponse

    @DiskordInternals
    public suspend fun POST(
        majorPath: String,
        minorPath: String = "",
        rateKey: String = majorPath,
        omitNulls: Boolean = false,
        block: HttpRequestBuilder.() -> Unit = {}
    ): HttpResponse

    @DiskordInternals
    public suspend fun PUT(
        majorPath: String,
        minorPath: String = "",
        rateKey: String = majorPath,
        omitNulls: Boolean = false,
        block: HttpRequestBuilder.() -> Unit = {}
    ): HttpResponse

    @DiskordInternals
    public suspend fun PATCH(
        majorPath: String,
        minorPath: String = "",
        rateKey: String = majorPath,
        omitNulls: Boolean = false,
        block: HttpRequestBuilder.() -> Unit = {}
    ): HttpResponse

    @DiskordInternals
    public suspend fun DELETE(
        majorPath: String,
        minorPath: String = "",
        rateKey: String = majorPath,
        block: HttpRequestBuilder.() -> Unit = {}
    ): HttpResponse

    /**
     * Closes the underlying HTTP client resources.
     */
    public fun close() {}

    public companion object {

        /**
         * Returns an instance of [RestClient] with default configuration values
         *
         * @param token The API token
         *
         * @return A new instance of [RestClient]
         */
        @OptIn(DiskordInternals::class)
        public fun default(token: String): RestClient {
            return DefaultRestClient(DiscordUserType.BOT, token)
        }
    }
}

@DiskordInternals
public class DefaultRestClient(
    userType: DiscordUserType,
    token: String,
    botUrl: String = defaultUserAgentUrl,
    botVersion: String = defaultUserAgentVersion,
    engine: HttpClientEngine? = null,
    block: HttpClientConfig<*>.() -> Unit = {},
) : RestClient {
    private val authorizationHeader = userType.type + " " + token
    private val userAgentHeader = "DiscordBot ($botUrl, $botVersion)"

    private val defaultClient = buildClient(defaultJson, engine, block)
    private val omitNullsClient = buildClient(omitNullsJson, engine, block)

    private val rateLimitMutex = Mutex()
    private val pathToBucketMap: MutableMap<String, String> = mutableMapOf()
    private var globalRateLimit = RateLimitInfo(1, 1, 0L)
    private val rateLimitBuckets: MutableMap<String, RateLimitInfo> = mutableMapOf()

    /**
     * Closes the backing client instances
     */
    public override fun close() {
        defaultClient.close()
        omitNullsClient.close()
    }

    private suspend fun request(
        majorPath: String,
        minorPath: String,
        rateKey: String,
        method: HttpMethod,
        omitNulls: Boolean,
        block: HttpRequestBuilder.() -> Unit,
        attempt: Int = 0
    ): HttpResponse {
        val routeKey = "${method.value}:$rateKey"
        val majorResource = extractMajorResource(majorPath)

        // Wait on rate limits if any apply (compute delay under mutex, delay outside mutex)
        val waitMillis = rateLimitMutex.withLock {
            val now = epochMillisNow()
            var delayMs = 0L

            if (globalRateLimit.remaining == 0) {
                val globalDelay = globalRateLimit.resetAtMillis - now
                if (globalDelay > 0L) {
                    delayMs = maxOf(delayMs, globalDelay)
                } else {
                    globalRateLimit = RateLimitInfo(1, 1, 0L)
                }
            }

            pathToBucketMap[routeKey]?.let { bucket ->
                val bucketKey = "$majorResource:$bucket"
                val rateLimit = rateLimitBuckets[bucketKey]
                if (rateLimit != null) {
                    if (rateLimit.remaining <= 0) {
                        val routeDelay = rateLimit.resetAtMillis - now
                        if (routeDelay > 0L) {
                            delayMs = maxOf(delayMs, routeDelay)
                        } else {
                            rateLimitBuckets[bucketKey] = rateLimit.copy(remaining = (rateLimit.limit - 1).coerceAtLeast(0))
                        }
                    } else {
                        rateLimitBuckets[bucketKey] = rateLimit.copy(remaining = rateLimit.remaining - 1)
                    }
                }
            }
            delayMs
        }
        delayForRateLimit(waitMillis)

        val client = when {
            omitNulls -> omitNullsClient
            else -> defaultClient
        }

        // Construct and perform request
        val response: HttpResponse = client.request(DISCORD_API_URL + majorPath + minorPath) {
            this.method = method
            header("Authorization", authorizationHeader)
            header("User-Agent", userAgentHeader)
            block()
            if (body !is MultiPartFormDataContent) {
                contentType(ContentType.Application.Json)
            }

            logger.debug { "Outgoing contentType is: ${contentType()}" }
        }

        // Update rate limit data store from response
        updateRateLimits(response.headers, routeKey, majorResource)

        // Either return response, handle unexpected rate limit error, or throw other error
        return if (response.status.isSuccess()) {
            response
        } else {
            try {
                throwFailure(response.status.value, response.bodyAsText(), response)
            } catch (rateLimitException: DiscordRateLimitException) {
                if (rateLimitException.isGlobalRateLimit) {
                    val resetAtMillis = epochMillisNow() + ceil(rateLimitException.retryAfterSeconds * 1000.0).toLong()
                    rateLimitMutex.withLock {
                        if (resetAtMillis > globalRateLimit.resetAtMillis) {
                            globalRateLimit = RateLimitInfo(1, 0, resetAtMillis)
                        }
                    }
                }
                if (attempt >= MAX_RATE_LIMIT_RETRIES) {
                    throw rateLimitException
                }
                logger.info { "Attempting to recover from rate limit error with a retry after ${rateLimitException.retryAfterSeconds}s" }
                delay(rateLimitException.retryAfterSeconds.seconds)
                logger.info { "Attempting retry (${attempt + 1}/$MAX_RATE_LIMIT_RETRIES)" }
                request(majorPath, minorPath, rateKey, method, omitNulls, block, attempt + 1)
            } catch (discordException: DiscordException) {
                logger.warn { "${method.value} $majorPath$minorPath responded with $discordException" }
                throw discordException
            }
        }
    }

    private suspend fun updateRateLimits(headers: Headers, routeKey: String, majorResource: String) {
        val scope = headers["X-RateLimit-Scope"]
        val isGlobal = headers.contains("X-RateLimit-Global") || scope == "global"
        val bucket = headers["X-RateLimit-Bucket"]
        val limit = headers["X-RateLimit-Limit"]?.toIntOrNull()
        val remaining = headers["X-RateLimit-Remaining"]?.toIntOrNull()
        val resetAfterSeconds = headers["X-RateLimit-Reset-After"]?.toDoubleOrNull()
        val resetEpochSeconds = headers["X-RateLimit-Reset"]?.toDoubleOrNull()
        val retryAfterSeconds = headers["Retry-After"]?.toDoubleOrNull()

        val now = epochMillisNow()
        val resetAtMillis = when {
            resetAfterSeconds != null -> now + ceil(resetAfterSeconds * 1000.0).toLong()
            resetEpochSeconds != null -> ceil(resetEpochSeconds * 1000.0).toLong()
            retryAfterSeconds != null -> now + ceil(retryAfterSeconds * 1000.0).toLong()
            else -> 0L
        }

        rateLimitMutex.withLock {
            if (isGlobal) {
                if (resetAtMillis > 0L) {
                    globalRateLimit = RateLimitInfo(1, 0, resetAtMillis)
                }
                return
            }

            // Shared (per-resource) 429s do not consume the bot's own bucket quota
            if (scope == "shared") {
                return
            }

            if (bucket != null && limit != null && remaining != null) {
                pathToBucketMap[routeKey] = bucket
                rateLimitBuckets["$majorResource:$bucket"] = RateLimitInfo(limit, remaining, resetAtMillis)
            }
        }
    }

    override suspend fun GET(
        majorPath: String,
        minorPath: String,
        rateKey: String,
        block: HttpRequestBuilder.() -> Unit
    ): HttpResponse = request(majorPath, minorPath, rateKey, HttpMethod.Get, false, block)

    override suspend fun POST(
        majorPath: String,
        minorPath: String,
        rateKey: String,
        omitNulls: Boolean,
        block: HttpRequestBuilder.() -> Unit
    ): HttpResponse = request(majorPath, minorPath, rateKey, HttpMethod.Post, omitNulls, block)

    override suspend fun PUT(
        majorPath: String,
        minorPath: String,
        rateKey: String,
        omitNulls: Boolean,
        block: HttpRequestBuilder.() -> Unit
    ): HttpResponse = request(majorPath, minorPath, rateKey, HttpMethod.Put, omitNulls, block)

    override suspend fun PATCH(
        majorPath: String,
        minorPath: String,
        rateKey: String,
        omitNulls: Boolean,
        block: HttpRequestBuilder.() -> Unit
    ): HttpResponse = request(majorPath, minorPath, rateKey, HttpMethod.Patch, omitNulls, block)

    override suspend fun DELETE(
        majorPath: String,
        minorPath: String,
        rateKey: String,
        block: HttpRequestBuilder.() -> Unit
    ): HttpResponse = request(majorPath, minorPath, rateKey, HttpMethod.Delete, false, block)
}

@DiskordInternals
private fun throwFailure(code: Int, body: String?, httpResponse: HttpResponse): Nothing {
    val exception = when (code) {
        400 -> DiscordBadRequestException(body)
        401 -> DiscordUnauthorizedException(body)
        403 -> DiscordBadPermissionsException(body)
        404 -> DiscordNotFoundException(body)
        405 -> DiscordMethodNotAllowedException(body)
        429 -> {
            val parsed = body?.let {
                runCatching { defaultJson.decodeFromString(RateLimitExceeded.serializer(), it) }.getOrNull()
            }
            logger.info { "Encountered a rate limit exception" }
            if (parsed != null) {
                DiscordRateLimitException(parsed.message, parsed.retryAfterSeconds, parsed.isGlobal, parsed.code)
            } else {
                val retryAfter = httpResponse.headers["Retry-After"]?.toDoubleOrNull() ?: 5.0
                val isGlobal = httpResponse.headers.contains("X-RateLimit-Global") ||
                    httpResponse.headers["X-RateLimit-Scope"] == "global"
                DiscordRateLimitException(body ?: "Rate limited", retryAfter, isGlobal)
            }
        }
        502 -> DiscordGatewayException(body)
        in 500..599 -> DiscordInternalServerException(body)
        else -> DiscordCompatibilityException("An unhandled HTTP status code $code was thrown")
    }

    val exceptionMessage = listOfNotNull(exception::class.simpleName, exception.message).joinToString(" ")
    val method = httpResponse.request.method.value
    val path = httpResponse.request.url.encodedPath
    logger.debug { "Encountered $exceptionMessage making API call $method $path" }

    throw exception
}
