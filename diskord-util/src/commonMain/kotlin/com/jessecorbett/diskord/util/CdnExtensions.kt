package com.jessecorbett.diskord.util

import com.jessecorbett.diskord.api.common.Application
import com.jessecorbett.diskord.api.common.AvatarDecorationData
import com.jessecorbett.diskord.api.common.Emoji
import com.jessecorbett.diskord.api.common.Guild
import com.jessecorbett.diskord.api.common.GuildMember
import com.jessecorbett.diskord.api.common.Role
import com.jessecorbett.diskord.api.common.StickerFormat
import com.jessecorbett.diskord.api.common.StickerItem
import com.jessecorbett.diskord.api.common.StickerPack
import com.jessecorbett.diskord.api.common.Team
import com.jessecorbett.diskord.api.common.User
import com.jessecorbett.diskord.api.common.UserPrimaryGuild
import com.jessecorbett.diskord.api.event.GuildScheduledEvent
import com.jessecorbett.diskord.api.exceptions.DiscordBadRequestException
import com.jessecorbett.diskord.api.global.PartialGuild
import com.jessecorbett.diskord.api.soundboard.SoundboardSound

/**
 * The host of the Discord content delivery network.
 */
public const val discordCdn: String = "https://cdn.discordapp.com"

/**
 * The host of the Discord media proxy (used for animated GIF stickers).
 */
public const val discordMedia: String = "https://media.discordapp.net"

private const val STICKER_PACK_APPLICATION_ID: String = "710982414301790216"

private fun queryFormat(size: Int? = null, animated: Boolean = false): String {
    if (size != null && (size <= 0 || (size and (size - 1)) != 0)) {
        throw DiscordBadRequestException("Image size must be a power of two")
    }
    val params = buildList {
        if (size != null) add("size=$size")
        if (animated) add("animated=true")
    }
    return if (params.isEmpty()) "" else "?${params.joinToString("&")}"
}

private fun String?.isAnimatedHash(): Boolean = this != null && startsWith("a_")

// ---- User Avatars & Banners ----

/**
 * Gets the URL of the user's avatar in PNG format, falling back to the default avatar if none is set.
 */
public fun User.pngAvatar(size: Int? = null): String {
    return if (avatarHash != null) "$discordCdn/avatars/$id/$avatarHash.png${queryFormat(size)}" else pngDefaultAvatar(size)
}

/**
 * Gets the URL of the user's avatar in JPG format, or null if there is no custom avatar.
 */
public fun User.jpgAvatar(size: Int? = null): String? {
    return avatarHash?.let { "$discordCdn/avatars/$id/$it.jpg${queryFormat(size)}" }
}

/**
 * Gets the URL of the user's avatar in WebP format, or null if there is no custom avatar.
 *
 * Set [animated] to `true` to request an animated WebP when the avatar hash is animated (`a_...`).
 */
public fun User.webpAvatar(size: Int? = null, animated: Boolean = false): String? {
    return avatarHash?.let { "$discordCdn/avatars/$id/$it.webp${queryFormat(size, animated)}" }
}

/**
 * Gets the URL of the user's avatar in AVIF format, or null if there is no custom avatar.
 *
 * Set [animated] to `true` to request an animated AVIF when the avatar hash is animated (`a_...`).
 */
public fun User.avifAvatar(size: Int? = null, animated: Boolean = false): String? {
    return avatarHash?.let { "$discordCdn/avatars/$id/$it.avif${queryFormat(size, animated)}" }
}

/**
 * Gets the URL of the user's animated avatar in GIF format, or null if the user has no animated avatar.
 */
public fun User.gifAvatar(size: Int? = null): String? {
    val hash = avatarHash
    return if (hash.isAnimatedHash()) "$discordCdn/avatars/$id/$hash.gif${queryFormat(size)}" else null
}

/**
 * Gets the URL of the user's default avatar in PNG format.
 */
public fun User.pngDefaultAvatar(size: Int? = null): String {
    val index = if (discriminator == "0") {
        ((id.toULong() shr 22) % 6uL).toString()
    } else {
        ((discriminator.toIntOrNull() ?: 0) % 5).toString()
    }
    return "$discordCdn/embed/avatars/$index.png${queryFormat(size)}"
}

