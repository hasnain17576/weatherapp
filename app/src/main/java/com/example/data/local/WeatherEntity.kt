package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "weather_cities")
data class WeatherEntity(
    @PrimaryKey val cityKey: String,
    val cityName: String,
    val country: String,
    val adminRegion: String,
    val latitude: Double,
    val longitude: Double,
    val temperatureC: Double,
    val apparentTemperatureC: Double,
    val humidityPercent: Int,
    val windSpeedKmh: Double,
    val windDirectionDeg: Int,
    val surfacePressureHpa: Double,
    val uvIndex: Double,
    val precipitationMm: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val todayHighC: Double,
    val todayLowC: Double,
    val hourlyForecastJson: String,
    val dailyForecastJson: String,
    val isSelected: Boolean,
    val lastUpdatedMillis: Long,
)

@Entity(tableName = "weather_prefs")
data class WeatherPrefsEntity(
    @PrimaryKey val id: Int = 1,
    val isCelsius: Boolean = true,
)
