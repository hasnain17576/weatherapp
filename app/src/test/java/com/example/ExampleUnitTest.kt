package com.example

import com.example.data.model.CitySearchResult
import com.example.data.model.SkyMood
import com.example.data.model.WeatherFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun temperatureFormatting_convertsCelsiusAndFahrenheit() {
        assertEquals("25°", WeatherFormatter.formatTemp(25.0, isCelsius = true))
        assertEquals("77°", WeatherFormatter.formatTemp(25.0, isCelsius = false))
        assertEquals("77°F", WeatherFormatter.formatTemp(25.0, isCelsius = false, withUnit = true))
    }

    @Test
    fun windCompass_mapsDegreesAccurately() {
        assertEquals("N", WeatherFormatter.windCompass(0))
        assertEquals("E", WeatherFormatter.windCompass(90))
        assertEquals("NW", WeatherFormatter.windCompass(315))
    }

    @Test
    fun weatherCondition_mapsCodesAndDayNightMoods() {
        val clearDay = WeatherFormatter.conditionInfo(weatherCode = 0, isDay = true)
        assertEquals("Clear Sky", clearDay.label)
        assertEquals(SkyMood.CLEAR_DAY, clearDay.skyMood)

        val clearNight = WeatherFormatter.conditionInfo(weatherCode = 0, isDay = false)
        assertEquals("Clear Night", clearNight.label)
        assertEquals(SkyMood.CLEAR_NIGHT, clearNight.skyMood)

        val storm = WeatherFormatter.conditionInfo(weatherCode = 95, isDay = true)
        assertEquals("Thunderstorm", storm.label)
        assertEquals(SkyMood.RAIN_STORM, storm.skyMood)
    }

    @Test
    fun citySearchResult_formatsKeyAndSubtitle() {
        val city = CitySearchResult(
            id = 1L,
            name = "Lahore",
            country = "Pakistan",
            adminRegion = "Punjab",
            latitude = 31.5497,
            longitude = 74.3436,
        )
        assertEquals("31.55_74.34", city.cityKey)
        assertEquals("Punjab, Pakistan", city.subtitle)
    }
}
