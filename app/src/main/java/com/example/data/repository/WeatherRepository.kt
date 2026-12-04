package com.example.data.repository

import com.example.BuildConfig
import com.example.data.local.WeatherDao
import com.example.data.local.WeatherEntity
import com.example.data.local.WeatherPrefsEntity
import com.example.data.model.CitySearchResult
import com.example.data.model.CityWeather
import com.example.data.model.DailyForecast
import com.example.data.model.HourlyForecast
import com.example.data.remote.OpenMeteoForecastApi
import com.example.data.remote.OpenMeteoForecastResponse
import com.example.data.remote.OpenMeteoGeocodingApi
import com.example.data.remote.OpenWeatherApi
import com.example.data.remote.OpenWeatherCurrentResponse
import com.example.data.remote.OpenWeatherForecastResponse
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

class WeatherRepository(
    private val weatherDao: WeatherDao,
    private val forecastApi: OpenMeteoForecastApi,
    private val geocodingApi: OpenMeteoGeocodingApi,
    private val openWeatherApi: OpenWeatherApi,
    private val moshi: Moshi,
) {
    private val hourlyListType = Types.newParameterizedType(List::class.java, HourlyForecast::class.java)
    private val dailyListType = Types.newParameterizedType(List::class.java, DailyForecast::class.java)
    private val hourlyAdapter by lazy { moshi.adapter<List<HourlyForecast>>(hourlyListType) }
    private val dailyAdapter by lazy { moshi.adapter<List<DailyForecast>>(dailyListType) }

    val savedCities: Flow<List<CityWeather>> =
        weatherDao.observeAllCities().map { entities -> entities.map { it.toDomain() } }

    val selectedCity: Flow<CityWeather?> =
        weatherDao.observeSelectedCity().map { it?.toDomain() }

    val isCelsius: Flow<Boolean> =
        weatherDao.observePreferences().map { it?.isCelsius ?: true }

    private fun activeOpenWeatherKey(): String? {
        val key = BuildConfig.OPENWEATHER_API_KEY.trim()
        return if (key.isNotEmpty() && key != "MY_OPENWEATHER_API_KEY") key else null
    }

    suspend fun hasCachedCities(): Boolean = withContext(Dispatchers.IO) {
        weatherDao.getAllCitiesOnce().isNotEmpty()
    }

    suspend fun getSelectedCityOnce(): CityWeather? = withContext(Dispatchers.IO) {
        weatherDao.getSelectedCityOnce()?.toDomain()
    }

    suspend fun searchCities(query: String): Result<List<CitySearchResult>> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = query.trim()
            if (trimmed.length < 2) return@runCatching emptyList()

            val openWeatherKey = activeOpenWeatherKey()
            if (openWeatherKey != null) {
                openWeatherApi.searchCities(query = trimmed, apiKey = openWeatherKey).mapIndexed { index, dto ->
                    CitySearchResult(
                        id = (dto.lat * 10000).toLong() * 100000L + (dto.lon * 10000).toLong() + index,
                        name = dto.name,
                        country = dto.country.orEmpty(),
                        adminRegion = dto.state.orEmpty(),
                        latitude = dto.lat,
                        longitude = dto.lon,
                    )
                }
            } else {
                val response = geocodingApi.searchCities(name = trimmed)
                (response.results ?: emptyList()).map { dto ->
                    CitySearchResult(
                        id = dto.id,
                        name = dto.name,
                        country = dto.country.orEmpty(),
                        adminRegion = dto.admin1.orEmpty(),
                        latitude = dto.latitude,
                        longitude = dto.longitude,
                    )
                }
            }
        }
    }

    suspend fun fetchAndCacheCityWeather(city: CitySearchResult): Result<CityWeather> =
        withContext(Dispatchers.IO) {
            runCatching {
                val entity = fetchWeatherEntity(
                    cityKey = city.cityKey,
                    cityName = city.name,
                    country = city.country,
                    adminRegion = city.adminRegion,
                    latitude = city.latitude,
                    longitude = city.longitude,
                )
                weatherDao.upsertAndSelectCity(entity)
                entity.toDomain()
            }
        }

    suspend fun refreshCity(city: CityWeather): Result<CityWeather> =
        withContext(Dispatchers.IO) {
            runCatching {
                val entity = fetchWeatherEntity(
                    cityKey = city.cityKey,
                    cityName = city.cityName,
                    country = city.country,
                    adminRegion = city.adminRegion,
                    latitude = city.latitude,
                    longitude = city.longitude,
                )
                weatherDao.upsertAndSelectCity(entity)
                entity.toDomain()
            }
        }

    private suspend fun fetchWeatherEntity(
        cityKey: String,
        cityName: String,
        country: String,
        adminRegion: String,
        latitude: Double,
        longitude: Double,
    ): WeatherEntity {
        val openWeatherKey = activeOpenWeatherKey()
        if (openWeatherKey != null) {
            return coroutineScope {
                val currentDeferred = async {
                    openWeatherApi.getCurrentWeather(latitude, longitude, openWeatherKey)
                }
                val forecastDeferred = async {
                    openWeatherApi.getForecast(latitude, longitude, openWeatherKey)
                }
                val currentRes = currentDeferred.await()
                val forecastRes = forecastDeferred.await()
                mapOpenWeatherToEntity(
                    cityKey = cityKey,
                    cityName = cityName,
                    country = country,
                    adminRegion = adminRegion,
                    latitude = latitude,
                    longitude = longitude,
                    current = currentRes,
                    forecast = forecastRes,
                )
            }
        }

        val response = forecastApi.getForecast(latitude = latitude, longitude = longitude)
        return response.toEntity(
            cityKey = cityKey,
            cityName = cityName,
            country = country,
            adminRegion = adminRegion,
        )
    }

    suspend fun selectSavedCity(cityKey: String) = withContext(Dispatchers.IO) {
        weatherDao.selectCity(cityKey)
    }

    suspend fun deleteSavedCity(cityKey: String) = withContext(Dispatchers.IO) {
        val target = weatherDao.getCityByKey(cityKey)
        weatherDao.deleteCityByKey(cityKey)
        if (target?.isSelected == true) {
            val remaining = weatherDao.getAllCitiesOnce().firstOrNull()
            if (remaining != null) {
                weatherDao.selectCity(remaining.cityKey)
            }
        }
    }

    suspend fun setCelsius(isCelsius: Boolean) = withContext(Dispatchers.IO) {
        weatherDao.upsertPreferences(WeatherPrefsEntity(id = 1, isCelsius = isCelsius))
    }

    private fun mapOpenWeatherToEntity(
        cityKey: String,
        cityName: String,
        country: String,
        adminRegion: String,
        latitude: Double,
        longitude: Double,
        current: OpenWeatherCurrentResponse,
        forecast: OpenWeatherForecastResponse,
    ): WeatherEntity {
        val condition = current.weather.firstOrNull()
        val wmoCode = mapOpenWeatherIdToWmo(condition?.id ?: 800)
        val isDay = when {
            condition?.icon?.endsWith("d") == true -> true
            condition?.icon?.endsWith("n") == true -> false
            current.sys != null && current.dt > 0 ->
                current.dt in current.sys.sunrise..current.sys.sunset
            else -> true
        }

        val hourlyItems = forecast.list.take(8).mapIndexed { index, item ->
            val itemCond = item.weather.firstOrNull()
            val itemDay = itemCond?.icon?.endsWith("d") ?: true
            HourlyForecast(
                isoTime = item.dtTxt,
                displayHour = if (index == 0) "Now" else formatOpenWeatherHour(item.dtTxt),
                temperatureC = item.main?.temp ?: 0.0,
                weatherCode = mapOpenWeatherIdToWmo(itemCond?.id ?: 800),
                isDay = itemDay,
                precipitationProbability = (item.pop * 100.0).roundToInt(),
            )
        }

        val groupedByDate = forecast.list.groupBy { it.dtTxt.take(10) }
        val dailyItems = groupedByDate.entries.take(7).mapIndexed { index, (dateStr, items) ->
            val maxT = items.maxOfOrNull { it.main?.tempMax ?: it.main?.temp ?: 0.0 } ?: 0.0
            val minT = items.minOfOrNull { it.main?.tempMin ?: it.main?.temp ?: 0.0 } ?: 0.0
            val maxPop = items.maxOfOrNull { (it.pop * 100.0).roundToInt() } ?: 0
            val repItem = items[items.size / 2]
            val repCode = mapOpenWeatherIdToWmo(repItem.weather.firstOrNull()?.id ?: 800)
            DailyForecast(
                isoDate = dateStr,
                dayLabel = if (index == 0) "Today" else formatDayLabel(dateStr),
                weatherCode = repCode,
                tempMaxC = maxT,
                tempMinC = minT,
                uvIndexMax = 0.0,
                precipitationProbabilityMax = maxPop,
            )
        }

        val main = current.main
        val todayHigh = dailyItems.firstOrNull()?.tempMaxC ?: main?.tempMax ?: main?.temp ?: 0.0
        val todayLow = dailyItems.firstOrNull()?.tempMinC ?: main?.tempMin ?: main?.temp ?: 0.0

        return WeatherEntity(
            cityKey = cityKey,
            cityName = cityName,
            country = country,
            adminRegion = adminRegion,
            latitude = latitude,
            longitude = longitude,
            temperatureC = main?.temp ?: 0.0,
            apparentTemperatureC = main?.feelsLike ?: main?.temp ?: 0.0,
            humidityPercent = main?.humidity ?: 0,
            windSpeedKmh = (current.wind?.speed ?: 0.0) * 3.6,
            windDirectionDeg = current.wind?.deg ?: 0,
            surfacePressureHpa = main?.pressure ?: 1013.0,
            uvIndex = 0.0,
            precipitationMm = current.rain?.oneHour ?: current.rain?.threeHours ?: 0.0,
            weatherCode = wmoCode,
            isDay = isDay,
            todayHighC = todayHigh,
            todayLowC = todayLow,
            hourlyForecastJson = hourlyAdapter.toJson(hourlyItems),
            dailyForecastJson = dailyAdapter.toJson(dailyItems),
            isSelected = true,
            lastUpdatedMillis = System.currentTimeMillis(),
        )
    }

    private fun mapOpenWeatherIdToWmo(id: Int): Int = when (id) {
        in 200..232 -> 95
        in 300..321 -> 51
        500, 520 -> 61
        501, 521 -> 63
        in 502..531 -> 65
        in 600..622 -> 73
        in 701..781 -> 45
        800 -> 0
        801 -> 1
        802 -> 2
        803, 804 -> 3
        else -> 2
    }

    private fun OpenMeteoForecastResponse.toEntity(
        cityKey: String,
        cityName: String,
        country: String,
        adminRegion: String,
    ): WeatherEntity {
        val currentDto = current
        val hourlyDto = hourly
        val dailyDto = daily

        val currentTimeIso = currentDto?.time.orEmpty()
        val hourlyItems = buildHourlyForecast(hourlyDto, currentTimeIso)
        val dailyItems = buildDailyForecast(dailyDto)

        val todayHigh = dailyItems.firstOrNull()?.tempMaxC
            ?: currentDto?.temperature2m
            ?: 0.0
        val todayLow = dailyItems.firstOrNull()?.tempMinC
            ?: currentDto?.temperature2m
            ?: 0.0
        val todayUv = dailyItems.firstOrNull()?.uvIndexMax ?: 0.0

        return WeatherEntity(
            cityKey = cityKey,
            cityName = cityName,
            country = country,
            adminRegion = adminRegion,
            latitude = latitude,
            longitude = longitude,
            temperatureC = currentDto?.temperature2m ?: 0.0,
            apparentTemperatureC = currentDto?.apparentTemperature ?: (currentDto?.temperature2m ?: 0.0),
            humidityPercent = currentDto?.relativeHumidity2m ?: 0,
            windSpeedKmh = currentDto?.windSpeed10m ?: 0.0,
            windDirectionDeg = currentDto?.windDirection10m ?: 0,
            surfacePressureHpa = currentDto?.surfacePressure ?: 1013.0,
            uvIndex = todayUv,
            precipitationMm = currentDto?.precipitation ?: 0.0,
            weatherCode = currentDto?.weatherCode ?: 0,
            isDay = (currentDto?.isDay ?: 1) == 1,
            todayHighC = todayHigh,
            todayLowC = todayLow,
            hourlyForecastJson = hourlyAdapter.toJson(hourlyItems),
            dailyForecastJson = dailyAdapter.toJson(dailyItems),
            isSelected = true,
            lastUpdatedMillis = System.currentTimeMillis(),
        )
    }

    private fun buildHourlyForecast(
        hourlyDto: com.example.data.remote.HourlyWeatherDto?,
        currentTimeIso: String,
    ): List<HourlyForecast> {
        if (hourlyDto == null || hourlyDto.time.isEmpty()) return emptyList()
        val count = minOf(
            hourlyDto.time.size,
            hourlyDto.temperature2m.size,
            hourlyDto.weatherCode.size,
        )
        val startIndex = if (currentTimeIso.length >= 13) {
            val currentHourPrefix = currentTimeIso.substring(0, 13)
            val idx = hourlyDto.time.indexOfFirst { it.startsWith(currentHourPrefix) }
            if (idx >= 0) idx else 0
        } else {
            0
        }
        val endIndex = minOf(count, startIndex + 24)
        return (startIndex until endIndex).mapIndexed { offset, idx ->
            val rawIso = hourlyDto.time[idx]
            HourlyForecast(
                isoTime = rawIso,
                displayHour = if (offset == 0) "Now" else formatHourLabel(rawIso),
                temperatureC = hourlyDto.temperature2m[idx],
                weatherCode = hourlyDto.weatherCode[idx],
                isDay = (hourlyDto.isDay.getOrNull(idx) ?: 1) == 1,
                precipitationProbability = hourlyDto.precipitationProbability.getOrNull(idx) ?: 0,
            )
        }
    }

    private fun buildDailyForecast(
        dailyDto: com.example.data.remote.DailyWeatherDto?,
    ): List<DailyForecast> {
        if (dailyDto == null || dailyDto.time.isEmpty()) return emptyList()
        val count = minOf(
            dailyDto.time.size,
            dailyDto.weatherCode.size,
            dailyDto.temperature2mMax.size,
            dailyDto.temperature2mMin.size,
        )
        return (0 until count).map { idx ->
            val rawDate = dailyDto.time[idx]
            DailyForecast(
                isoDate = rawDate,
                dayLabel = if (idx == 0) "Today" else formatDayLabel(rawDate),
                weatherCode = dailyDto.weatherCode[idx],
                tempMaxC = dailyDto.temperature2mMax[idx],
                tempMinC = dailyDto.temperature2mMin[idx],
                uvIndexMax = dailyDto.uvIndexMax.getOrNull(idx) ?: 0.0,
                precipitationProbabilityMax = dailyDto.precipitationProbabilityMax.getOrNull(idx) ?: 0,
            )
        }
    }

    private fun formatOpenWeatherHour(dtTxt: String): String {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
            val date = parser.parse(dtTxt) ?: return dtTxt.takeLast(8).take(5)
            SimpleDateFormat("ha", Locale.US).format(date).lowercase(Locale.US)
        } catch (_: Exception) {
            dtTxt.takeLast(8).take(5)
        }
    }

    private fun formatHourLabel(isoTime: String): String {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US)
            val date = parser.parse(isoTime) ?: return isoTime.takeLast(5)
            val formatter = SimpleDateFormat("ha", Locale.US)
            formatter.format(date).lowercase(Locale.US)
        } catch (_: Exception) {
            isoTime.takeLast(5)
        }
    }

    private fun formatDayLabel(isoDate: String): String {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = parser.parse(isoDate) ?: return isoDate
            val cal = Calendar.getInstance().apply { time = date }
            SimpleDateFormat("EEE", Locale.US).format(cal.time)
        } catch (_: Exception) {
            isoDate
        }
    }

    private fun WeatherEntity.toDomain(): CityWeather {
        val hourly = runCatching { hourlyAdapter.fromJson(hourlyForecastJson) }.getOrNull().orEmpty()
        val daily = runCatching { dailyAdapter.fromJson(dailyForecastJson) }.getOrNull().orEmpty()
        return CityWeather(
            cityKey = cityKey,
            cityName = cityName,
            country = country,
            adminRegion = adminRegion,
            latitude = latitude,
            longitude = longitude,
            temperatureC = temperatureC,
            apparentTemperatureC = apparentTemperatureC,
            humidityPercent = humidityPercent,
            windSpeedKmh = windSpeedKmh,
            windDirectionDeg = windDirectionDeg,
            surfacePressureHpa = surfacePressureHpa,
            uvIndex = uvIndex,
            precipitationMm = precipitationMm,
            weatherCode = weatherCode,
            isDay = isDay,
            todayHighC = todayHighC,
            todayLowC = todayLowC,
            hourlyForecast = hourly,
            dailyForecast = daily,
            isSelected = isSelected,
            lastUpdatedMillis = lastUpdatedMillis,
        )
    }
}
