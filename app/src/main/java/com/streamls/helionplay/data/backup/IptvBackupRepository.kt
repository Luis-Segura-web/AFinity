package com.streamls.helionplay.data.backup

import androidx.room.withTransaction
import com.streamls.helionplay.data.database.AfinityDatabase
import com.streamls.helionplay.data.models.iptv.IptvParentalCategory
import com.streamls.helionplay.data.models.iptv.IptvParentalSchedule
import com.streamls.helionplay.data.models.iptv.IptvParentalSettings
import com.streamls.helionplay.data.repository.SecurePreferencesRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class IptvBackupRepository @Inject constructor(
    private val database: AfinityDatabase,
    private val securePreferences: SecurePreferencesRepository,
) {
    suspend fun export(
        profileIds: Set<String>,
        password: CharArray,
        includeCredentials: Boolean,
    ): ByteArray {
        require(profileIds.isNotEmpty()) { "Select at least one profile" }
        val profiles = database.iptvProfileDao().getProfiles(profileIds.toList())
        require(profiles.size == profileIds.size) { "One or more profiles no longer exist" }
        val accountIds = profiles.mapTo(linkedSetOf()) { it.accountId }
        val accountRelations = database.iptvAccountDao().getAccounts()
            .filter { it.account.id in accountIds }
        val listDao = database.iptvProfileLibraryDao()
        val lists = listDao.getListsForBackup(profileIds.toList())
        val parentalRules = profiles.mapNotNull { database.iptvParentalControlDao().getRules(it.id) }
        val credentials = if (includeCredentials) {
            accountRelations.mapNotNull { relation ->
                securePreferences.getXtreamAuth(relation.account.id)?.let { auth ->
                    IptvBackupCredential(
                        accountId = relation.account.id,
                        address = auth.address,
                        username = auth.username,
                        password = auth.password,
                    )
                }
            }
        } else emptyList()
        val payload = IptvBackupPayload(
            createdAt = System.currentTimeMillis(),
            accounts = accountRelations.map { it.account },
            addresses = accountRelations.flatMap { it.addresses },
            profiles = profiles,
            profileItems = listDao.getItemsForBackup(profileIds.toList()),
            customLists = lists,
            customListItems = if (lists.isEmpty()) emptyList()
                else listDao.getListItemsForBackup(lists.map { it.id }),
            parentalSettings = parentalRules.map { it.settings },
            parentalCategories = parentalRules.flatMap { it.categories },
            parentalSchedules = parentalRules.flatMap { it.schedules },
            credentials = credentials,
        )
        return try {
            IptvBackupCodec.encrypt(payload, password)
        } finally {
            password.fill('\u0000')
        }
    }

    suspend fun restore(
        encryptedBackup: ByteArray,
        password: CharArray,
        restoreCredentials: Boolean,
    ): IptvBackupRestoreResult {
        val payload = try {
            IptvBackupCodec.decrypt(encryptedBackup, password)
        } finally {
            password.fill('\u0000')
        }
        validate(payload)
        database.withTransaction {
            database.iptvAccountDao().upsertAccounts(payload.accounts)
            database.iptvAccountDao().upsertAddresses(payload.addresses)
            database.iptvProfileDao().upsertProfiles(payload.profiles)
            val listDao = database.iptvProfileLibraryDao()
            if (payload.profileItems.isNotEmpty()) listDao.upsertItems(payload.profileItems)
            if (payload.customLists.isNotEmpty()) listDao.upsertLists(payload.customLists)
            if (payload.customListItems.isNotEmpty()) listDao.upsertListItems(payload.customListItems)
            val parentalDao = database.iptvParentalControlDao()
            payload.profiles.forEach { profile ->
                payload.parentalSettings.firstOrNull { it.profileId == profile.id }?.let { settings ->
                    parentalDao.replaceRules(
                        settings,
                        payload.parentalCategories.filter { it.profileId == profile.id },
                        payload.parentalSchedules.filter { it.profileId == profile.id },
                    )
                }
            }
        }
        if (restoreCredentials) {
            payload.credentials.forEach { credential ->
                securePreferences.saveXtreamAuth(
                    credential.accountId,
                    credential.address,
                    credential.username,
                    credential.password,
                )
            }
        }
        return IptvBackupRestoreResult(
            accountCount = payload.accounts.size,
            profileCount = payload.profiles.size,
            credentialsRestored = if (restoreCredentials) payload.credentials.size else 0,
        )
    }

    private fun validate(payload: IptvBackupPayload) {
        if (payload.formatVersion != 1) throw InvalidIptvBackupException("Unsupported payload version")
        val accountIds = payload.accounts.map { it.id }.toSet()
        val profileIds = payload.profiles.map { it.id }.toSet()
        val listIds = payload.customLists.map { it.id }.toSet()
        if (payload.profiles.any { it.accountId !in accountIds } ||
            payload.addresses.any { it.accountId !in accountIds } ||
            payload.profileItems.any { it.profileId !in profileIds } ||
            payload.customLists.any { it.profileId !in profileIds } ||
            payload.customListItems.any { it.listId !in listIds } ||
            payload.parentalSettings.any { it.profileId !in profileIds } ||
            payload.parentalCategories.any { it.profileId !in profileIds } ||
            payload.parentalSchedules.any { it.profileId !in profileIds }
        ) throw InvalidIptvBackupException("Backup contains invalid relationships")
    }
}

data class IptvBackupRestoreResult(
    val accountCount: Int,
    val profileCount: Int,
    val credentialsRestored: Int,
)