/**
 * Gets the URL of the user's banner in PNG format, or null if none is set.
 */
public fun User.pngBanner(size: Int? = null): String? {
    return bannerHash?.let { "$discordCdn/banners/$id/$it.png${queryFormat(size)}" }
}

/**
 * Gets the URL of the user's banner in JPG format, or null if none is set.
 */
public fun User.jpgBanner(size: Int? = null): String? {
    return bannerHash?.let { "$discordCdn/banners/$id/$it.jpg${queryFormat(size)}" }
}

/**
 * Gets the URL of the user's banner in WebP format, or null if none is set.
 */
public fun User.webpBanner(size: Int? = null, animated: Boolean = false): String? {
    return bannerHash?.let { "$discordCdn/banners/$id/$it.webp${queryFormat(size, animated)}" }
}

/**
 * Gets the URL of the user's banner in AVIF format, or null if none is set.
 */
public fun User.avifBanner(size: Int? = null, animated: Boolean = false): String? {
    return bannerHash?.let { "$discordCdn/banners/$id/$it.avif${queryFormat(size, animated)}" }
}

/**
 * Gets the URL of the user's animated banner in GIF format, or null if no animated banner is set.
 */
public fun User.gifBanner(size: Int? = null): String? {
    val hash = bannerHash
    return if (hash.isAnimatedHash()) "$discordCdn/banners/$id/$hash.gif${queryFormat(size)}" else null
}

// ---- Avatar Decorations & Guild Tag Badges ----

public fun AvatarDecorationData.pngUrl(size: Int? = null): String =
    "$discordCdn/avatar-decoration-presets/$asset.png${queryFormat(size)}"

public fun AvatarDecorationData.jpgUrl(size: Int? = null): String =
    "$discordCdn/avatar-decoration-presets/$asset.jpg${queryFormat(size)}"

public fun AvatarDecorationData.webpUrl(size: Int? = null): String =
    "$discordCdn/avatar-decoration-presets/$asset.webp${queryFormat(size)}"

public fun AvatarDecorationData.avifUrl(size: Int? = null): String =
    "$discordCdn/avatar-decoration-presets/$asset.avif${queryFormat(size)}"

public fun User.pngAvatarDecoration(size: Int? = null): String? = avatarDecorationData?.pngUrl(size)
public fun User.jpgAvatarDecoration(size: Int? = null): String? = avatarDecorationData?.jpgUrl(size)
public fun User.webpAvatarDecoration(size: Int? = null): String? = avatarDecorationData?.webpUrl(size)
public fun User.avifAvatarDecoration(size: Int? = null): String? = avatarDecorationData?.avifUrl(size)

public fun UserPrimaryGuild.pngBadge(size: Int? = null): String? {
    val guildId = identityGuildId ?: return null
    val hash = badge ?: return null
    return "$discordCdn/guild-tag-badges/$guildId/$hash.png${queryFormat(size)}"
}

public fun UserPrimaryGuild.jpgBadge(size: Int? = null): String? {
    val guildId = identityGuildId ?: return null
    val hash = badge ?: return null
    return "$discordCdn/guild-tag-badges/$guildId/$hash.jpg${queryFormat(size)}"
}

public fun UserPrimaryGuild.webpBadge(size: Int? = null): String? {
    val guildId = identityGuildId ?: return null
    val hash = badge ?: return null
    return "$discordCdn/guild-tag-badges/$guildId/$hash.webp${queryFormat(size)}"
}

public fun UserPrimaryGuild.avifBadge(size: Int? = null): String? {
    val guildId = identityGuildId ?: return null
    val hash = badge ?: return null
    return "$discordCdn/guild-tag-badges/$guildId/$hash.avif${queryFormat(size)}"
}

// ---- Guild Member Avatars & Banners ----

/**
 * Gets the URL of a guild member's server-specific avatar in PNG format, or null if not set or [userId] is unknown.
 */
