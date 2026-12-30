package com.jessecorbett.diskord.api.common

import com.jessecorbett.diskord.api.interaction.CommandInteractionOptionResponse
import com.jessecorbett.diskord.api.interaction.IntegerResponse
import com.jessecorbett.diskord.api.interaction.NumberResponse
import com.jessecorbett.diskord.util.defaultJson
import com.jessecorbett.diskord.util.omitNullsJson
import kotlinx.io.Buffer
import kotlinx.io.writeString
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReviewBugFixesModelTest {

    @Test
    fun givenDefaultStyleTextInputAndMenuActionItem_whenSerializedWithOmitNulls_thenStyleIsAlwaysEncoded() {
        // Given
        val textInput = TextInput(customId = "bio", style = TextInputStyle.Short)
        val menuItem = MenuActionItem(customId = "act:1", label = "Edit", style = MenuActionItemStyle.DEFAULT)

        // When
        val textInputJson = omitNullsJson.parseToJsonElement(omitNullsJson.encodeToString(MessageComponent.serializer(), textInput)).jsonObject
        val menuItemJson = omitNullsJson.parseToJsonElement(omitNullsJson.encodeToString(MessageComponent.serializer(), menuItem)).jsonObject

        // Then
        assertEquals("1", textInputJson["style"]?.jsonPrimitive?.content)
        assertEquals("1", menuItemJson["style"]?.jsonPrimitive?.content)
    }

    @Test
    fun givenPartialOrEmptyAutocompleteOptionValues_whenDeserialized_thenNoExceptionIsThrown() {
        // Given
        val emptyInt = """{"name":"count","type":4,"value":"","focused":true}"""
        val partialMinusInt = """{"name":"count","type":4,"value":"-","focused":true}"""
        val validInt = """{"name":"count","type":4,"value":42,"focused":true}"""
        val partialNumber = """{"name":"price","type":10,"value":"1.","focused":true}"""
        val invalidNumber = """{"name":"price","type":10,"value":"abc","focused":true}"""
        val validNumber = """{"name":"price","type":10,"value":3.5,"focused":true}"""

        // When
        val r1 = defaultJson.decodeFromString<CommandInteractionOptionResponse>(emptyInt)
        val r2 = defaultJson.decodeFromString<CommandInteractionOptionResponse>(partialMinusInt)
        val r3 = defaultJson.decodeFromString<CommandInteractionOptionResponse>(validInt)
        val r4 = defaultJson.decodeFromString<CommandInteractionOptionResponse>(partialNumber)
        val r5 = defaultJson.decodeFromString<CommandInteractionOptionResponse>(invalidNumber)
        val r6 = defaultJson.decodeFromString<CommandInteractionOptionResponse>(validNumber)

        // Then
        assertNull(assertIs<IntegerResponse>(r1).value)
        assertNull(assertIs<IntegerResponse>(r2).value)
        assertEquals(42L, assertIs<IntegerResponse>(r3).value)
        assertEquals(1.0, assertIs<NumberResponse>(r4).value)
        assertNull(assertIs<NumberResponse>(r5).value)
        assertEquals(3.5, assertIs<NumberResponse>(r6).value)
    }

    @Test
    fun givenAdministratorPermissions_whenCheckingSubPermissions_thenContainsReturnsTrue() {
        // Given
        val admin = Permissions.of(Permission.ADMINISTRATOR)
        val required = Permissions.of(Permission.SEND_MESSAGES, Permission.MANAGE_CHANNELS)

        // When / Then
        assertTrue(Permission.SEND_MESSAGES in admin)
        assertTrue(required in admin)
    }

    @Test
    fun givenPartialUserWithoutAvatarField_whenDeserialized_thenAvatarHashDefaultsToNull() {
        // Given
        val raw = """{"id":"123","username":"alice","discriminator":"0"}"""

        // When
        val user = defaultJson.decodeFromString<User>(raw)

        // Then
        assertEquals("alice", user.username)
        assertNull(user.avatarHash)
    }

    @Test
    fun givenSourceBackedFileData_whenReadMultipleTimes_thenBytesAreReplayable() {
        // Given
        val source = Buffer().apply { writeString("hello retry") }
        val fileData = FileData(source, "hello.txt", "text/plain")

        // When
        val firstRead = fileData.readBytesReplayable().decodeToString()
        val secondRead = fileData.readBytesReplayable().decodeToString()

        // Then
        assertEquals("hello retry", firstRead)
        assertEquals("hello retry", secondRead)
    }
}
