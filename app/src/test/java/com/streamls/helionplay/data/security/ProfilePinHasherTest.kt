package com.streamls.helionplay.data.security

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ProfilePinHasherTest {
    @Test
    fun `hash verifies only the original pin`() {
        val hash = ProfilePinHasher.hash("1234".toCharArray())

        assertTrue(ProfilePinHasher.verify("1234".toCharArray(), hash))
        assertFalse(ProfilePinHasher.verify("4321".toCharArray(), hash))
    }

    @Test
    fun `equal pins use different salts`() {
        val first = ProfilePinHasher.hash("9876".toCharArray())
        val second = ProfilePinHasher.hash("9876".toCharArray())

        assertNotEquals(first, second)
        assertTrue(ProfilePinHasher.verify("9876".toCharArray(), first))
        assertTrue(ProfilePinHasher.verify("9876".toCharArray(), second))
    }

    @Test
    fun `malformed hashes fail closed`() {
        assertFalse(ProfilePinHasher.verify("1234".toCharArray(), "invalid"))
        assertFalse(ProfilePinHasher.verify("1234".toCharArray(), "pbkdf2_sha256\$1\$x\$y"))
    }
}