public fun GuildMember.pngAvatar(guildId: String, userId: String? = user?.id, size: Int? = null): String? {
    val uid = userId ?: return null
    val hash = avatar ?: return null
    return "$discordCdn/guilds/$guildId/users/$uid/avatars/$hash.png${queryFormat(size)}"
}

public fun GuildMember.jpgAvatar(guildId: String, userId: String? = user?.id, size: Int? = null): String? {
    val uid = userId ?: return null
    val hash = avatar ?: return null
    return "$discordCdn/guilds/$guildId/users/$uid/avatars/$hash.jpg${queryFormat(size)}"
}

public fun GuildMember.webpAvatar(
    guildId: String,
    userId: String? = user?.id,
    size: Int? = null,
    animated: Boolean = false
): String? {
    val uid = userId ?: return null
    val hash = avatar ?: return null
    return "$discordCdn/guilds/$guildId/users/$uid/avatars/$hash.webp${queryFormat(size, animated)}"
}

public fun GuildMember.avifAvatar(
    guildId: String,
    userId: String? = user?.id,
    size: Int? = null,
    animated: Boolean = false
): String? {
    val uid = userId ?: return null
    val hash = avatar ?: return null
    return "$discordCdn/guilds/$guildId/users/$uid/avatars/$hash.avif${queryFormat(size, animated)}"
}

public fun GuildMember.gifAvatar(guildId: String, userId: String? = user?.id, size: Int? = null): String? {
    val uid = userId ?: return null
    val hash = avatar
    return if (hash.isAnimatedHash()) "$discordCdn/guilds/$guildId/users/$uid/avatars/$hash.gif${queryFormat(size)}" else null
}

/**
 * Gets the URL of a guild member's server-specific banner in PNG format, or null if not set or [userId] is unknown.
 */
public fun GuildMember.pngBanner(guildId: String, userId: String? = user?.id, size: Int? = null): String? {
    val uid = userId ?: return null
    val hash = banner ?: return null
    return "$discordCdn/guilds/$guildId/users/$uid/banners/$hash.png${queryFormat(size)}"
}

public fun GuildMember.jpgBanner(guildId: String, userId: String? = user?.id, size: Int? = null): String? {
    val uid = userId ?: return null
    val hash = banner ?: return null
    return "$discordCdn/guilds/$guildId/users/$uid/banners/$hash.jpg${queryFormat(size)}"
}

public fun GuildMember.webpBanner(
    guildId: String,
    userId: String? = user?.id,
    size: Int? = null,
    animated: Boolean = false
): String? {
    val uid = userId ?: return null
    val hash = banner ?: return null
    return "$discordCdn/guilds/$guildId/users/$uid/banners/$hash.webp${queryFormat(size, animated)}"
}

public fun GuildMember.avifBanner(
    guildId: String,
    userId: String? = user?.id,
    size: Int? = null,
    animated: Boolean = false
): String? {
    val uid = userId ?: return null
    val hash = banner ?: return null
    return "$discordCdn/guilds/$guildId/users/$uid/banners/$hash.avif${queryFormat(size, animated)}"
}

public fun GuildMember.gifBanner(guildId: String, userId: String? = user?.id, size: Int? = null): String? {
    val uid = userId ?: return null
    val hash = banner
    return if (hash.isAnimatedHash()) "$discordCdn/guilds/$guildId/users/$uid/banners/$hash.gif${queryFormat(size)}" else null
}

// ---- Custom Emojis ----

/**
 * Gets the URL of the emoji in PNG format, or null if the emoji is a Unicode character.
 */
public fun Emoji.png(size: Int? = null): String? = if (!isUnicode) "$discordCdn/emojis/$id.png${queryFormat(size)}" else null

/**
 * Gets the URL of the emoji in JPG format, or null if the emoji is a Unicode character.
 */
public fun Emoji.jpg(size: Int? = null): String? = if (!isUnicode) "$discordCdn/emojis/$id.jpg${queryFormat(size)}" else null

/**
 * Gets the URL of the emoji in WebP format (recommended by Discord), or null if the emoji is a Unicode character.
 */
public fun Emoji.webp(size: Int? = null, animated: Boolean = false): String? =
    if (!isUnicode) "$discordCdn/emojis/$id.webp${queryFormat(size, animated)}" else null

