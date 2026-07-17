package com.streamls.helionplay.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import com.streamls.helionplay.data.models.iptv.IptvAccount
import com.streamls.helionplay.data.models.iptv.IptvAccountAddress
import com.streamls.helionplay.data.models.iptv.IptvProfile
import kotlinx.coroutines.flow.Flow

data class IptvAccountWithRelations(
    @Embedded val account: IptvAccount,
    @Relation(parentColumn = "id", entityColumn = "accountId")
    val addresses: List<IptvAccountAddress>,
    @Relation(parentColumn = "id", entityColumn = "accountId")
    val profiles: List<IptvProfile>,
)

@Dao
interface IptvAccountDao {

    @Transaction
    suspend fun insertAccountWithAddress(
        account: IptvAccount,
        address: IptvAccountAddress,
    ) {
        insertAccount(account)
        insertAddress(address)
    }

    @Transaction
    @Query("SELECT * FROM iptv_accounts ORDER BY name COLLATE NOCASE")
    fun observeAccounts(): Flow<List<IptvAccountWithRelations>>

    @Transaction
    @Query("SELECT * FROM iptv_accounts WHERE id = :accountId")
    suspend fun getAccount(accountId: String): IptvAccountWithRelations?


    @Transaction
    @Query("SELECT * FROM iptv_accounts ORDER BY name COLLATE NOCASE")
    suspend fun getAccounts(): List<IptvAccountWithRelations>

    @Query("SELECT * FROM iptv_accounts WHERE identityHash = :identityHash LIMIT 1")
    suspend fun findByIdentityHash(identityHash: String): IptvAccount?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAccount(account: IptvAccount)

    @Upsert suspend fun upsertAccounts(accounts: List<IptvAccount>)

    @Upsert suspend fun upsertAddresses(addresses: List<IptvAccountAddress>)

    @Update suspend fun updateAccount(account: IptvAccount)

    @Delete suspend fun deleteAccount(account: IptvAccount)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAddress(address: IptvAccountAddress)

    @Update suspend fun updateAddress(address: IptvAccountAddress)

    @Delete suspend fun deleteAddress(address: IptvAccountAddress)
}
