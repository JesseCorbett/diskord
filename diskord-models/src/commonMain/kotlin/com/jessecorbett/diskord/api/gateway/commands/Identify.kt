package com.jessecorbett.diskord.api.gateway.commands

import com.jessecorbett.diskord.api.gateway.model.GatewayIntents
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class IdentifyProperties(
    @SerialName("os") val os: String,
    @SerialName("browser") val browser: String,
    @SerialName("device") val device: String
) {
    public companion object {
        public val Default: IdentifyProperties = IdentifyProperties("JVM", "diskord", "diskord")
    }
}

@Serializable
public data class IdentifyShard(
    @SerialName("token") val token: String,
    @SerialName("shard") val shard: List<Int>,
    @SerialName("compress") val canCompress: Boolean = false,
    @SerialName("large_threshold") val memberCountThreshold: Int = 50,
    @SerialName("presence") val presence: UpdateStatus? = null,
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("properties") val properties: IdentifyProperties = IdentifyProperties.Default,
    @SerialName("intents") val intents: GatewayIntents,
    @SerialName("capabilities") val capabilities: Int? = null
)

@Serializable
public data class Identify(
    @SerialName("token") val token: String,
    @EncodeDefault(EncodeDefault.Mode.ALWAYS)
    @SerialName("properties") val properties: IdentifyProperties = IdentifyProperties.Default,
    @SerialName("intents") val intents: GatewayIntents,
    @SerialName("compress") val canCompress: Boolean = false,
    @SerialName("large_threshold") val memberCountThreshold: Int = 50,
    @SerialName("shard") val shard: List<Int> = listOf(0, 1),
    @SerialName("presence") val presence: UpdateStatus? = null,
    @SerialName("capabilities") val capabilities: Int? = null
)
