package com.streamls.helionplay.data.backup

import com.streamls.helionplay.data.models.iptv.IptvAccount
import com.streamls.helionplay.data.models.iptv.IptvAccountAddress
import com.streamls.helionplay.data.models.iptv.IptvCustomList
import com.streamls.helionplay.data.models.iptv.IptvCustomListItem
import com.streamls.helionplay.data.models.iptv.IptvParentalCategory
import com.streamls.helionplay.data.models.iptv.IptvParentalSchedule
import com.streamls.helionplay.data.models.iptv.IptvParentalSettings
import com.streamls.helionplay.data.models.iptv.IptvProfile
import com.streamls.helionplay.data.models.iptv.IptvProfileItem
import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class IptvBackupCredential(
    val accountId: String,
    val address: String,
    val username: String,
    val password: String,
)

@Serializable
data class IptvBackupPayload(
    val formatVersion: Int = 1,
    val createdAt: Long,
    val accounts: List<IptvAccount>,
    val addresses: List<IptvAccountAddress>,
    val profiles: List<IptvProfile>,
    val profileItems: List<IptvProfileItem>,
    val customLists: List<IptvCustomList>,
    val customListItems: List<IptvCustomListItem>,
    val parentalSettings: List<IptvParentalSettings>,
    val parentalCategories: List<IptvParentalCategory>,
    val parentalSchedules: List<IptvParentalSchedule>,
    val credentials: List<IptvBackupCredential> = emptyList(),
)

class InvalidIptvBackupException(message: String, cause: Throwable? = null) :
    IllegalArgumentException(message, cause)

object IptvBackupCodec {
    private val magic = byteArrayOf(0x48, 0x45, 0x4c, 0x49, 0x4f, 0x4e, 0x42, 0x4b) // HELIONBK
    private const val envelopeVersion: Byte = 1
    private const val saltLength = 16
    private const val ivLength = 12
    private const val keyLengthBits = 256
    private const val iterations = 310_000
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = false }

    fun encrypt(payload: IptvBackupPayload, password: CharArray): ByteArray {
        require(password.size >= 8) { "Backup password must contain at least 8 characters" }
        val salt = ByteArray(saltLength).also(SecureRandom()::nextBytes)
        val iv = ByteArray(ivLength).also(SecureRandom()::nextBytes)
        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        cipher.updateAAD(magic + byteArrayOf(envelopeVersion))
        val plainText = json.encodeToString(IptvBackupPayload.serializer(), payload).encodeToByteArray()
        val encrypted = try {
            cipher.doFinal(plainText)
        } finally {
            plainText.fill(0)
            key.encoded?.fill(0)
        }
        return ByteBuffer.allocate(magic.size + 1 + saltLength + ivLength + encrypted.size)
            .put(magic).put(envelopeVersion).put(salt).put(iv).put(encrypted).array()
    }

    fun decrypt(envelope: ByteArray, password: CharArray): IptvBackupPayload {
        val minimumSize = magic.size + 1 + saltLength + ivLength + 16
        if (envelope.size < minimumSize) throw InvalidIptvBackupException("Backup is truncated")
        val buffer = ByteBuffer.wrap(envelope)
        val actualMagic = ByteArray(magic.size).also(buffer::get)
        if (!actualMagic.contentEquals(magic)) throw InvalidIptvBackupException("Unknown backup format")
        val version = buffer.get()
        if (version != envelopeVersion) throw InvalidIptvBackupException("Unsupported backup version")
        val salt = ByteArray(saltLength).also(buffer::get)
        val iv = ByteArray(ivLength).also(buffer::get)
        val encrypted = ByteArray(buffer.remaining()).also(buffer::get)
        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        cipher.updateAAD(magic + byteArrayOf(version))
        val plainText = try {
            cipher.doFinal(encrypted)
        } catch (error: AEADBadTagException) {
            throw InvalidIptvBackupException("Incorrect password or modified backup", error)
        } finally {
            key.encoded?.fill(0)
        }
        return try {
            json.decodeFromString(IptvBackupPayload.serializer(), plainText.decodeToString())
        } catch (error: Exception) {
            throw InvalidIptvBackupException("Backup content is invalid", error)
        } finally {
            plainText.fill(0)
        }
    }

    private fun deriveKey(password: CharArray, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, iterations, keyLengthBits)
        return try {
            SecretKeySpec(
                SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded,
                "AES",
            )
        } finally {
            spec.clearPassword()
        }
    }
}
