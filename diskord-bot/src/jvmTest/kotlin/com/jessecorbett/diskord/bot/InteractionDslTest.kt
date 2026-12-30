package com.jessecorbett.diskord.bot

import com.jessecorbett.diskord.api.DiscordUserType
import com.jessecorbett.diskord.api.common.ChannelType
import com.jessecorbett.diskord.api.common.ComponentType
import com.jessecorbett.diskord.api.common.FileData
import com.jessecorbett.diskord.api.gateway.GatewayDispatchEvent
import com.jessecorbett.diskord.api.gateway.events.DiscordEvent
import com.jessecorbett.diskord.api.interaction.CommandIntegrationType
import com.jessecorbett.diskord.api.interaction.InteractionContextType
import com.jessecorbett.diskord.api.interaction.command.CommandType
import com.jessecorbett.diskord.api.interaction.command.EntryPointCommandHandlerType
import com.jessecorbett.diskord.bot.interaction.ResolvedMentionable
import com.jessecorbett.diskord.bot.message.ModalBooleanKey
import com.jessecorbett.diskord.bot.message.ModalColorKey
import com.jessecorbett.diskord.bot.message.ModalFieldKey
import com.jessecorbett.diskord.bot.message.ModalValuesKey
import com.jessecorbett.diskord.internal.client.DefaultRestClient
import com.jessecorbett.diskord.util.Colors
import com.jessecorbett.diskord.util.defaultJson
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import io.ktor.client.request.forms.MultiPartFormDataContent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.io.Buffer
import kotlinx.io.writeString
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class InteractionDslTest {

    private data class RecordedRequest(val method: HttpMethod, val path: String, val body: String)

    private fun mockRestClient(
        recorded: Channel<RecordedRequest>,
        customResponse: ((HttpMethod, String) -> Pair<HttpStatusCode, String>?)? = null
    ): DefaultRestClient {
        val engine = MockEngine { request ->
            val bodyText = (request.body as? TextContent)?.text ?: ""
            recorded.trySend(RecordedRequest(request.method, request.url.encodedPath, bodyText))
            val custom = customResponse?.invoke(request.method, request.url.encodedPath)
            if (custom != null) {
                respond(
                    content = custom.second,
                    status = custom.first,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            } else {
                respond(
                    content = "",
                    status = HttpStatusCode.NoContent,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            }
        }
        return DefaultRestClient(DiscordUserType.BOT, "test-token", engine = engine)
    }

    private fun sampleMessageJson(id: String = "msg-1", content: String = "hello"): String = """
        {
            "id": "$id",
            "channel_id": "chan-1",
            "author": {"id": "u-1", "username": "alice", "discriminator": "0", "avatar": null},
            "content": "$content",
            "timestamp": "2026-01-01T00:00:00Z",
            "edited_timestamp": null,
            "tts": false,
            "mention_everyone": false,
            "pinned": false,
            "type": 0
        }
    """.trimIndent()

    @Test
    fun testAllSlashCommandOptionTypesAndChoices(): Unit = runBlocking {
        val rootEvents = MutableSharedFlow<GatewayDispatchEvent>(extraBufferCapacity = 16)
        val recorded = Channel<RecordedRequest>(Channel.UNLIMITED)
        val result = CompletableDeferred<String>()

        val bot = buildBot("token") {
            dispatcher = Dispatchers.Default
            eventSource = rootEvents
            restClient = mockRestClient(recorded)

            interactions {
                autoSync = false
                slashCommand("full", "All option types") {
                    val str by string("str", "String") {
                        minLength = 1
                        maxLength = 50
                        choice("Alpha", "a")
                    }
                    val optStr by optionalString("opt_str", "Optional string")
                    val numInt by integer("int", "Integer") {
                        minValue = 0
                        maxValue = 100
                        choice("Ten", 10L)
                    }
                    val optInt by optionalInteger("opt_int", "Optional int")
                    val numDbl by number("num", "Number") {
                        minValue = 0.0
                        maxValue = 10.0
                        choice("Half", 0.5)
                    }
                    val optDbl by optionalNumber("opt_num", "Optional number")
                    val flag by boolean("flag", "Boolean")
                    val optFlag by optionalBoolean("opt_flag", "Optional boolean")
                    val usr by user("usr", "User")
                    val optUsr by optionalUser("opt_usr", "Optional user")
                    val chan by channel("chan", "Channel") { types(ChannelType.GUILD_TEXT) }
                    val optChan by optionalChannel("opt_chan", "Optional channel")
                    val rl by role("rl", "Role")
                    val optRl by optionalRole("opt_rl", "Optional role")
                    val ment by mentionable("ment", "Mentionable")
                    val optMent by optionalMentionable("opt_ment", "Optional mentionable")
                    val att by attachment("att", "Attachment") { fileTypes("image/png") }
                    val optAtt by optionalAttachment("opt_att", "Optional attachment")

                    handle {
                        val m = ment()
                        assertIs<ResolvedMentionable.RoleMention>(m)
                        assertNull(optStr())
                        assertNull(optInt())
                        assertNull(optDbl())
                        assertNull(optFlag())
                        assertNull(optUsr())
                        assertNull(optChan())
                        assertNull(optRl())
                        assertNull(optMent())
                        assertNull(optAtt())

                        result.complete(
                            "${str()}|${numInt()}|${numDbl()}|${flag()}|${usr().user.username}|${chan().name}|${rl().name}|${m.role.name}|${att().fileName}"
                        )
                        respond("ok")
                    }
                }
            }
        }

        bot.start()
        try {
            rootEvents.emit(
                GatewayDispatchEvent(
                    DiscordEvent.INTERACTION_CREATE,
                    defaultJson.parseToJsonElement(
                        """
                        {
                            "id": "int-1",
                            "application_id": "app-1",
                            "type": 2,
                            "token": "tok-1",
                            "version": 1,
                            "data": {
                                "id": "cmd-1",
                                "name": "full",
                                "type": 1,
                                "options": [
                                    {"type": 3, "name": "str", "value": "a"},
                                    {"type": 4, "name": "int", "value": 10},
                                    {"type": 10, "name": "num", "value": 0.5},
                                    {"type": 5, "name": "flag", "value": true},
                                    {"type": 6, "name": "usr", "value": "u-1"},
                                    {"type": 7, "name": "chan", "value": "c-1"},
                                    {"type": 8, "name": "rl", "value": "r-1"},
                                    {"type": 9, "name": "ment", "value": "r-1"},
                                    {"type": 11, "name": "att", "value": "a-1"}
                                ],
                                "resolved": {
                                    "users": {"u-1": {"id": "u-1", "username": "alice", "discriminator": "0", "avatar": null}},
                                    "channels": {"c-1": {"id": "c-1", "type": 0, "name": "general"}},
                                    "roles": {
                                        "r-1": {
                                            "id": "r-1",
                                            "name": "Mod",
                                            "color": 0,
                                            "hoist": false,
                                            "position": 1,
                                            "permissions": "0",
                                            "managed": false,
                                            "mentionable": false
                                        }
                                    },
                                    "attachments": {
                                        "a-1": {
                                            "id": "a-1",
                                            "filename": "pic.png",
                                            "size": 123,
                                            "url": "https://cdn.discordapp.com/pic.png",
                                            "proxy_url": "https://media.discordapp.net/pic.png"
                                        }
                                    }
                                }
                            }
                        }
                        """.trimIndent()
                    )
                )
            )

            assertEquals(
                "a|10|0.5|true|alice|general|Mod|Mod|pic.png",
                withTimeout(5.seconds) { result.await() }
            )
            withTimeout(5.seconds) { recorded.receive() }
        } finally {
            bot.stop()
        }
    }

    @Test
    fun testCommandGroupSubcommandAndSubgroupRouting(): Unit = runBlocking {
        val rootEvents = MutableSharedFlow<GatewayDispatchEvent>(extraBufferCapacity = 16)
        val recorded = Channel<RecordedRequest>(Channel.UNLIMITED)
        val directHit = CompletableDeferred<String>()
        val nestedHit = CompletableDeferred<String>()

        val bot = buildBot("token") {
            dispatcher = Dispatchers.Default
            eventSource = rootEvents
            restClient = mockRestClient(recorded)

            interactions {
                autoSync = false
                commandGroup("admin", "Admin tools") {
                    subcommand("status", "Server status") {
                        handle {
                            directHit.complete("status")
                            respond("up")
                        }
                    }
                    subgroup("user", "User tools") {
                        subcommand("ban", "Ban user") {
                            val reason by string("reason", "Reason") {
                                autocomplete { listOf("spam" to "Spamming") }
                            }
                            handle {
                                nestedHit.complete(reason())
                                respond("banned")
                            }
                        }
                    }
                }
            }
        }

        bot.start()
        try {
            // 1. Direct subcommand
            rootEvents.emit(
                GatewayDispatchEvent(
                    DiscordEvent.INTERACTION_CREATE,
                    defaultJson.parseToJsonElement(
                        """
                        {
                            "id": "int-sub",
                            "application_id": "app-1",
                            "type": 2,
                            "token": "tok-sub",
                            "version": 1,
                            "data": {
                                "id": "cmd-1",
                                "name": "admin",
                                "type": 1,
                                "options": [{"type": 1, "name": "status", "options": []}]
                            }
                        }
                        """.trimIndent()
                    )
                )
            )
            assertEquals("status", withTimeout(5.seconds) { directHit.await() })
            withTimeout(5.seconds) { recorded.receive() }

            // 2. Subgroup -> subcommand autocomplete
            rootEvents.emit(
                GatewayDispatchEvent(
                    DiscordEvent.INTERACTION_CREATE,
                    defaultJson.parseToJsonElement(
                        """
                        {
                            "id": "int-ac",
                            "application_id": "app-1",
                            "type": 4,
                            "token": "tok-ac",
                            "version": 1,
                            "data": {
                                "id": "cmd-1",
                                "name": "admin",
                                "type": 1,
                                "options": [{
                                    "type": 2,
                                    "name": "user",
                                    "options": [{
                                        "type": 1,
                                        "name": "ban",
                                        "options": [{"type": 3, "name": "reason", "value": "sp", "focused": true}]
                                    }]
                                }]
                            }
                        }
                        """.trimIndent()
                    )
                )
            )
            val acReq = withTimeout(5.seconds) { recorded.receive() }
            val acChoice = defaultJson.parseToJsonElement(acReq.body)
                .jsonObject["data"]!!.jsonObject["choices"]!!.jsonArray[0].jsonObject
            assertEquals("spam", acChoice["name"]!!.jsonPrimitive.content)
            assertEquals("Spamming", acChoice["value"]!!.jsonPrimitive.content)

            // 3. Subgroup -> subcommand execution
            rootEvents.emit(
                GatewayDispatchEvent(
                    DiscordEvent.INTERACTION_CREATE,
                    defaultJson.parseToJsonElement(
                        """
                        {
                            "id": "int-nested",
                            "application_id": "app-1",
                            "type": 2,
                            "token": "tok-nested",
                            "version": 1,
                            "data": {
                                "id": "cmd-1",
                                "name": "admin",
                                "type": 1,
                                "options": [{
                                    "type": 2,
                                    "name": "user",
                                    "options": [{
                                        "type": 1,
                                        "name": "ban",
                                        "options": [{"type": 3, "name": "reason", "value": "Spamming"}]
                                    }]
                                }]
                            }
                        }
                        """.trimIndent()
                    )
                )
            )
            assertEquals("Spamming", withTimeout(5.seconds) { nestedHit.await() })
            withTimeout(5.seconds) { recorded.receive() }
        } finally {
            bot.stop()
        }
    }

    @Test
    fun testUserAndMessageContextMenuCommands(): Unit = runBlocking {
        val rootEvents = MutableSharedFlow<GatewayDispatchEvent>(extraBufferCapacity = 16)
        val recorded = Channel<RecordedRequest>(Channel.UNLIMITED)
        val userTarget = CompletableDeferred<String>()
        val messageTarget = CompletableDeferred<String>()

        val bot = buildBot("token") {
            dispatcher = Dispatchers.Default
            eventSource = rootEvents
            restClient = mockRestClient(recorded)

            interactions {
                autoSync = false
                userCommand("Inspect User") {
                    handle {
                        userTarget.complete(targetUser.username)
                        respond("Inspected ${targetUser.username}")
                    }
                }
                messageCommand("Quote Message") {
                    handle {
                        messageTarget.complete(targetMessage.content)
                        respond("Quoted")
                    }
                }
            }
        }

        bot.start()
        try {
            rootEvents.emit(
                GatewayDispatchEvent(
                    DiscordEvent.INTERACTION_CREATE,
                    defaultJson.parseToJsonElement(
                        """
                        {
                            "id": "int-u",
                            "application_id": "app-1",
                            "type": 2,
                            "token": "tok-u",
                            "version": 1,
                            "data": {
                                "id": "cmd-u",
                                "name": "Inspect User",
                                "type": 2,
                                "target_id": "u-9",
                                "resolved": {
                                    "users": {"u-9": {"id": "u-9", "username": "bob", "discriminator": "0", "avatar": null}}
                                }
                            }
                        }
                        """.trimIndent()
                    )
                )
            )
            assertEquals("bob", withTimeout(5.seconds) { userTarget.await() })
            withTimeout(5.seconds) { recorded.receive() }

            rootEvents.emit(
                GatewayDispatchEvent(
                    DiscordEvent.INTERACTION_CREATE,
                    defaultJson.parseToJsonElement(
                        """
                        {
                            "id": "int-m",
                            "application_id": "app-1",
                            "type": 2,
                            "token": "tok-m",
                            "version": 1,
                            "data": {
                                "id": "cmd-m",
                                "name": "Quote Message",
                                "type": 3,
                                "target_id": "msg-42",
                                "resolved": {
                                    "messages": {"msg-42": ${sampleMessageJson("msg-42", "hello world")}}
                                }
                            }
                        }
                        """.trimIndent()
                    )
                )
            )
            assertEquals("hello world", withTimeout(5.seconds) { messageTarget.await() })
            withTimeout(5.seconds) { recorded.receive() }
        } finally {
            bot.stop()
        }
    }

    @Test
    fun testGuildAndGlobalCommandsWithSameNameDoNotCollide(): Unit = runBlocking {
        val rootEvents = MutableSharedFlow<GatewayDispatchEvent>(extraBufferCapacity = 16)
        val recorded = Channel<RecordedRequest>(Channel.UNLIMITED)
        val hits = Channel<String>(Channel.UNLIMITED)

        val bot = buildBot("token") {
            dispatcher = Dispatchers.Default
            eventSource = rootEvents
            restClient = mockRestClient(recorded)

            interactions {
                autoSync = false
                slashCommand("ping", "Global ping") {
                    handle { hits.trySend("global"); respond("global") }
                }
                guild("g-1") {
                    slashCommand("ping", "Guild 1 ping") {
                        handle { hits.trySend("g-1"); respond("g-1") }
                    }
                }
                guild("g-2") {
                    slashCommand("ping", "Guild 2 ping") {
                        handle { hits.trySend("g-2"); respond("g-2") }
                    }
                }
            }
        }

        bot.start()
        try {
            suspend fun invokePing(guildId: String?) {
                val guildJson = guildId?.let { """"guild_id": "$it",""" } ?: ""
                rootEvents.emit(
                    GatewayDispatchEvent(
                        DiscordEvent.INTERACTION_CREATE,
                        defaultJson.parseToJsonElement(
                            """
                            {
                                "id": "int-${guildId ?: "global"}",
                                "application_id": "app-1",
                                "type": 2,
                                $guildJson
                                "token": "tok",
                                "version": 1,
                                "data": {"id": "cmd-1", "name": "ping", "type": 1}
                            }
                            """.trimIndent()
                        )
                    )
                )
            }

            invokePing("g-1")
            assertEquals("g-1", withTimeout(5.seconds) { hits.receive() })
            invokePing("g-2")
            assertEquals("g-2", withTimeout(5.seconds) { hits.receive() })
            invokePing("g-other") // falls back to global
            assertEquals("global", withTimeout(5.seconds) { hits.receive() })
        } finally {
            bot.stop()
        }
    }

    @Test
    fun testComponentRoutingAndPrefixNonShadowing(): Unit = runBlocking {
        val rootEvents = MutableSharedFlow<GatewayDispatchEvent>(extraBufferCapacity = 16)
        val recorded = Channel<RecordedRequest>(Channel.UNLIMITED)
        val hits = Channel<String>(Channel.UNLIMITED)

        val bot = buildBot("token") {
            dispatcher = Dispatchers.Default
            eventSource = rootEvents
            restClient = mockRestClient(recorded)

            interactions {
                autoSync = false
                button("exact:btn") {
                    hits.trySend("exact-btn")
                    updateMessage("clicked")
                }
                buttonPrefix("shared:") {
                    hits.trySend("btn-prefix:$customId")
                    deferUpdate()
                }
                selectMenuPrefix("shared:") {
                    hits.trySend("select-prefix:$customId:${selectedValues.joinToString(",")}:${resolvedUsers.map { it.user.username }}")
                    deferUpdate()
                }
                menuActionItem("menu:act") {
                    hits.trySend("menu-action:$customId")
                    deferUpdate()
                }
            }
        }

        bot.start()
        try {
            // Exact button
            rootEvents.emit(
                GatewayDispatchEvent(
                    DiscordEvent.INTERACTION_CREATE,
                    defaultJson.parseToJsonElement(
                        """{"id":"i1","application_id":"app-1","type":3,"token":"t1","version":1,"data":{"custom_id":"exact:btn","component_type":${ComponentType.BUTTON.code}}}"""
                    )
                )
            )
            assertEquals("exact-btn", withTimeout(5.seconds) { hits.receive() })

            // Select menu sharing the exact same prefix "shared:" as buttonPrefix("shared:")
            rootEvents.emit(
                GatewayDispatchEvent(
                    DiscordEvent.INTERACTION_CREATE,
                    defaultJson.parseToJsonElement(
                        """
                        {
                            "id": "i2",
                            "application_id": "app-1",
                            "type": 3,
                            "token": "t2",
                            "version": 1,
                            "data": {
                                "custom_id": "shared:users",
                                "component_type": ${ComponentType.USER_SELECT.code},
                                "values": ["u-1"],
                                "resolved": {
                                    "users": {"u-1": {"id": "u-1", "username": "carol", "discriminator": "0", "avatar": null}}
                                }
                            }
                        }
                        """.trimIndent()
                    )
                )
            )
            assertEquals("select-prefix:shared:users:u-1:[carol]", withTimeout(5.seconds) { hits.receive() })

            // Overflow Menu Action Item
            rootEvents.emit(
                GatewayDispatchEvent(
                    DiscordEvent.INTERACTION_CREATE,
                    defaultJson.parseToJsonElement(
                        """{"id":"i3","application_id":"app-1","type":3,"token":"t3","version":1,"data":{"custom_id":"menu:act","component_type":${ComponentType.MENU_ACTION_ITEM.code}}}"""
                    )
                )
            )
            assertEquals("menu-action:menu:act", withTimeout(5.seconds) { hits.receive() })
        } finally {
            bot.stop()
        }
    }

    @Test
    fun testV2ModalHandlersAndTypedFieldResponses(): Unit = runBlocking {
        val rootEvents = MutableSharedFlow<GatewayDispatchEvent>(extraBufferCapacity = 16)
        val recorded = Channel<RecordedRequest>(Channel.UNLIMITED)
        val oneShotResult = CompletableDeferred<String>()
        val staticModalResult = CompletableDeferred<String>()

        val bot = buildBot("token") {
            dispatcher = Dispatchers.Default
            eventSource = rootEvents
            restClient = mockRestClient(recorded)

            interactions {
                autoSync = false
                button("open:v2modal") {
                    lateinit var nameKey: ModalFieldKey
                    lateinit var priorityKey: ModalFieldKey
                    lateinit var tagsKey: ModalValuesKey
                    lateinit var filesKey: ModalValuesKey
                    lateinit var agreeKey: ModalBooleanKey
                    lateinit var colorKey: ModalColorKey

                    showModal("v2:oneshot", "V2 Form", onSubmit = {
                        oneShotResult.complete(
                            "${this[nameKey]}|${this[priorityKey]}|${this[tagsKey]}|${this[filesKey]}|${this[agreeKey]}|${this[colorKey]}|${resolvedAttachments(filesKey.customId).map { it.fileName }}"
                        )
                        respond("done", ephemeral = true)
                    }) {
                        text("Fill out the form below")
                        nameKey = shortText("name", "Name")
                        priorityKey = radioGroup("priority", "Priority") {
                            option("High", "high")
                            option("Low", "low")
                        }
                        tagsKey = checkboxGroup("tags", "Tags") {
                            option("Bug", "bug")
                            option("Docs", "docs")
                        }
                        filesKey = fileUpload("files", "Attachments")
                        agreeKey = checkbox("agree", "Agree to terms", default = true)
                        colorKey = colorPicker("color", "Accent Color", default = Colors.BLUE)
                    }
                }

                modalPrefix("static:") {
                    staticModalResult.complete("$customId:${textValue("bio")}")
                    updateMessage("Updated from modal")
                }
            }
        }

        bot.start()
        try {
            // Open V2 modal
            rootEvents.emit(
                GatewayDispatchEvent(
                    DiscordEvent.INTERACTION_CREATE,
                    defaultJson.parseToJsonElement(
                        """{"id":"i-btn","application_id":"app-1","type":3,"token":"t-btn","version":1,"data":{"custom_id":"open:v2modal","component_type":2}}"""
                    )
                )
            )
            val openReq = withTimeout(5.seconds) { recorded.receive() }
            val modalComps = defaultJson.parseToJsonElement(openReq.body)
                .jsonObject["data"]!!.jsonObject["components"]!!.jsonArray
            assertEquals(10, modalComps[0].jsonObject["type"]!!.jsonPrimitive.content.toInt()) // TextDisplay
            assertEquals(18, modalComps[1].jsonObject["type"]!!.jsonPrimitive.content.toInt()) // Label

            // Submit V2 modal with LabelResponse wrapping each field
            rootEvents.emit(
                GatewayDispatchEvent(
                    DiscordEvent.INTERACTION_CREATE,
                    defaultJson.parseToJsonElement(
                        """
                        {
                            "id": "i-sub",
                            "application_id": "app-1",
                            "type": 5,
                            "token": "t-sub",
                            "version": 1,
                            "data": {
                                "custom_id": "v2:oneshot",
                                "components": [
                                    {"type": 10},
                                    {"type": 18, "component": {"type": 4, "custom_id": "name", "value": "Jesse"}},
                                    {"type": 18, "component": {"type": 21, "custom_id": "priority", "value": "high"}},
                                    {"type": 18, "component": {"type": 22, "custom_id": "tags", "values": ["bug", "docs"]}},
                                    {"type": 18, "component": {"type": 19, "custom_id": "files", "values": ["att-1"]}},
                                    {"type": 18, "component": {"type": 23, "custom_id": "agree", "value": true}},
                                    {"type": 18, "component": {"type": 28, "custom_id": "color", "value": 255}}
                                ],
                                "resolved": {
                                    "attachments": {
                                        "att-1": {
                                            "id": "att-1",
                                            "filename": "log.txt",
                                            "size": 42,
                                            "url": "https://cdn.discordapp.com/log.txt",
                                            "proxy_url": "https://media.discordapp.net/log.txt"
                                        }
                                    }
                                }
                            }
                        }
                        """.trimIndent()
                    )
                )
            )
            assertEquals(
                "Jesse|high|[bug, docs]|[att-1]|true|255|[log.txt]",
                withTimeout(5.seconds) { oneShotResult.await() }
            )
            withTimeout(5.seconds) { recorded.receive() }

            // Static prefix modal
            rootEvents.emit(
                GatewayDispatchEvent(
                    DiscordEvent.INTERACTION_CREATE,
                    defaultJson.parseToJsonElement(
                        """
                        {
                            "id": "i-static",
                            "application_id": "app-1",
                            "type": 5,
                            "token": "t-static",
                            "version": 1,
                            "data": {
                                "custom_id": "static:profile",
                                "components": [
                                    {"type": 18, "component": {"type": 4, "custom_id": "bio", "value": "Kotlin dev"}}
                                ]
                            }
                        }
                        """.trimIndent()
                    )
                )
            )
            assertEquals("static:profile:Kotlin dev", withTimeout(5.seconds) { staticModalResult.await() })
            withTimeout(5.seconds) { recorded.receive() }
        } finally {
            bot.stop()
        }
    }

    @Test
    fun testResponderLifecyclePingDeferEditFollowUpDeleteAndAutoSync(): Unit = runBlocking {
        val rootEvents = MutableSharedFlow<GatewayDispatchEvent>(extraBufferCapacity = 16)
        val recorded = Channel<RecordedRequest>(Channel.UNLIMITED)
        val done = CompletableDeferred<Unit>()

        val rest = mockRestClient(recorded) { method, path ->
            when {
                method == HttpMethod.Get && path.endsWith("/applications/@me") ->
                    HttpStatusCode.OK to """{"id":"app-99","name":"TestApp"}"""
                method == HttpMethod.Get && path.endsWith("/applications/app-99/commands") ->
                    HttpStatusCode.OK to "[]"
                method == HttpMethod.Post && path.endsWith("/applications/app-99/commands") ->
                    HttpStatusCode.OK to """{"id":"cmd-99","type":1,"application_id":"app-99","name":"slow","description":"Slow cmd","version":"1"}"""
                method == HttpMethod.Patch && path.endsWith("/messages/@original") ->
                    HttpStatusCode.OK to sampleMessageJson("msg-orig", "edited")
                method == HttpMethod.Post && path.endsWith("/webhooks/app-99/tok-slow") ->
                    HttpStatusCode.OK to sampleMessageJson("msg-fu", "follow up")
                else -> null
            }
        }

        val bot = buildBot("token") {
            dispatcher = Dispatchers.Default
            eventSource = rootEvents
            restClient = rest

            interactions {
                autoSync = true
                slashCommand("slow", "Slow cmd") {
                    handle {
                        defer(ephemeral = true)
                        assertTrue(isAcknowledged)
                        editOriginal("Working done")
                        followUp("Extra info", ephemeral = true)
                        deleteOriginal()
                        done.complete(Unit)
                    }
                }
            }
        }

        bot.start()
        try {
            // AutoSync requests: GET /applications/@me, GET commands, POST command
            val appReq = withTimeout(5.seconds) { recorded.receive() }
            assertTrue(appReq.path.endsWith("/applications/@me"))
            val listReq = withTimeout(5.seconds) { recorded.receive() }
            assertEquals(HttpMethod.Get, listReq.method)
            val createReq = withTimeout(5.seconds) { recorded.receive() }
            assertEquals(HttpMethod.Post, createReq.method)

            // InteractionPing -> Pong (type 1)
            rootEvents.emit(
                GatewayDispatchEvent(
                    DiscordEvent.INTERACTION_CREATE,
                    defaultJson.parseToJsonElement(
                        """{"id":"i-ping","application_id":"app-99","type":1,"token":"tok-ping","version":1}"""
                    )
                )
            )
            val pongReq = withTimeout(5.seconds) { recorded.receive() }
            assertEquals(1, defaultJson.parseToJsonElement(pongReq.body).jsonObject["type"]!!.jsonPrimitive.content.toInt())

            // Defer -> Edit -> FollowUp -> Delete
            rootEvents.emit(
                GatewayDispatchEvent(
                    DiscordEvent.INTERACTION_CREATE,
                    defaultJson.parseToJsonElement(
                        """{"id":"i-slow","application_id":"app-99","type":2,"token":"tok-slow","version":1,"data":{"id":"cmd-99","name":"slow","type":1}}"""
                    )
                )
            )
            withTimeout(5.seconds) { done.await() }
            val deferReq = withTimeout(5.seconds) { recorded.receive() }
            val editReq = withTimeout(5.seconds) { recorded.receive() }
            val followUpReq = withTimeout(5.seconds) { recorded.receive() }
            val deleteReq = withTimeout(5.seconds) { recorded.receive() }

            assertEquals(5, defaultJson.parseToJsonElement(deferReq.body).jsonObject["type"]!!.jsonPrimitive.content.toInt())
            assertEquals(HttpMethod.Patch, editReq.method)
            assertEquals(HttpMethod.Post, followUpReq.method)
            assertEquals(HttpMethod.Delete, deleteReq.method)
        } finally {
            bot.stop()
        }
    }

    @Test
    fun testCommandMetadataAutoSyncGlobalScopeMultipartAndBotEventsHelpers(): Unit = runBlocking {
        val rootEvents = MutableSharedFlow<GatewayDispatchEvent>(extraBufferCapacity = 16)
        val isMultipartChannel = Channel<Boolean>(Channel.UNLIMITED)
        val replySent = CompletableDeferred<String>()

        val engine = MockEngine { request ->
            val path = request.url.encodedPath
            isMultipartChannel.trySend(request.body is MultiPartFormDataContent)
            if (request.method == HttpMethod.Post && path.endsWith("/channels/chan-1/messages")) {
                replySent.complete((request.body as? TextContent)?.text ?: "")
                respond(
                    content = sampleMessageJson("msg-reply", "pong"),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            } else {
                respond(
                    content = "",
                    status = HttpStatusCode.NoContent,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            }
        }
        val rest = DefaultRestClient(DiscordUserType.BOT, "test-token", engine = engine)

        val bot = buildBot("token") {
            dispatcher = Dispatchers.Default
            eventSource = rootEvents
            restClient = rest

            events {
                on(messageCreate) { msg ->
                    if (msg.content == "!ping") {
                        msg.reply("Pong!")
                    }
                }
            }

            interactions {
                autoSync = true
                slashCommand("upload", "Upload file") {
                    contexts = setOf(InteractionContextType.GUILD, InteractionContextType.BOT_DM)
                    integrationTypes = setOf(CommandIntegrationType.GUILD, CommandIntegrationType.USER)
                    localizedNames = mapOf("es-ES" to "subir")
                    localizedDescriptions = mapOf("es-ES" to "Subir archivo")
                    nsfw = true
                    handle {
                        respond {
                            text("Here is your file")
                            file(FileData(Buffer().apply { writeString("data") }, "hello.txt", "text/plain"))
                        }
                    }
                }
            }
        }

        // Verify metadata and syncGlobalScope = true when autoSync = true
        val declared = bot.interactions.declaration.globalCommands.single()
        assertEquals(setOf(InteractionContextType.GUILD, InteractionContextType.BOT_DM), declared.contexts)
        assertEquals(setOf(CommandIntegrationType.GUILD, CommandIntegrationType.USER), declared.integrationTypes)
        assertEquals(mapOf("es-ES" to "subir"), declared.localizedNames)
        assertEquals(mapOf("es-ES" to "Subir archivo"), declared.localizedDescriptions)
        assertTrue(declared.nsfw)
        assertTrue(bot.interactions.declaration.syncGlobalScope)

        // Verify syncGlobalScope = true even with 0 global commands when autoSync = true
        val emptyGlobalBot = buildBot("token") {
            restClient = rest
            interactions { autoSync = true }
        }
        assertTrue(emptyGlobalBot.interactions.declaration.syncGlobalScope)

        // Verify BotEvents.Message.reply and multipart interaction response
        bot.events.activate()
        try {
            rootEvents.emit(
                GatewayDispatchEvent(
                    DiscordEvent.MESSAGE_CREATE,
                    defaultJson.parseToJsonElement(sampleMessageJson("msg-1", "!ping"))
                )
            )
            val replyBody = withTimeout(5.seconds) { replySent.await() }
            assertTrue(replyBody.contains("Pong!"))
            assertEquals(false, withTimeout(5.seconds) { isMultipartChannel.receive() })

            rootEvents.emit(
                GatewayDispatchEvent(
                    DiscordEvent.INTERACTION_CREATE,
                    defaultJson.parseToJsonElement(
                        """{"id":"i-up","application_id":"app-1","type":2,"token":"tok-up","version":1,"data":{"id":"c-1","name":"upload","type":1}}"""
                    )
                )
            )
            assertEquals(true, withTimeout(5.seconds) { isMultipartChannel.receive() })
        } finally {
            bot.events.stop()
        }
    }

    @Test
    fun testPrimaryEntryPointLaunchActivityAndWithResponse(): Unit = runBlocking {
        val rootEvents = MutableSharedFlow<GatewayDispatchEvent>(extraBufferCapacity = 16)
        val recorded = Channel<RecordedRequest>(Channel.UNLIMITED)
        val entryHandled = CompletableDeferred<String>()
        val responseId = CompletableDeferred<String>()

        val engine = MockEngine { request ->
            val bodyText = (request.body as? TextContent)?.text ?: ""
            val pathAndQuery = request.url.encodedPathAndQuery
            recorded.trySend(RecordedRequest(request.method, pathAndQuery, bodyText))
            if (pathAndQuery.contains("with_response=true")) {
                respond(
                    content = """{"interaction":{"id":"i-with","type":2,"response_message_id":"msg-99"},"resource":{"type":4,"activity_instance":{"id":"act-42"}}}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            } else {
                respond("", HttpStatusCode.NoContent)
            }
        }
        val rest = DefaultRestClient(DiscordUserType.BOT, "test-token", engine = engine)

        val bot = buildBot("token") {
            dispatcher = Dispatchers.Default
            eventSource = rootEvents
            restClient = rest

            interactions {
                autoSync = false
                primaryEntryPointCommand("launch", "Launch the activity") {
                    handlerType = EntryPointCommandHandlerType.APP_HANDLER
                    handle {
                        val cb = launchActivityWithResponse()
                        entryHandled.complete(cb.resource?.activityInstance?.id ?: "none")
                    }
                }
                slashCommand("echo-resp", "Respond with callback response") {
                    handle {
                        val cb = respondWithResponse("Hello!", ephemeral = true)
                        responseId.complete(cb.interaction.responseMessageId ?: "none")
                    }
                }
            }
        }

        val entryDecl = bot.interactions.declaration.globalCommands.first { it.name == "launch" }
        assertEquals(CommandType.PrimaryEntryPoint, entryDecl.type)
        assertEquals(EntryPointCommandHandlerType.APP_HANDLER, entryDecl.handler)

        bot.start()
        try {
            rootEvents.emit(
                GatewayDispatchEvent(
                    DiscordEvent.INTERACTION_CREATE,
                    defaultJson.parseToJsonElement(
                        """{"id":"i-entry","application_id":"app-1","type":2,"token":"t-entry","version":1,"data":{"id":"c-entry","name":"launch","type":4}}"""
                    )
                )
            )
            assertEquals("act-42", withTimeout(5.seconds) { entryHandled.await() })
            val launchReq = withTimeout(5.seconds) { recorded.receive() }
            assertTrue(launchReq.path.contains("with_response=true"))
            assertEquals(12, defaultJson.parseToJsonElement(launchReq.body).jsonObject["type"]!!.jsonPrimitive.content.toInt())

            rootEvents.emit(
                GatewayDispatchEvent(
                    DiscordEvent.INTERACTION_CREATE,
                    defaultJson.parseToJsonElement(
                        """{"id":"i-with","application_id":"app-1","type":2,"token":"t-with","version":1,"data":{"id":"c-echo","name":"echo-resp","type":1}}"""
                    )
                )
            )
            assertEquals("msg-99", withTimeout(5.seconds) { responseId.await() })
            val respReq = withTimeout(5.seconds) { recorded.receive() }
            assertTrue(respReq.path.contains("with_response=true"))
        } finally {
            bot.stop()
        }
    }
}