/**
 * Gets the URL of the emoji in AVIF format, or null if the emoji is a Unicode character.
 */
public fun Emoji.avif(size: Int? = null, animated: Boolean = false): String? =
    if (!isUnicode) "$discordCdn/emojis/$id.avif${queryFormat(size, animated)}" else null

/**
 * Gets the URL of the emoji in GIF format, or null if the emoji is a Unicode character.
 */
public fun Emoji.gif(size: Int? = null): String? = if (!isUnicode) "$discordCdn/emojis/$id.gif${queryFormat(size)}" else null

// ---- Guild Icons, Splashes, Discovery Splashes, and Banners ----

public fun Guild.pngIcon(size: Int? = null): String? =
    iconHash?.let { "$discordCdn/icons/$id/$it.png${queryFormat(size)}" }

public fun Guild.jpgIcon(size: Int? = null): String? =
    iconHash?.let { "$discordCdn/icons/$id/$it.jpg${queryFormat(size)}" }

public fun Guild.webpIcon(size: Int? = null, animated: Boolean = false): String? =
    iconHash?.let { "$discordCdn/icons/$id/$it.webp${queryFormat(size, animated)}" }

public fun Guild.avifIcon(size: Int? = null, animated: Boolean = false): String? =
    iconHash?.let { "$discordCdn/icons/$id/$it.avif${queryFormat(size, animated)}" }

public fun Guild.gifIcon(size: Int? = null): String? {
    val hash = iconHash
    return if (hash.isAnimatedHash()) "$discordCdn/icons/$id/$hash.gif${queryFormat(size)}" else null
}

public fun Guild.pngSplash(size: Int? = null): String? =
    splashHash?.let { "$discordCdn/splashes/$id/$it.png${queryFormat(size)}" }

public fun Guild.jpgSplash(size: Int? = null): String? =
    splashHash?.let { "$discordCdn/splashes/$id/$it.jpg${queryFormat(size)}" }

public fun Guild.webpSplash(size: Int? = null): String? =
    splashHash?.let { "$discordCdn/splashes/$id/$it.webp${queryFormat(size)}" }

public fun Guild.avifSplash(size: Int? = null): String? =
    splashHash?.let { "$discordCdn/splashes/$id/$it.avif${queryFormat(size)}" }

public fun Guild.pngDiscoverySplash(size: Int? = null): String? =
    discoverySplashHash?.let { "$discordCdn/discovery-splashes/$id/$it.png${queryFormat(size)}" }

public fun Guild.jpgDiscoverySplash(size: Int? = null): String? =
    discoverySplashHash?.let { "$discordCdn/discovery-splashes/$id/$it.jpg${queryFormat(size)}" }

public fun Guild.webpDiscoverySplash(size: Int? = null): String? =
    discoverySplashHash?.let { "$discordCdn/discovery-splashes/$id/$it.webp${queryFormat(size)}" }

public fun Guild.avifDiscoverySplash(size: Int? = null): String? =
    discoverySplashHash?.let { "$discordCdn/discovery-splashes/$id/$it.avif${queryFormat(size)}" }

public fun Guild.pngBanner(size: Int? = null): String? =
    bannerHash?.let { "$discordCdn/banners/$id/$it.png${queryFormat(size)}" }

public fun Guild.jpgBanner(size: Int? = null): String? =
    bannerHash?.let { "$discordCdn/banners/$id/$it.jpg${queryFormat(size)}" }

public fun Guild.webpBanner(size: Int? = null, animated: Boolean = false): String? =
    bannerHash?.let { "$discordCdn/banners/$id/$it.webp${queryFormat(size, animated)}" }

public fun Guild.avifBanner(size: Int? = null, animated: Boolean = false): String? =
    bannerHash?.let { "$discordCdn/banners/$id/$it.avif${queryFormat(size, animated)}" }

public fun Guild.gifBanner(size: Int? = null): String? {
    val hash = bannerHash
    return if (hash.isAnimatedHash()) "$discordCdn/banners/$id/$hash.gif${queryFormat(size)}" else null
}

