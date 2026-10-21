package com.jessecorbett.diskord.internal

import com.jessecorbett.diskord.api.common.ButtonStyle
import com.jessecorbett.diskord.api.common.ChannelType
import com.jessecorbett.diskord.api.common.TextInputStyle
import com.jessecorbett.diskord.api.common.VerificationLevel
import com.jessecorbett.diskord.util.defaultJson
import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertEquals

class CodeEnumTest {

    @Serializable(with = DummyEnumSerializer::class)
    enum class DummyEnum(override val code: Int) : CodeEnum {
        UNKNOWN(-1),
        FIRST(1),
        SECOND(2)
    }

    class DummyEnumSerializer : CodeEnumSerializer<DummyEnum>(DummyEnum.UNKNOWN, DummyEnum.values())

    @Test
    fun testCodeEnumDeserializationKnown() {
        assertEquals(DummyEnum.FIRST, defaultJson.decodeFromString(DummyEnum.serializer(), "1"))
        assertEquals(DummyEnum.SECOND, defaultJson.decodeFromString(DummyEnum.serializer(), "2"))
    }

    @Test
    fun testCodeEnumDeserializationFallbackToUnknown() {
        assertEquals(DummyEnum.UNKNOWN, defaultJson.decodeFromString(DummyEnum.serializer(), "999"))
        assertEquals(DummyEnum.UNKNOWN, defaultJson.decodeFromString(DummyEnum.serializer(), "-5"))
    }

    @Test
    fun testCodeEnumSerialization() {
        assertEquals("1", defaultJson.encodeToString(DummyEnum.serializer(), DummyEnum.FIRST))
        assertEquals("2", defaultJson.encodeToString(DummyEnum.serializer(), DummyEnum.SECOND))
        assertEquals("-1", defaultJson.encodeToString(DummyEnum.serializer(), DummyEnum.UNKNOWN))
    }

    @Test
    fun testBuiltInEnumsRoundTripAndFallback() {
        // ButtonStyle
        assertEquals(ButtonStyle.Primary, defaultJson.decodeFromString(ButtonStyle.serializer(), "1"))
        assertEquals(ButtonStyle.UNKNOWN, defaultJson.decodeFromString(ButtonStyle.serializer(), "42"))
        assertEquals("1", defaultJson.encodeToString(ButtonStyle.serializer(), ButtonStyle.Primary))

        // TextInputStyle
        assertEquals(TextInputStyle.Paragraph, defaultJson.decodeFromString(TextInputStyle.serializer(), "2"))
        assertEquals(TextInputStyle.UNKNOWN, defaultJson.decodeFromString(TextInputStyle.serializer(), "100"))

        // ChannelType
        assertEquals(ChannelType.GUILD_TEXT, defaultJson.decodeFromString(ChannelType.serializer(), "0"))
        assertEquals(ChannelType.GUILD_VOICE, defaultJson.decodeFromString(ChannelType.serializer(), "2"))
        assertEquals(ChannelType.UNKNOWN, defaultJson.decodeFromString(ChannelType.serializer(), "999"))

        // VerificationLevel
        assertEquals(VerificationLevel.NONE, defaultJson.decodeFromString(VerificationLevel.serializer(), "0"))
        assertEquals(VerificationLevel.UNKNOWN, defaultJson.decodeFromString(VerificationLevel.serializer(), "77"))
    }
}
