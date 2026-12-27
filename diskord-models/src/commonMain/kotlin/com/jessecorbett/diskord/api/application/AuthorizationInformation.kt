package com.jessecorbett.diskord.api.application

import com.jessecorbett.diskord.api.common.Application
import com.jessecorbett.diskord.api.common.User
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Response from GET /oauth2/@me containing current OAuth2 authorization details.
 */
@Serializable
public data class AuthorizationInformation(
    @SerialName("application") val application: Application,
    @SerialName("scopes") val scopes: List<String>,
    @SerialName("expires") val expires: String,
    @SerialName("user") val user: User? = null
)
