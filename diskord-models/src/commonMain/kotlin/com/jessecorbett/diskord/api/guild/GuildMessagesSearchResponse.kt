package com.jessecorbett.diskord.api.guild

import com.jessecorbett.diskord.api.common.Channel
import com.jessecorbett.diskord.api.common.Message
import com.jessecorbett.diskord.api.common.ThreadMember
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class GuildMessagesSearchResponse(
    @SerialName("total_results") val totalResults: Int = 0,
    @SerialName("messages") val messages: List<List<Message>> = emptyList(),
    @SerialName("threads") val threads: List<Channel> = emptyList(),
    @SerialName("members") val members: List<ThreadMember> = emptyList(),
    @SerialName("doing_deep_historical_index") val doingDeepHistoricalIndex: Boolean = false,
    @SerialName("documents_indexed") val documentsIndexed: Int? = null,
    @SerialName("message") val message: String? = null,
    @SerialName("code") val code: Int? = null,
    @SerialName("retry_after") val retryAfter: Double? = null
)
