package com.jessecorbett.diskord.bot.interaction

import com.jessecorbett.diskord.DiskordDsl
import com.jessecorbett.diskord.api.common.Attachment
import com.jessecorbett.diskord.api.common.ChannelType
import com.jessecorbett.diskord.api.common.PartialChannel
import com.jessecorbett.diskord.api.common.PartialMember
import com.jessecorbett.diskord.api.common.Role
import com.jessecorbett.diskord.api.common.User
import com.jessecorbett.diskord.api.interaction.AttachmentResponse
import com.jessecorbett.diskord.api.interaction.BooleanResponse
import com.jessecorbett.diskord.api.interaction.ChannelResponse
import com.jessecorbett.diskord.api.interaction.CommandInteractionDataResolved
import com.jessecorbett.diskord.api.interaction.CommandInteractionOptionResponse
import com.jessecorbett.diskord.api.interaction.IntegerResponse
import com.jessecorbett.diskord.api.interaction.MentionableResponse
import com.jessecorbett.diskord.api.interaction.NumberResponse
import com.jessecorbett.diskord.api.interaction.RoleResponse
import com.jessecorbett.diskord.api.interaction.StringResponse
import com.jessecorbett.diskord.api.interaction.UserResponse
import com.jessecorbett.diskord.api.interaction.command.CommandOption
import kotlinx.serialization.json.JsonPrimitive
import kotlin.experimental.ExperimentalTypeInference
import kotlin.jvm.JvmName
import kotlin.properties.ReadOnlyProperty
import kotlin.reflect.KProperty

/**
 * A user resolved from an interaction option, paired with their optional guild [member] data.
 */
public data class ResolvedUser(
    public val user: User,
    public val member: PartialMember? = null
)

/**
 * A mentionable entity resolved from a Mentionable command option.
 */
public sealed class ResolvedMentionable {
    public data class UserMention(public val user: ResolvedUser) : ResolvedMentionable()
    public data class RoleMention(public val role: Role) : ResolvedMentionable()
}

/**
 * Holds the runtime option responses and resolved entities for the current command or autocomplete invocation.
 */
public class OptionInvocationData(
    public val options: Map<String, CommandInteractionOptionResponse>,
    public val resolved: CommandInteractionDataResolved?
)

/**
 * A typed option reference declared inside a slash command or subcommand builder.
 *
 * Inside a command `handle { ... }` or `autocomplete { ... }` block, read its value via `option()` or
 * `this[option]` after declaring it with delegate syntax (`val text by string("text", "...")`).
 */
public class CommandOptionRef<T> internal constructor(
    public val name: String,
    internal val extractor: (OptionInvocationData) -> T
) {
    public operator fun getValue(thisRef: Any?, property: KProperty<*>): CommandOptionRef<T> = this
}

/**
 * Convenience delegate wrapper so option properties can be declared cleanly as:
 * ```kotlin
 * val text by string("text", "Text to repeat")
 * handle {
 *     respond("Echo: ${text()}")
 * }
 * ```
 */
public class OptionDelegateProvider<T> internal constructor(
    private val ref: CommandOptionRef<T>
) {
    public operator fun provideDelegate(thisRef: Any?, property: KProperty<*>): ReadOnlyProperty<Any?, CommandOptionRef<T>> {
        return ReadOnlyProperty { _, _ -> ref }
    }
}

/**
 * Marker interface for contexts that carry [OptionInvocationData] (command handlers and autocomplete handlers),
 * enabling `option()` and `this[option]` syntax.
 */
public interface OptionAwareContext {
    public val optionData: OptionInvocationData

    public operator fun <T> CommandOptionRef<T>.invoke(): T = extractor(optionData)

    public operator fun <T> get(option: CommandOptionRef<T>): T = option.extractor(optionData)
}

@DiskordDsl
@OptIn(ExperimentalTypeInference::class)
public class StringOptionConfig {
    public var minLength: Int? = null
    public var maxLength: Int? = null
    public var localizedNames: Map<String, String> = emptyMap()
    public var localizedDescriptions: Map<String, String> = emptyMap()
    internal val choices: MutableList<CommandOption.CommandOptionChoice> = mutableListOf()
    internal var autocompleteHandler: (suspend AutocompleteContext<String>.() -> Unit)? = null

    public fun choice(name: String, value: String = name, localizedNames: Map<String, String> = emptyMap()) {
        choices += CommandOption.CommandOptionChoice(name = name, value = JsonPrimitive(value), localizedNames = localizedNames)
    }

