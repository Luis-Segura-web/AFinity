package com.streamls.helionplay.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.streamls.helionplay.data.models.iptv.IptvParentalCategory
import com.streamls.helionplay.data.models.iptv.IptvParentalSchedule
import com.streamls.helionplay.data.models.iptv.IptvParentalSettings
import kotlinx.coroutines.flow.Flow

data class IptvParentalRules(
    val settings: IptvParentalSettings,
    val categories: List<IptvParentalCategory>,
    val schedules: List<IptvParentalSchedule>,
)

@Dao
interface IptvParentalControlDao {
    @Query("SELECT * FROM iptv_parental_settings WHERE profileId = :profileId")
    fun observeSettings(profileId: String): Flow<IptvParentalSettings?>

    @Query("SELECT * FROM iptv_parental_settings WHERE profileId = :profileId")
    suspend fun getSettings(profileId: String): IptvParentalSettings?

    @Query("SELECT * FROM iptv_parental_categories WHERE profileId = :profileId")
    suspend fun getCategories(profileId: String): List<IptvParentalCategory>

    @Query("SELECT * FROM iptv_parental_schedules WHERE profileId = :profileId")
    suspend fun getSchedules(profileId: String): List<IptvParentalSchedule>


    @Transaction
    suspend fun getRules(profileId: String): IptvParentalRules? {
        val settings = getSettings(profileId) ?: return null
        return IptvParentalRules(settings, getCategories(profileId), getSchedules(profileId))
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: IptvParentalSettings)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<IptvParentalCategory>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedules(schedules: List<IptvParentalSchedule>)

    @Query("DELETE FROM iptv_parental_categories WHERE profileId = :profileId")
    suspend fun clearCategories(profileId: String)

    @Query("DELETE FROM iptv_parental_schedules WHERE profileId = :profileId")
    suspend fun clearSchedules(profileId: String)

    @Transaction
    suspend fun replaceRules(
        settings: IptvParentalSettings,
        categories: List<IptvParentalCategory>,
        schedules: List<IptvParentalSchedule>,
    ) {
        upsertSettings(settings)
        clearCategories(settings.profileId)
        clearSchedules(settings.profileId)
        if (categories.isNotEmpty()) insertCategories(categories)
        if (schedules.isNotEmpty()) insertSchedules(schedules)
    }
}
