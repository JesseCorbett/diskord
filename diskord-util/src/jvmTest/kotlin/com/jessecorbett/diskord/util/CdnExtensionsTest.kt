package com.jessecorbett.diskord.util

import com.jessecorbett.diskord.api.common.Application
import com.jessecorbett.diskord.api.common.AvatarDecorationData
import com.jessecorbett.diskord.api.common.Emoji
import com.jessecorbett.diskord.api.common.Guild
import com.jessecorbett.diskord.api.common.GuildMember
import com.jessecorbett.diskord.api.common.PartialSticker
import com.jessecorbett.diskord.api.common.Permissions
import com.jessecorbett.diskord.api.common.Role
import com.jessecorbett.diskord.api.common.StickerFormat
import com.jessecorbett.diskord.api.common.StickerPack
import com.jessecorbett.diskord.api.common.Team
import com.jessecorbett.diskord.api.common.User
import com.jessecorbett.diskord.api.common.UserPrimaryGuild
import com.jessecorbett.diskord.api.event.GuildScheduledEvent
import com.jessecorbett.diskord.api.event.GuildScheduledEventEntityType
import com.jessecorbett.diskord.api.event.GuildScheduledEventPrivacyLevel
import com.jessecorbett.diskord.api.event.GuildScheduledEventStatus
import com.jessecorbett.diskord.api.exceptions.DiscordBadRequestException
import com.jessecorbett.diskord.api.global.PartialGuild
import com.jessecorbett.diskord.api.soundboard.SoundboardSound
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class CdnExtensionsTest {

    @Test
    fun testDefaultAvatarPomeloUser() {
        val user = User(
            id = "80351110224678912",
            username = "jesse",
            discriminator = "0",
            avatarHash = null
        )

        val expectedIndex = ((80351110224678912uL shr 22) % 6uL).toString()
        assertEquals("https://cdn.discordapp.com/embed/avatars/$expectedIndex.png", user.pngDefaultAvatar())
    }

    @Test
    fun testDefaultAvatarLegacyUser() {
        val user = User(
            id = "12345",
            username = "jesse",
            discriminator = "1337",
            avatarHash = null
        )

        val expectedIndex = (1337 % 5).toString() // "2"
        assertEquals("https://cdn.discordapp.com/embed/avatars/$expectedIndex.png", user.pngDefaultAvatar())
    }

    @Test
    fun testCustomAvatarFormatsAndAnimatedGifFix() {
        val staticUser = User(
            id = "10001",
            username = "test",
            discriminator = "0",
            avatarHash = "abcdef123456"
        )

        assertEquals("https://cdn.discordapp.com/avatars/10001/abcdef123456.png", staticUser.pngAvatar())
        assertEquals("https://cdn.discordapp.com/avatars/10001/abcdef123456.jpg", staticUser.jpgAvatar())
        assertEquals("https://cdn.discordapp.com/avatars/10001/abcdef123456.webp", staticUser.webpAvatar())
        assertEquals("https://cdn.discordapp.com/avatars/10001/abcdef123456.avif", staticUser.avifAvatar())
        assertNull(staticUser.gifAvatar())
        assertEquals("https://cdn.discordapp.com/avatars/10001/abcdef123456.png?size=512", staticUser.pngAvatar(512))

        val animatedUser = staticUser.copy(avatarHash = "a_abcdef123456")
        assertEquals("https://cdn.discordapp.com/avatars/10001/a_abcdef123456.gif", animatedUser.gifAvatar())
        assertEquals(
            "https://cdn.discordapp.com/avatars/10001/a_abcdef123456.avif?size=256&animated=true",
            animatedUser.avifAvatar(size = 256, animated = true)
        )
        assertEquals(
            "https://cdn.discordapp.com/avatars/10001/a_abcdef123456.webp?animated=true",
            animatedUser.webpAvatar(animated = true)
        )
    }

    @Test
    fun testUserBannerDecorationAndGuildTagBadge() {
        val user = User(
            id = "10001",
            username = "test",
            discriminator = "0",
            avatarHash = null,
            bannerHash = "a_banner99",
            avatarDecorationData = AvatarDecorationData(asset = "v2_deco_123"),
            primaryGuild = UserPrimaryGuild(identityGuildId = "555", badge = "badge_hash")
        )

        assertEquals("https://cdn.discordapp.com/banners/10001/a_banner99.png", user.pngBanner())
        assertEquals("https://cdn.discordapp.com/banners/10001/a_banner99.avif?animated=true", user.avifBanner(animated = true))
        assertEquals("https://cdn.discordapp.com/banners/10001/a_banner99.gif", user.gifBanner())
        assertEquals("https://cdn.discordapp.com/avatar-decoration-presets/v2_deco_123.png", user.pngAvatarDecoration())
        assertEquals("https://cdn.discordapp.com/avatar-decoration-presets/v2_deco_123.avif?size=128", user.avifAvatarDecoration(128))
        assertEquals("https://cdn.discordapp.com/guild-tag-badges/555/badge_hash.webp", user.primaryGuild?.webpBadge())
    }

    @Test
    fun testGuildMemberAvatarAndBanner() {
        val member = GuildMember(
            user = User(id = "42", username = "m", discriminator = "0", avatarHash = null),
            avatar = "a_mem_av",
            banner = "mem_ban",
            roleIds = emptyList()
        )

        assertEquals("https://cdn.discordapp.com/guilds/999/users/42/avatars/a_mem_av.avif?animated=true", member.avifAvatar("999", animated = true))
        assertEquals("https://cdn.discordapp.com/guilds/999/users/42/avatars/a_mem_av.gif", member.gifAvatar("999"))
        assertEquals("https://cdn.discordapp.com/guilds/999/users/42/banners/mem_ban.png", member.pngBanner("999"))
        assertNull(member.gifBanner("999"))
    }

    @Test
    fun testSizeValidationMustBePowerOfTwo() {
        val user = User(
            id = "10001",
            username = "test",
            discriminator = "0",
            avatarHash = "hash"
        )

        user.pngAvatar(16)
        user.pngAvatar(128)
        user.pngAvatar(1024)

        assertFailsWith<DiscordBadRequestException> { user.pngAvatar(0) }
        assertFailsWith<DiscordBadRequestException> { user.pngAvatar(-1) }
        assertFailsWith<DiscordBadRequestException> { user.pngAvatar(33) }
        assertFailsWith<DiscordBadRequestException> { user.pngAvatar(500) }
    }

    @Test
    fun testEmojiRoleStickerEventAppTeamAndSoundboardCdnUrls() {
        val unicodeEmoji = Emoji(id = null, name = "🔥")
        assertNull(unicodeEmoji.png())
        assertNull(unicodeEmoji.avif())

        val customEmoji = Emoji(id = "987654", name = "diskord")
        assertEquals("https://cdn.discordapp.com/emojis/987654.png", customEmoji.png())
        assertEquals("https://cdn.discordapp.com/emojis/987654.png?size=64", customEmoji.png(64))
        assertEquals("https://cdn.discordapp.com/emojis/987654.webp?animated=true", customEmoji.webp(animated = true))
        assertEquals("https://cdn.discordapp.com/emojis/987654.avif?size=128&animated=true", customEmoji.avif(128, animated = true))

        val partialGuild = PartialGuild(id = "11", name = "g", iconHash = "a_ico", splashHash = "spl", bannerHash = "ban")
        assertEquals("https://cdn.discordapp.com/icons/11/a_ico.gif", partialGuild.gifIcon())
        assertEquals("https://cdn.discordapp.com/splashes/11/spl.avif", partialGuild.avifSplash())
        assertEquals("https://cdn.discordapp.com/banners/11/ban.webp", partialGuild.webpBanner())

        val role = Role(
            id = "22",
            name = "Mod",
            color = 0,
            isUserListPinned = false,
            iconHash = "r_ico",
            position = 1,
            permissions = Permissions.NONE,
            isManagedByIntegration = false,
            isMentionable = false
        )
        assertEquals("https://cdn.discordapp.com/role-icons/22/r_ico.avif", role.avifIcon())

        assertEquals(
            "https://cdn.discordapp.com/stickers/1.png",
            PartialSticker(id = "1", name = "s1", formatType = StickerFormat.PNG).cdnUrl()
        )
        assertEquals(
            "https://cdn.discordapp.com/stickers/2.json",
            PartialSticker(id = "2", name = "s2", formatType = StickerFormat.LOTTIE).cdnUrl()
        )
        assertEquals(
            "https://media.discordapp.net/stickers/3.gif",
            PartialSticker(id = "3", name = "s3", formatType = StickerFormat.GIF).cdnUrl()
        )

        val pack = StickerPack(id = "p1", stickers = emptyList(), name = "Pack", skuId = "sku", description = "d", bannerAssetId = "asset9")
        assertEquals("https://cdn.discordapp.com/app-assets/710982414301790216/store/asset9.avif", pack.avifBanner())

        val event = GuildScheduledEvent(
            id = "ev1",
            guildId = "11",
            name = "Launch",
            scheduledStartTime = "2026-12-30T00:00:00Z",
            privacyLevel = GuildScheduledEventPrivacyLevel.GUILD_ONLY,
            status = GuildScheduledEventStatus.SCHEDULED,
            entityType = GuildScheduledEventEntityType.EXTERNAL,
            imageHash = "ev_img"
        )
        assertEquals("https://cdn.discordapp.com/guild-events/ev1/ev_img.webp?size=512", event.webpCoverImage(512))

        val app = Application(id = "app1", name = "Diskord", icon = "app_ico", coverImage = "app_cov")
        assertEquals("https://cdn.discordapp.com/app-icons/app1/app_ico.png", app.pngIcon())
        assertEquals("https://cdn.discordapp.com/app-icons/app1/app_cov.avif", app.avifCoverImage())

        val team = Team(icon = "t_ico", id = "t1", members = emptyList(), name = "Team", ownerUserId = "u1")
        assertEquals("https://cdn.discordapp.com/team-icons/t1/t_ico.webp", team.webpIcon())

        val sound = SoundboardSound(name = "airhorn", soundId = "snd1", volume = 1.0, available = true)
        assertEquals("https://cdn.discordapp.com/soundboard-sounds/snd1", sound.soundUrl())
    }
}
