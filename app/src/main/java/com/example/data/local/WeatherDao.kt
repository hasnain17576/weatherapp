package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface WeatherDao {

    @Query("SELECT * FROM weather_cities ORDER BY isSelected DESC, lastUpdatedMillis DESC")
    fun observeAllCities(): Flow<List<WeatherEntity>>

    @Query("SELECT * FROM weather_cities WHERE isSelected = 1 LIMIT 1")
    fun observeSelectedCity(): Flow<WeatherEntity?>

    @Query("SELECT * FROM weather_cities WHERE isSelected = 1 LIMIT 1")
    suspend fun getSelectedCityOnce(): WeatherEntity?

    @Query("SELECT * FROM weather_cities ORDER BY lastUpdatedMillis DESC")
    suspend fun getAllCitiesOnce(): List<WeatherEntity>

    @Query("SELECT * FROM weather_cities WHERE cityKey = :cityKey LIMIT 1")
    suspend fun getCityByKey(cityKey: String): WeatherEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCity(entity: WeatherEntity)

    @Query("UPDATE weather_cities SET isSelected = 0")
    suspend fun clearSelections()

    @Query("UPDATE weather_cities SET isSelected = 1 WHERE cityKey = :cityKey")
    suspend fun markCitySelected(cityKey: String)

    @Transaction
    suspend fun selectCity(cityKey: String) {
        clearSelections()
        markCitySelected(cityKey)
    }

    @Transaction
    suspend fun upsertAndSelectCity(entity: WeatherEntity) {
        clearSelections()
        upsertCity(entity.copy(isSelected = true))
    }

    @Query("DELETE FROM weather_cities WHERE cityKey = :cityKey")
    suspend fun deleteCityByKey(cityKey: String)

    @Query("SELECT * FROM weather_prefs WHERE id = 1 LIMIT 1")
    fun observePreferences(): Flow<WeatherPrefsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreferences(prefs: WeatherPrefsEntity)
}