    @OverloadResolutionByLambdaReturnType
    @JvmName("autocompleteList")
    public fun autocomplete(handler: suspend AutocompleteContext<String>.() -> List<String>?) {
        autocompleteHandler = {
            sendChoices((handler() ?: emptyList()).map { it to it })
        }
    }

    @OverloadResolutionByLambdaReturnType
    @JvmName("autocompleteSingle")
    public fun autocomplete(handler: suspend AutocompleteContext<String>.() -> String?) {
        autocompleteHandler = {
            val value = handler()
            sendChoices(if (value != null) listOf(value to value) else emptyList())
        }
    }

    @OverloadResolutionByLambdaReturnType
    @JvmName("autocompletePairs")
    public fun autocomplete(handler: suspend AutocompleteContext<String>.() -> List<Pair<String, String>>?) {
        autocompleteHandler = {
            sendChoices(handler() ?: emptyList())
        }
    }

    @OverloadResolutionByLambdaReturnType
    @JvmName("autocompleteSinglePair")
    public fun autocomplete(handler: suspend AutocompleteContext<String>.() -> Pair<String, String>?) {
        autocompleteHandler = {
            sendChoices(listOfNotNull(handler()))
        }
    }
}

@DiskordDsl
@OptIn(ExperimentalTypeInference::class)
public class IntegerOptionConfig {
    public var minValue: Long? = null
    public var maxValue: Long? = null
    public var localizedNames: Map<String, String> = emptyMap()
    public var localizedDescriptions: Map<String, String> = emptyMap()
    internal val choices: MutableList<CommandOption.CommandOptionChoice> = mutableListOf()
    internal var autocompleteHandler: (suspend AutocompleteContext<Long>.() -> Unit)? = null

    public fun choice(name: String, value: Long, localizedNames: Map<String, String> = emptyMap()) {
        choices += CommandOption.CommandOptionChoice(name = name, value = JsonPrimitive(value), localizedNames = localizedNames)
    }

    @OverloadResolutionByLambdaReturnType
    @JvmName("autocompleteList")
    public fun autocomplete(handler: suspend AutocompleteContext<Long>.() -> List<Long>?) {
        autocompleteHandler = {
            sendChoices((handler() ?: emptyList()).map { it.toString() to it })
        }
    }

    @OverloadResolutionByLambdaReturnType
    @JvmName("autocompleteSingle")
    public fun autocomplete(handler: suspend AutocompleteContext<Long>.() -> Long?) {
        autocompleteHandler = {
            val value = handler()
            sendChoices(if (value != null) listOf(value.toString() to value) else emptyList())
        }
    }

    @OverloadResolutionByLambdaReturnType
    @JvmName("autocompletePairs")
    public fun autocomplete(handler: suspend AutocompleteContext<Long>.() -> List<Pair<String, Long>>?) {
        autocompleteHandler = {
            sendChoices(handler() ?: emptyList())
        }
    }

    @OverloadResolutionByLambdaReturnType
    @JvmName("autocompleteSinglePair")
    public fun autocomplete(handler: suspend AutocompleteContext<Long>.() -> Pair<String, Long>?) {
        autocompleteHandler = {
            sendChoices(listOfNotNull(handler()))
        }
    }
}

@DiskordDsl
@OptIn(ExperimentalTypeInference::class)
public class NumberOptionConfig {
    public var minValue: Double? = null
    public var maxValue: Double? = null
    public var localizedNames: Map<String, String> = emptyMap()
    public var localizedDescriptions: Map<String, String> = emptyMap()
    internal val choices: MutableList<CommandOption.CommandOptionChoice> = mutableListOf()
    internal var autocompleteHandler: (suspend AutocompleteContext<Double>.() -> Unit)? = null

    public fun choice(name: String, value: Double, localizedNames: Map<String, String> = emptyMap()) {
        choices += CommandOption.CommandOptionChoice(name = name, value = JsonPrimitive(value), localizedNames = localizedNames)
    }

    @OverloadResolutionByLambdaReturnType
    @JvmName("autocompleteList")
    public fun autocomplete(handler: suspend AutocompleteContext<Double>.() -> List<Double>?) {
        autocompleteHandler = {
            sendChoices((handler() ?: emptyList()).map { it.toString() to it })
        }
    }

    @OverloadResolutionByLambdaReturnType
    @JvmName("autocompleteSingle")
    public fun autocomplete(handler: suspend AutocompleteContext<Double>.() -> Double?) {
        autocompleteHandler = {
            val value = handler()
            sendChoices(if (value != null) listOf(value.toString() to value) else emptyList())
        }
    }