// ---- PartialGuild Icons, Splashes, and Banners ----

public fun PartialGuild.pngIcon(size: Int? = null): String? =
    iconHash?.let { "$discordCdn/icons/$id/$it.png${queryFormat(size)}" }

public fun PartialGuild.jpgIcon(size: Int? = null): String? =
    iconHash?.let { "$discordCdn/icons/$id/$it.jpg${queryFormat(size)}" }

public fun PartialGuild.webpIcon(size: Int? = null, animated: Boolean = false): String? =
    iconHash?.let { "$discordCdn/icons/$id/$it.webp${queryFormat(size, animated)}" }

public fun PartialGuild.avifIcon(size: Int? = null, animated: Boolean = false): String? =
    iconHash?.let { "$discordCdn/icons/$id/$it.avif${queryFormat(size, animated)}" }

public fun PartialGuild.gifIcon(size: Int? = null): String? {
    val hash = iconHash
    return if (hash.isAnimatedHash()) "$discordCdn/icons/$id/$hash.gif${queryFormat(size)}" else null
}

public fun PartialGuild.pngSplash(size: Int? = null): String? =
    splashHash?.let { "$discordCdn/splashes/$id/$it.png${queryFormat(size)}" }

public fun PartialGuild.jpgSplash(size: Int? = null): String? =
    splashHash?.let { "$discordCdn/splashes/$id/$it.jpg${queryFormat(size)}" }

public fun PartialGuild.webpSplash(size: Int? = null): String? =
    splashHash?.let { "$discordCdn/splashes/$id/$it.webp${queryFormat(size)}" }

public fun PartialGuild.avifSplash(size: Int? = null): String? =
    splashHash?.let { "$discordCdn/splashes/$id/$it.avif${queryFormat(size)}" }

public fun PartialGuild.pngBanner(size: Int? = null): String? =
    bannerHash?.let { "$discordCdn/banners/$id/$it.png${queryFormat(size)}" }

public fun PartialGuild.jpgBanner(size: Int? = null): String? =
    bannerHash?.let { "$discordCdn/banners/$id/$it.jpg${queryFormat(size)}" }

public fun PartialGuild.webpBanner(size: Int? = null, animated: Boolean = false): String? =
    bannerHash?.let { "$discordCdn/banners/$id/$it.webp${queryFormat(size, animated)}" }

public fun PartialGuild.avifBanner(size: Int? = null, animated: Boolean = false): String? =
    bannerHash?.let { "$discordCdn/banners/$id/$it.avif${queryFormat(size, animated)}" }

public fun PartialGuild.gifBanner(size: Int? = null): String? {
    val hash = bannerHash
    return if (hash.isAnimatedHash()) "$discordCdn/banners/$id/$hash.gif${queryFormat(size)}" else null
}

// ---- Role Icons ----

public fun Role.pngIcon(size: Int? = null): String? =
    iconHash?.let { "$discordCdn/role-icons/$id/$it.png${queryFormat(size)}" }

public fun Role.jpgIcon(size: Int? = null): String? =
    iconHash?.let { "$discordCdn/role-icons/$id/$it.jpg${queryFormat(size)}" }

public fun Role.webpIcon(size: Int? = null): String? =
    iconHash?.let { "$discordCdn/role-icons/$id/$it.webp${queryFormat(size)}" }

public fun Role.avifIcon(size: Int? = null): String? =
    iconHash?.let { "$discordCdn/role-icons/$id/$it.avif${queryFormat(size)}" }

// ---- Stickers & Sticker Packs ----

/**
 * Gets the CDN URL for this sticker according to its [StickerItem.formatType].
 *
 * Returns `.png` for `PNG`/`APNG`, `.json` for `LOTTIE`, and a `media.discordapp.net` `.gif` URL for `GIF`.
 */
public fun StickerItem.cdnUrl(): String? = when (formatType) {
    StickerFormat.PNG, StickerFormat.APNG -> "$discordCdn/stickers/$id.png"
    StickerFormat.LOTTIE -> "$discordCdn/stickers/$id.json"
    StickerFormat.GIF -> "$discordMedia/stickers/$id.gif"
    StickerFormat.UNKNOWN -> null
}

