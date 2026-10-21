package com.jessecorbett.diskord.api.invite

import com.jessecorbett.diskord.internal.CodeEnum
import com.jessecorbett.diskord.internal.CodeEnumSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class TargetUsersBulkRequest(
    @SerialName("user_ids") val userIds: List<String>
)

@Serializable
public data class TargetUsersJobStatus(
    @SerialName("status") val status: TargetUsersJobStatusCode,
    @SerialName("total_users") val totalUsers: Int? = null,
    @SerialName("processed_users") val processedUsers: Int? = null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("completed_at") val completedAt: String? = null,
    @SerialName("error_message") val errorMessage: String? = null
)

@Serializable(with = TargetUsersJobStatusCodeSerializer::class)
public enum class TargetUsersJobStatusCode(public override val code: Int) : CodeEnum {
    UNKNOWN(-1),
    UNSPECIFIED(0),
    PROCESSING(1),
    COMPLETED(2),
    FAILED(3)
}

public class TargetUsersJobStatusCodeSerializer : CodeEnumSerializer<TargetUsersJobStatusCode>(
    TargetUsersJobStatusCode.UNKNOWN,
    TargetUsersJobStatusCode.entries.toTypedArray()
)
