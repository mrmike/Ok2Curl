package com.moczul.sample.modifier

import com.moczul.ok2curl.Header
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BasicAuthorizationHeaderModifierTest {

    private val base64Decoder = Base64Decoder { encoded ->
        assertEquals("bWFjaWVrOnRham5laGFzbG8xMjM=", encoded)
        "maciej:tajnehaslo123"
    }

    private val headerModifier = BasicAuthorizationHeaderModifier(base64Decoder)

    @Test
    fun `basic authorization header should match modifier`() {
        val header = Header("Authorization", "Basic bWFjaWVrOnRham5laGFzbG8xMjM=")

        assertTrue(headerModifier.matches(header))
    }

    @Test
    fun `non basic authorization header should not match modifier`() {
        val header = Header("Authorization", "Non basic header value")

        assertFalse(headerModifier.matches(header))
    }

    @Test
    fun `modifier should return header with decoded value`() {
        val header = Header("Authorization", "Basic bWFjaWVrOnRham5laGFzbG8xMjM=")

        val modifiedHeader = headerModifier.modify(header)

        val expectedHeader = Header(name = "Authorization", value = "maciej:tajnehaslo123")
        assertEquals(expectedHeader, modifiedHeader)
    }
}