    @OverloadResolutionByLambdaReturnType
    @JvmName("autocompletePairs")
    public fun autocomplete(handler: suspend AutocompleteContext<Double>.() -> List<Pair<String, Double>>?) {
        autocompleteHandler = {
            sendChoices(handler() ?: emptyList())
        }
    }

    @OverloadResolutionByLambdaReturnType
    @JvmName("autocompleteSinglePair")
    public fun autocomplete(handler: suspend AutocompleteContext<Double>.() -> Pair<String, Double>?) {
        autocompleteHandler = {
            sendChoices(listOfNotNull(handler()))
        }
    }
}

@DiskordDsl
public class ChannelOptionConfig {
    public var localizedNames: Map<String, String> = emptyMap()
    public var localizedDescriptions: Map<String, String> = emptyMap()
    internal val channelTypes: MutableList<ChannelType> = mutableListOf()

    public fun types(vararg types: ChannelType) {
        channelTypes += types
    }
}

@DiskordDsl
public class AttachmentOptionConfig {
    public var localizedNames: Map<String, String> = emptyMap()
    public var localizedDescriptions: Map<String, String> = emptyMap()
    internal val fileTypes: MutableList<String> = mutableListOf()

    public fun fileTypes(vararg types: String) {
        fileTypes += types
    }
}

/**
 * Shared typed option declaration API mixed into slash commands and subcommands.
 */
@DiskordDsl
public abstract class OptionDeclaringBuilder {
    internal val declaredOptions: MutableList<CommandOption> = mutableListOf()
    internal val autocompleteHandlers: MutableMap<String, suspend (AutocompleteContext<Any?>) -> Unit> = mutableMapOf()

    public fun string(
        name: String,
        description: String,
        configure: StringOptionConfig.() -> Unit = {}
    ): OptionDelegateProvider<String> = registerString(name, description, required = true, configure) { data ->
        (data.options[name] as? StringResponse)?.value
            ?: error("Required string option '$name' was missing from interaction payload")
    }

