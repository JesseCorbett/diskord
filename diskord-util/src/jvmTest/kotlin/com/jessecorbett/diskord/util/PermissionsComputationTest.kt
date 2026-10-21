package com.jessecorbett.diskord.util

import com.jessecorbett.diskord.api.common.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PermissionsComputationTest {

    private fun createGuild(
        ownerId: String = "owner_123",
        permissions: Permissions? = null,
        roles: List<Role> = emptyList()
    ): Guild = Guild(
        id = "guild_123",
        name = "Test Guild",
        iconHash = null,
        splashHash = null,
        discoverySplashHash = null,
        ownerId = ownerId,
        afkChannelId = null,
        afkTimeoutSeconds = 300,
        verificationLevel = VerificationLevel.NONE,
        defaultMessageNotificationLevel = NotificationsLevel.ALL_MESSAGES,
        explicitContentFilterLevel = ExplicitContentFilterLevel.DISABLED,
        roles = roles,
        emojis = emptyList(),
        features = emptyList(),
        mfaLevel = MFALevel.NONE,
        owningApplicationId = null,
        systemMessageChannelId = null,
        systemChannelFlags = SystemChannelFlags.NONE,
        rulesChannelId = null,
        vanityCodeUrl = null,
        description = null,
        bannerHash = null,
        premiumType = GuildPremiumType.NONE,
        preferredLocale = "en-US",
        publicUpdatesChannelId = null,
        nsfwLevel = GuildNSFWLevel.DEFAULT,
        permissions = permissions
    )

    private fun createChannel(overwrites: List<Overwrite> = emptyList()): GuildTextChannel = GuildTextChannel(
        id = "channel_123",
        guildId = "guild_123",
        position = 0,
        permissionOverwrites = overwrites,
        name = "general",
        lastMessageId = null
    )

    private fun createMember(userId: String = "user_123", roleIds: List<String> = emptyList()): GuildMember = GuildMember(
        user = User(
            id = userId,
            username = "tester",
            discriminator = "0001",
            avatarHash = null
        ),
        roleIds = roleIds,
        joinedAt = "2024-01-01T00:00:00Z"
    )

    private fun createRole(id: String, name: String, permissions: Permissions = Permissions.NONE): Role = Role(
        id = id,
        name = name,
        color = 0,
        isUserListPinned = false,
        position = 1,
        permissions = permissions,
        isManagedByIntegration = false,
        isMentionable = false
    )

    @Test
    fun testGuildOwnerHasAllPermissions() {
        val guild = createGuild(ownerId = "owner_123", permissions = Permissions.NONE)
        val member = createMember(userId = "owner_123")
        val channel = createChannel()

        val computed = computePermissions(member, channel, guild)
        assertEquals(Permissions.ALL, computed)
    }

    @Test
    fun testAdministratorBypassesChannelOverwrites() {
        val adminRole = createRole("role_admin", "Admin", Permissions.of(Permission.ADMINISTRATOR))
        val guild = createGuild(
            ownerId = "other_user",
            permissions = Permissions.of(Permission.ADMINISTRATOR),
            roles = listOf(adminRole)
        )
        val member = createMember(userId = "user_123", roleIds = listOf("role_admin"))
        // Overwrite denies everything
        val channel = createChannel(
            overwrites = listOf(
                Overwrite("user_123", OverwriteType.MEMBER, Permissions.NONE, Permissions.ALL)
            )
        )

        val computed = computePermissions(member, channel, guild)
        assertEquals(Permissions.ALL, computed)
    }

    @Test
    fun testBasePermissionsWithoutOverwrites() {
        val base = Permissions.of(Permission.VIEW_CHANNEL, Permission.SEND_MESSAGES)
        val guild = createGuild(ownerId = "other_user", permissions = base)
        val member = createMember(userId = "user_123")
        val channel = createChannel(overwrites = emptyList())

        val computed = computePermissions(member, channel, guild)
        assertTrue(Permission.VIEW_CHANNEL in computed)
        assertTrue(Permission.SEND_MESSAGES in computed)
        assertFalse(Permission.MANAGE_MESSAGES in computed)
    }

    @Test
    fun testEveryoneRoleOverwriteApplies() {
        val base = Permissions.of(Permission.VIEW_CHANNEL, Permission.SEND_MESSAGES)
        val everyoneRole = createRole("guild_123", "@everyone")
        val guild = createGuild(ownerId = "other_user", permissions = base, roles = listOf(everyoneRole))
        val member = createMember(userId = "user_123")

        val channel = createChannel(
            overwrites = listOf(
                Overwrite(
                    id = "guild_123",
                    type = OverwriteType.ROLE,
                    allowed = Permissions.of(Permission.EMBED_LINKS),
                    denied = Permissions.of(Permission.SEND_MESSAGES)
                )
            )
        )

        val computed = computePermissions(member, channel, guild)
        assertTrue(Permission.VIEW_CHANNEL in computed)
        assertTrue(Permission.EMBED_LINKS in computed)
        assertFalse(Permission.SEND_MESSAGES in computed)
    }

    @Test
    fun testMemberOverwriteOverridesRoleDeny() {
        val base = Permissions.of(Permission.VIEW_CHANNEL)
        val everyoneRole = createRole("guild_123", "@everyone")
        val guild = createGuild(ownerId = "other_user", permissions = base, roles = listOf(everyoneRole))
        val member = createMember(userId = "user_123")

        val channel = createChannel(
            overwrites = listOf(
                // @everyone denies SEND_MESSAGES
                Overwrite(
                    id = "guild_123",
                    type = OverwriteType.ROLE,
                    allowed = Permissions.NONE,
                    denied = Permissions.of(Permission.SEND_MESSAGES)
                ),
                // Specific user is allowed SEND_MESSAGES
                Overwrite(
                    id = "user_123",
                    type = OverwriteType.MEMBER,
                    allowed = Permissions.of(Permission.SEND_MESSAGES),
                    denied = Permissions.NONE
                )
            )
        )

        val computed = computePermissions(member, channel, guild)
        assertTrue(Permission.VIEW_CHANNEL in computed)
        assertTrue(Permission.SEND_MESSAGES in computed)
    }
}
