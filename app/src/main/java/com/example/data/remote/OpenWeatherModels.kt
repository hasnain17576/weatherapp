package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class OpenWeatherGeoDto(
    val name: String,
    val lat: Double,
    val lon: Double,
    val country: String? = null,
    val state: String? = null,
)

@JsonClass(generateAdapter = true)
data class OpenWeatherCurrentResponse(
    val weather: List<OpenWeatherConditionDto> = emptyList(),
    val main: OpenWeatherMainDto? = null,
    val wind: OpenWeatherWindDto? = null,
    val rain: OpenWeatherRainDto? = null,
    val dt: Long = 0L,
    val sys: OpenWeatherSysDto? = null,
    val timezone: Int = 0,
)

@JsonClass(generateAdapter = true)
data class OpenWeatherConditionDto(
    val id: Int = 800,
    val main: String = "",
    val description: String = "",
    val icon: String = "",
)

@JsonClass(generateAdapter = true)
data class OpenWeatherMainDto(
    val temp: Double = 0.0,
    @Json(name = "feels_like") val feelsLike: Double = 0.0,
    @Json(name = "temp_min") val tempMin: Double = 0.0,
    @Json(name = "temp_max") val tempMax: Double = 0.0,
    val pressure: Double = 1013.0,
    val humidity: Int = 0,
)

@JsonClass(generateAdapter = true)
data class OpenWeatherWindDto(
    val speed: Double = 0.0,
    val deg: Int = 0,
)

@JsonClass(generateAdapter = true)
data class OpenWeatherRainDto(
    @Json(name = "1h") val oneHour: Double? = null,
    @Json(name = "3h") val threeHours: Double? = null,
)

@JsonClass(generateAdapter = true)
data class OpenWeatherSysDto(
    val sunrise: Long = 0L,
    val sunset: Long = 0L,
)

@JsonClass(generateAdapter = true)
data class OpenWeatherForecastResponse(
    val list: List<OpenWeatherForecastItemDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class OpenWeatherForecastItemDto(
    val dt: Long = 0L,
    val main: OpenWeatherMainDto? = null,
    val weather: List<OpenWeatherConditionDto> = emptyList(),
    val pop: Double = 0.0,
    @Json(name = "dt_txt") val dtTxt: String = "",
)
