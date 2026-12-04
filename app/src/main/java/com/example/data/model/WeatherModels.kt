package com.example.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.FilterDrama
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.CyanFrost
import com.example.ui.theme.MintAurora
import com.example.ui.theme.SunGold
import com.example.ui.theme.TextOnSkyPrimary
import com.squareup.moshi.JsonClass
import java.util.Locale
import kotlin.math.roundToInt

@JsonClass(generateAdapter = true)
data class HourlyForecast(
    val isoTime: String,
    val displayHour: String,
    val temperatureC: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val precipitationProbability: Int,
)

@JsonClass(generateAdapter = true)
data class DailyForecast(
    val isoDate: String,
    val dayLabel: String,
    val weatherCode: Int,
    val tempMaxC: Double,
    val tempMinC: Double,
    val uvIndexMax: Double,
    val precipitationProbabilityMax: Int,
)

data class CitySearchResult(
    val id: Long,
    val name: String,
    val country: String,
    val adminRegion: String,
    val latitude: Double,
    val longitude: Double,
) {
    val cityKey: String
        get() = String.format(Locale.US, "%.2f_%.2f", latitude, longitude)

    val subtitle: String
        get() = listOf(adminRegion, country)
            .filter { it.isNotBlank() }
            .joinToString(", ")
}

data class CityWeather(
    val cityKey: String,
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
    val hourlyForecast: List<HourlyForecast>,
    val dailyForecast: List<DailyForecast>,
    val isSelected: Boolean,
    val lastUpdatedMillis: Long,
) {
    val locationSubtitle: String
        get() = listOf(adminRegion, country)
            .filter { it.isNotBlank() }
            .joinToString(", ")
}

enum class SkyMood {
    CLEAR_DAY,
    CLEAR_NIGHT,
    CLOUDY,
    RAIN_STORM,
}

data class WeatherConditionInfo(
    val label: String,
    val icon: ImageVector,
    val accentColor: Color,
    val skyMood: SkyMood,
)

object WeatherFormatter {
    fun formatTemp(tempC: Double, isCelsius: Boolean, withUnit: Boolean = false): String {
        val value = if (isCelsius) tempC else (tempC * 9.0 / 5.0) + 32.0
        val rounded = value.roundToInt()
        return if (withUnit) {
            "$rounded°${if (isCelsius) "C" else "F"}"
        } else {
            "$rounded°"
        }
    }

    fun windCompass(degrees: Int): String {
        val directions = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val normalized = ((degrees % 360) + 360) % 360
        val idx = ((normalized + 22.5) / 45.0).toInt() % 8
        return directions[idx]
    }

    fun uvSeverity(uv: Double): String = when {
        uv < 3.0 -> "Low"
        uv < 6.0 -> "Moderate"
        uv < 8.0 -> "High"
        uv < 11.0 -> "Very High"
        else -> "Extreme"
    }

    fun conditionInfo(weatherCode: Int, isDay: Boolean): WeatherConditionInfo {
        return when (weatherCode) {
            0 -> WeatherConditionInfo(
                label = if (isDay) "Clear Sky" else "Clear Night",
                icon = if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay,
                accentColor = if (isDay) SunGold else CyanFrost,
                skyMood = if (isDay) SkyMood.CLEAR_DAY else SkyMood.CLEAR_NIGHT,
            )
            1, 2 -> WeatherConditionInfo(
                label = if (weatherCode == 1) "Mainly Clear" else "Partly Cloudy",
                icon = if (isDay) Icons.Rounded.FilterDrama else Icons.Rounded.NightsStay,
                accentColor = if (isDay) SunGold else CyanFrost,
                skyMood = if (isDay) SkyMood.CLEAR_DAY else SkyMood.CLEAR_NIGHT,
            )
            3 -> WeatherConditionInfo(
                label = "Overcast",
                icon = Icons.Rounded.WbCloudy,
                accentColor = TextOnSkyPrimary,
                skyMood = SkyMood.CLOUDY,
            )
            45, 48 -> WeatherConditionInfo(
                label = "Foggy Mist",
                icon = Icons.Rounded.Cloud,
                accentColor = TextOnSkyPrimary,
                skyMood = SkyMood.CLOUDY,
            )
            51, 53, 55, 56, 57 -> WeatherConditionInfo(
                label = "Drizzle",
                icon = Icons.Rounded.Grain,
                accentColor = CyanFrost,
                skyMood = SkyMood.RAIN_STORM,
            )
            61, 63, 65, 66, 67, 80, 81, 82 -> WeatherConditionInfo(
                label = when (weatherCode) {
                    61, 80 -> "Light Rain"
                    63, 81 -> "Moderate Rain"
                    else -> "Heavy Rain"
                },
                icon = Icons.Rounded.WaterDrop,
                accentColor = CyanFrost,
                skyMood = SkyMood.RAIN_STORM,
            )
            71, 73, 75, 77, 85, 86 -> WeatherConditionInfo(
                label = "Snowfall",
                icon = Icons.Rounded.AcUnit,
                accentColor = MintAurora,
                skyMood = SkyMood.CLOUDY,
            )
            95, 96, 99 -> WeatherConditionInfo(
                label = "Thunderstorm",
                icon = Icons.Rounded.Thunderstorm,
                accentColor = SunGold,
                skyMood = SkyMood.RAIN_STORM,
            )
            else -> WeatherConditionInfo(
                label = "Cloudy",
                icon = Icons.Rounded.Cloud,
                accentColor = TextOnSkyPrimary,
                skyMood = if (isDay) SkyMood.CLEAR_DAY else SkyMood.CLEAR_NIGHT,
            )
        }
    }
}
