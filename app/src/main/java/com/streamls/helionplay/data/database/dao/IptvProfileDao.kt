package com.streamls.helionplay.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import com.streamls.helionplay.data.models.iptv.IptvProfile
import kotlinx.coroutines.flow.Flow

@Dao
interface IptvProfileDao {
    @Query("SELECT * FROM iptv_profiles WHERE accountId = :accountId ORDER BY name COLLATE NOCASE")
    fun observeProfiles(accountId: String): Flow<List<IptvProfile>>

    @Query("SELECT * FROM iptv_profiles WHERE id = :profileId")
    suspend fun getProfile(profileId: String): IptvProfile?

    @Query("SELECT * FROM iptv_profiles WHERE accountId = :accountId ORDER BY name COLLATE NOCASE")
    suspend fun getProfilesForAccount(accountId: String): List<IptvProfile>

    @Query("SELECT * FROM iptv_profiles WHERE id IN (:profileIds)")
    suspend fun getProfiles(profileIds: List<String>): List<IptvProfile>

    @Upsert
    suspend fun upsertProfiles(profiles: List<IptvProfile>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertProfile(profile: IptvProfile)

    @Update suspend fun updateProfile(profile: IptvProfile)

    @Delete suspend fun deleteProfile(profile: IptvProfile)
}