    public fun optionalString(
        name: String,
        description: String,
        configure: StringOptionConfig.() -> Unit = {}
    ): OptionDelegateProvider<String?> = registerString(name, description, required = false, configure) { data ->
        (data.options[name] as? StringResponse)?.value
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> registerString(
        name: String,
        description: String,
        required: Boolean,
        configure: StringOptionConfig.() -> Unit,
        extractor: (OptionInvocationData) -> T
    ): OptionDelegateProvider<T> {
        val cfg = StringOptionConfig().apply(configure)
        declaredOptions += CommandOption.fromOption(
            CommandOption.StringOption(
                name = name,
                localizedNames = cfg.localizedNames,
                description = description,
                localizedDescriptions = cfg.localizedDescriptions,
                required = required,
                choices = cfg.choices.toList(),
                autocomplete = cfg.autocompleteHandler != null,
                minLength = cfg.minLength,
                maxLength = cfg.maxLength
            )
        )
        cfg.autocompleteHandler?.let { handler ->
            autocompleteHandlers[name] = { ctx -> handler(ctx as AutocompleteContext<String>) }
        }
        return OptionDelegateProvider(CommandOptionRef(name, extractor))
    }

    public fun integer(
        name: String,
        description: String,
        configure: IntegerOptionConfig.() -> Unit = {}
    ): OptionDelegateProvider<Long> = registerInteger(name, description, required = true, configure) { data ->
        (data.options[name] as? IntegerResponse)?.value
            ?: error("Required integer option '$name' was missing from interaction payload")
    }

    public fun optionalInteger(
        name: String,
        description: String,
        configure: IntegerOptionConfig.() -> Unit = {}
    ): OptionDelegateProvider<Long?> = registerInteger(name, description, required = false, configure) { data ->
        (data.options[name] as? IntegerResponse)?.value
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> registerInteger(
        name: String,
        description: String,
        required: Boolean,
        configure: IntegerOptionConfig.() -> Unit,
        extractor: (OptionInvocationData) -> T
    ): OptionDelegateProvider<T> {
        val cfg = IntegerOptionConfig().apply(configure)
        declaredOptions += CommandOption.fromOption(
            CommandOption.IntegerOption(
                name = name,
                localizedNames = cfg.localizedNames,
                description = description,
                localizedDescriptions = cfg.localizedDescriptions,
                required = required,
                choices = cfg.choices.toList(),
                autocomplete = cfg.autocompleteHandler != null,
                minValue = cfg.minValue,
                maxValue = cfg.maxValue
            )
        )
        cfg.autocompleteHandler?.let { handler ->
            autocompleteHandlers[name] = { ctx -> handler(ctx as AutocompleteContext<Long>) }
        }
        return OptionDelegateProvider(CommandOptionRef(name, extractor))
    }

    public fun number(
        name: String,
        description: String,
        configure: NumberOptionConfig.() -> Unit = {}
    ): OptionDelegateProvider<Double> = registerNumber(name, description, required = true, configure) { data ->
        (data.options[name] as? NumberResponse)?.value
            ?: error("Required number option '$name' was missing from interaction payload")
    }

    public fun optionalNumber(
        name: String,
        description: String,
        configure: NumberOptionConfig.() -> Unit = {}
    ): OptionDelegateProvider<Double?> = registerNumber(name, description, required = false, configure) { data ->
        (data.options[name] as? NumberResponse)?.value
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> registerNumber(
        name: String,
        description: String,
        required: Boolean,
        configure: NumberOptionConfig.() -> Unit,
        extractor: (OptionInvocationData) -> T
    ): OptionDelegateProvider<T> {
        val cfg = NumberOptionConfig().apply(configure)
        declaredOptions += CommandOption.fromOption(
            CommandOption.NumberOption(
                name = name,
                localizedNames = cfg.localizedNames,
                description = description,
                localizedDescriptions = cfg.localizedDescriptions,
                required = required,
                choices = cfg.choices.toList(),
                autocomplete = cfg.autocompleteHandler != null,
                minValue = cfg.minValue,
                maxValue = cfg.maxValue
            )
        )
        cfg.autocompleteHandler?.let { handler ->
            autocompleteHandlers[name] = { ctx -> handler(ctx as AutocompleteContext<Double>) }
        }
        return OptionDelegateProvider(CommandOptionRef(name, extractor))
    }

    public fun boolean(name: String, description: String): OptionDelegateProvider<Boolean> {
        declaredOptions += CommandOption.fromOption(
            CommandOption.BooleanOption(name = name, description = description, required = true)
        )
        return OptionDelegateProvider(
            CommandOptionRef(name) { data ->
                (data.options[name] as? BooleanResponse)?.value
                    ?: error("Required boolean option '$name' was missing from interaction payload")
            }
        )
    }

    public fun optionalBoolean(name: String, description: String): OptionDelegateProvider<Boolean?> {
        declaredOptions += CommandOption.fromOption(
            CommandOption.BooleanOption(name = name, description = description, required = false)
        )
        return OptionDelegateProvider(
            CommandOptionRef(name) { data -> (data.options[name] as? BooleanResponse)?.value }
        )
    }

    public fun user(name: String, description: String): OptionDelegateProvider<ResolvedUser> {
        declaredOptions += CommandOption.fromOption(
            CommandOption.UserOption(name = name, description = description, required = true)
        )
        return OptionDelegateProvider(
            CommandOptionRef(name) { data ->
                resolveUser(data, name)
                    ?: error("Required user option '$name' could not be resolved")
            }
        )
    }

    public fun optionalUser(name: String, description: String): OptionDelegateProvider<ResolvedUser?> {
        declaredOptions += CommandOption.fromOption(
            CommandOption.UserOption(name = name, description = description, required = false)
        )
        return OptionDelegateProvider(CommandOptionRef(name) { data -> resolveUser(data, name) })
    }

    public fun channel(
        name: String,
        description: String,
        configure: ChannelOptionConfig.() -> Unit = {}
    ): OptionDelegateProvider<PartialChannel> {
        val cfg = ChannelOptionConfig().apply(configure)
        declaredOptions += CommandOption.fromOption(
            CommandOption.ChannelOption(
                name = name,
                localizedNames = cfg.localizedNames,
                description = description,
                localizedDescriptions = cfg.localizedDescriptions,
                required = true,
                channelTypes = cfg.channelTypes.toList()
            )
        )
        return OptionDelegateProvider(
            CommandOptionRef(name) { data ->
                val id = (data.options[name] as? ChannelResponse)?.value
                id?.let { data.resolved?.channels?.get(it) }
                    ?: error("Required channel option '$name' could not be resolved")
            }
        )
    }

    public fun optionalChannel(
        name: String,
        description: String,
        configure: ChannelOptionConfig.() -> Unit = {}
    ): OptionDelegateProvider<PartialChannel?> {
        val cfg = ChannelOptionConfig().apply(configure)
        declaredOptions += CommandOption.fromOption(
            CommandOption.ChannelOption(
                name = name,
                localizedNames = cfg.localizedNames,
                description = description,
                localizedDescriptions = cfg.localizedDescriptions,
                required = false,
                channelTypes = cfg.channelTypes.toList()
            )
        )
        return OptionDelegateProvider(
            CommandOptionRef(name) { data ->
                val id = (data.options[name] as? ChannelResponse)?.value
                id?.let { data.resolved?.channels?.get(it) }
            }
        )
    }

    public fun role(name: String, description: String): OptionDelegateProvider<Role> {
        declaredOptions += CommandOption.fromOption(
            CommandOption.RoleOption(name = name, description = description, required = true)
        )
        return OptionDelegateProvider(
            CommandOptionRef(name) { data ->
                val id = (data.options[name] as? RoleResponse)?.value
                id?.let { data.resolved?.roles?.get(it) }
                    ?: error("Required role option '$name' could not be resolved")
            }
        )
    }

    public fun optionalRole(name: String, description: String): OptionDelegateProvider<Role?> {
        declaredOptions += CommandOption.fromOption(
            CommandOption.RoleOption(name = name, description = description, required = false)
        )
        return OptionDelegateProvider(
            CommandOptionRef(name) { data ->
                val id = (data.options[name] as? RoleResponse)?.value
                id?.let { data.resolved?.roles?.get(it) }
            }
        )
    }

    public fun mentionable(name: String, description: String): OptionDelegateProvider<ResolvedMentionable> {
        declaredOptions += CommandOption.fromOption(
            CommandOption.MentionableOption(name = name, description = description, required = true)
        )
        return OptionDelegateProvider(
            CommandOptionRef(name) { data ->
                resolveMentionable(data, name)
                    ?: error("Required mentionable option '$name' could not be resolved")
            }
        )
    }

    public fun optionalMentionable(name: String, description: String): OptionDelegateProvider<ResolvedMentionable?> {
        declaredOptions += CommandOption.fromOption(
            CommandOption.MentionableOption(name = name, description = description, required = false)
        )
        return OptionDelegateProvider(CommandOptionRef(name) { data -> resolveMentionable(data, name) })
    }

    public fun attachment(
        name: String,
        description: String,
        configure: AttachmentOptionConfig.() -> Unit = {}
    ): OptionDelegateProvider<Attachment> {
        val cfg = AttachmentOptionConfig().apply(configure)
        declaredOptions += CommandOption.fromOption(
            CommandOption.AttachmentOption(
                name = name,
                localizedNames = cfg.localizedNames,
                description = description,
                localizedDescriptions = cfg.localizedDescriptions,
                required = true,
                fileTypes = cfg.fileTypes.takeIf { it.isNotEmpty() }
            )
        )
        return OptionDelegateProvider(
            CommandOptionRef(name) { data ->
                val id = (data.options[name] as? AttachmentResponse)?.value
                id?.let { data.resolved?.attachments?.get(it) }
                    ?: error("Required attachment option '$name' could not be resolved")
            }
        )
    }

    public fun optionalAttachment(
        name: String,
        description: String,
        configure: AttachmentOptionConfig.() -> Unit = {}
    ): OptionDelegateProvider<Attachment?> {
        val cfg = AttachmentOptionConfig().apply(configure)
        declaredOptions += CommandOption.fromOption(
            CommandOption.AttachmentOption(
                name = name,
                localizedNames = cfg.localizedNames,
                description = description,
                localizedDescriptions = cfg.localizedDescriptions,
                required = false,
                fileTypes = cfg.fileTypes.takeIf { it.isNotEmpty() }
            )
        )
        return OptionDelegateProvider(
            CommandOptionRef(name) { data ->
                val id = (data.options[name] as? AttachmentResponse)?.value
                id?.let { data.resolved?.attachments?.get(it) }
            }
        )
    }

    private fun resolveUser(data: OptionInvocationData, name: String): ResolvedUser? {
        val id = (data.options[name] as? UserResponse)?.value ?: return null
        val user = data.resolved?.users?.get(id) ?: return null
        return ResolvedUser(user = user, member = data.resolved.members[id])
    }

    private fun resolveMentionable(data: OptionInvocationData, name: String): ResolvedMentionable? {
        val id = (data.options[name] as? MentionableResponse)?.value ?: return null
        val user = data.resolved?.users?.get(id)
        if (user != null) {
            return ResolvedMentionable.UserMention(ResolvedUser(user, data.resolved.members[id]))
        }
        val role = data.resolved?.roles?.get(id)
        if (role != null) {
            return ResolvedMentionable.RoleMention(role)
        }
        return null
    }
}