public fun StickerPack.pngBanner(size: Int? = null): String? =
    bannerAssetId?.let { "$discordCdn/app-assets/$STICKER_PACK_APPLICATION_ID/store/$it.png${queryFormat(size)}" }

public fun StickerPack.jpgBanner(size: Int? = null): String? =
    bannerAssetId?.let { "$discordCdn/app-assets/$STICKER_PACK_APPLICATION_ID/store/$it.jpg${queryFormat(size)}" }

public fun StickerPack.webpBanner(size: Int? = null): String? =
    bannerAssetId?.let { "$discordCdn/app-assets/$STICKER_PACK_APPLICATION_ID/store/$it.webp${queryFormat(size)}" }

public fun StickerPack.avifBanner(size: Int? = null): String? =
    bannerAssetId?.let { "$discordCdn/app-assets/$STICKER_PACK_APPLICATION_ID/store/$it.avif${queryFormat(size)}" }

// ---- Guild Scheduled Events ----

public fun GuildScheduledEvent.pngCoverImage(size: Int? = null): String? =
    imageHash?.let { "$discordCdn/guild-events/$id/$it.png${queryFormat(size)}" }

public fun GuildScheduledEvent.jpgCoverImage(size: Int? = null): String? =
    imageHash?.let { "$discordCdn/guild-events/$id/$it.jpg${queryFormat(size)}" }

public fun GuildScheduledEvent.webpCoverImage(size: Int? = null): String? =
    imageHash?.let { "$discordCdn/guild-events/$id/$it.webp${queryFormat(size)}" }

public fun GuildScheduledEvent.avifCoverImage(size: Int? = null): String? =
    imageHash?.let { "$discordCdn/guild-events/$id/$it.avif${queryFormat(size)}" }

// ---- Applications & Teams ----

public fun Application.pngIcon(size: Int? = null): String? =
    icon?.let { "$discordCdn/app-icons/$id/$it.png${queryFormat(size)}" }

public fun Application.jpgIcon(size: Int? = null): String? =
    icon?.let { "$discordCdn/app-icons/$id/$it.jpg${queryFormat(size)}" }

public fun Application.webpIcon(size: Int? = null): String? =
    icon?.let { "$discordCdn/app-icons/$id/$it.webp${queryFormat(size)}" }

public fun Application.avifIcon(size: Int? = null): String? =
    icon?.let { "$discordCdn/app-icons/$id/$it.avif${queryFormat(size)}" }

public fun Application.pngCoverImage(size: Int? = null): String? =
    coverImage?.let { "$discordCdn/app-icons/$id/$it.png${queryFormat(size)}" }

public fun Application.jpgCoverImage(size: Int? = null): String? =
    coverImage?.let { "$discordCdn/app-icons/$id/$it.jpg${queryFormat(size)}" }

public fun Application.webpCoverImage(size: Int? = null): String? =
    coverImage?.let { "$discordCdn/app-icons/$id/$it.webp${queryFormat(size)}" }

public fun Application.avifCoverImage(size: Int? = null): String? =
    coverImage?.let { "$discordCdn/app-icons/$id/$it.avif${queryFormat(size)}" }

public fun Team.pngIcon(size: Int? = null): String? =
    icon?.let { "$discordCdn/team-icons/$id/$it.png${queryFormat(size)}" }

public fun Team.jpgIcon(size: Int? = null): String? =
    icon?.let { "$discordCdn/team-icons/$id/$it.jpg${queryFormat(size)}" }

public fun Team.webpIcon(size: Int? = null): String? =
    icon?.let { "$discordCdn/team-icons/$id/$it.webp${queryFormat(size)}" }

public fun Team.avifIcon(size: Int? = null): String? =
    icon?.let { "$discordCdn/team-icons/$id/$it.avif${queryFormat(size)}" }

// ---- Soundboard Sounds ----

/**
 * Gets the CDN URL for this soundboard sound's audio file.
 */
public fun SoundboardSound.soundUrl(): String = "$discordCdn/soundboard-sounds/$soundId"
