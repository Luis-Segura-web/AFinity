package com.streamls.helionplay.data.backup

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class IptvBackupCodecTest {
    private val payload = IptvBackupPayload(
        createdAt = 1234L,
        accounts = emptyList(), addresses = emptyList(), profiles = emptyList(),
        profileItems = emptyList(), customLists = emptyList(), customListItems = emptyList(),
        parentalSettings = emptyList(), parentalCategories = emptyList(), parentalSchedules = emptyList(),
        credentials = listOf(IptvBackupCredential("account", "https://portal", "user", "secret")),
    )

    @Test fun roundTripPreservesPayload() {
        val password = "strong-password".toCharArray()
        val encrypted = IptvBackupCodec.encrypt(payload, password)
        assertEquals(payload, IptvBackupCodec.decrypt(encrypted, password))
    }

    @Test fun encryptionUsesFreshSaltAndIv() {
        val password = "strong-password".toCharArray()
        val first = IptvBackupCodec.encrypt(payload, password)
        val second = IptvBackupCodec.encrypt(payload, password)
        assertNotEquals(first.toList(), second.toList())
        assertEquals(payload, IptvBackupCodec.decrypt(first, password))
        assertEquals(payload, IptvBackupCodec.decrypt(second, password))
    }

    @Test fun wrongPasswordAndTamperingAreRejected() {
        val encrypted = IptvBackupCodec.encrypt(payload, "strong-password".toCharArray())
        assertFailsWith<InvalidIptvBackupException> {
            IptvBackupCodec.decrypt(encrypted, "wrong-password".toCharArray())
        }
        encrypted[encrypted.lastIndex] = (encrypted.last() + 1).toByte()
        assertFailsWith<InvalidIptvBackupException> {
            IptvBackupCodec.decrypt(encrypted, "strong-password".toCharArray())
        }
    }

    @Test fun headerIsVersionedAndDoesNotExposeCredentials() {
        val encrypted = IptvBackupCodec.encrypt(payload, "strong-password".toCharArray())
        assertContentEquals("HELIONBK".encodeToByteArray(), encrypted.copyOfRange(0, 8))
        assertEquals(1, encrypted[8].toInt())
        val raw = encrypted.decodeToString()
        assertEquals(false, raw.contains("secret"))
        assertEquals(false, raw.contains("portal"))
    }
}
