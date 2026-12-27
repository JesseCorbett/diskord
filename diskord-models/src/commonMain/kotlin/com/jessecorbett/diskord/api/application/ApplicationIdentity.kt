package com.jessecorbett.diskord.api.application

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonContentPolymorphicSerializer
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Represents an external account identity for a user in an application.
 */
@Serializable
public data class ApplicationIdentity(
    @SerialName("user_id") val userId: String? = null,
    @SerialName("provider_type") val providerType: String,
    @SerialName("provider_id") val providerId: String? = null,
    @SerialName("provider_issued_user_id") val providerIssuedUserId: String
)

/**
 * Wrapper for a list of application identities.
 */
@Serializable
public data class ApplicationIdentitiesResponse(
    @SerialName("identities") val identities: List<ApplicationIdentity> = emptyList()
)

/**
 * Represents media associated with an application identity profile.
 */
@Serializable
public data class MediaObject(
    @SerialName("url") val url: String
)

/**
 * Pre-configured game stat fields.
 */
@Serializable
public data class PrimaryProfileData(
    @SerialName("season") val season: String? = null,
    @SerialName("rank_name") val rankName: String? = null,
    @SerialName("rank_image") val rankImage: MediaObject? = null,
    @SerialName("highest_rank") val highestRank: String? = null,
    @SerialName("highest_rank_image") val highestRankImage: MediaObject? = null,
    @SerialName("featured_played_character") val featuredPlayedCharacter: String? = null,
    @SerialName("featured_played_character_image") val featuredPlayedCharacterImage: MediaObject? = null,
    @SerialName("playtime_hours") val playtimeHours: Double? = null,
    @SerialName("total_wins") val totalWins: Int? = null,
    @SerialName("current_period_wins") val currentPeriodWins: Int? = null,
    @SerialName("total_games") val totalGames: Int? = null,
    @SerialName("current_period_games") val currentPeriodGames: Int? = null,
    @SerialName("total_kills") val totalKills: Int? = null,
    @SerialName("current_period_kills") val currentPeriodKills: Int? = null,
    @SerialName("total_assists") val totalAssists: Int? = null,
    @SerialName("current_period_assists") val currentPeriodAssists: Int? = null,
    @SerialName("total_deaths") val totalDeaths: Int? = null,
    @SerialName("current_period_deaths") val currentPeriodDeaths: Int? = null
)

/**
 * Custom game stat dynamic field.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable(with = DynamicFieldSerializer::class)
public sealed interface DynamicField {
    public val type: Int
    public val name: String

    @Serializable
    public data class StringField(
        @SerialName("name") override val name: String,
        @SerialName("value") val value: String
    ) : DynamicField {
        @EncodeDefault(EncodeDefault.Mode.ALWAYS)
        @SerialName("type") override val type: Int = 1
    }

    @Serializable
    public data class NumberField(
        @SerialName("name") override val name: String,
        @SerialName("value") val value: Double
    ) : DynamicField {
        @EncodeDefault(EncodeDefault.Mode.ALWAYS)
        @SerialName("type") override val type: Int = 2
    }

    @Serializable
    public data class MediaField(
        @SerialName("name") override val name: String,
        @SerialName("value") val value: MediaObject
    ) : DynamicField {
        @EncodeDefault(EncodeDefault.Mode.ALWAYS)
        @SerialName("type") override val type: Int = 3
    }
}

public class DynamicFieldSerializer : JsonContentPolymorphicSerializer<DynamicField>(DynamicField::class) {
    override fun selectDeserializer(element: JsonElement): kotlinx.serialization.DeserializationStrategy<DynamicField> = when (element.jsonObject["type"]?.jsonPrimitive?.intOrNull) {
        1 -> DynamicField.StringField.serializer()
        2 -> DynamicField.NumberField.serializer()
        3 -> DynamicField.MediaField.serializer()
        else -> error("Unknown dynamic field type: ${element.jsonObject["type"]}")
    }
}

/**
 * The profile data containing game stats.
 */
@Serializable
public data class ProfileData(
    @SerialName("primary") val primary: PrimaryProfileData? = null,
    @SerialName("dynamic") val dynamic: List<DynamicField>? = null
)

/**
 * Represents an Application Identity Profile.
 */
@Serializable
public data class ApplicationIdentityProfile(
    @SerialName("username") val username: String? = null,
    @SerialName("metadata") val metadata: JsonElement? = null,
    @SerialName("data") val data: ProfileData? = null
)

/**
 * Request body for updating an Application Identity Profile.
 */
@Serializable
public data class UpdateApplicationIdentityProfile(
    @SerialName("username") val username: String? = null,
    @SerialName("data") val data: ProfileData? = null
)

/**
 * Request body for deleting an Application Identity.
 */
@Serializable
public data class DeleteApplicationIdentityRequest(
    @SerialName("provider_id") val providerId: String? = null
)
