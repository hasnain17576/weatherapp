package com.example.ui.weather

import android.text.format.DateUtils
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CitySearchResult
import com.example.data.model.CityWeather
import com.example.data.model.DailyForecast
import com.example.data.model.HourlyForecast
import com.example.data.model.SkyMood
import com.example.data.model.WeatherFormatter
import com.example.ui.theme.CoralWarm
import com.example.ui.theme.CyanFrost
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurfaceDark
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.MintAurora
import com.example.ui.theme.SkyDayCerulean
import com.example.ui.theme.SkyDeepNavy
import com.example.ui.theme.SkyHorizonBlue
import com.example.ui.theme.SkyMidnight
import com.example.ui.theme.SkyOvercastMist
import com.example.ui.theme.SkyOvercastSlate
import com.example.ui.theme.SkyStormDark
import com.example.ui.theme.SkyStormViolet
import com.example.ui.theme.SunGold
import com.example.ui.theme.TextOnSkyMuted
import com.example.ui.theme.TextOnSkyPrimary
import com.example.ui.theme.TextOnSkySecondary

@Composable
fun AtmosphericBackdrop(
    skyMood: SkyMood,
    isDay: Boolean,
    modifier: Modifier = Modifier,
) {
    val topColor by animateColorAsState(
        targetValue = when (skyMood) {
            SkyMood.CLEAR_DAY -> SkyDayCerulean
            SkyMood.CLEAR_NIGHT -> SkyMidnight
            SkyMood.CLOUDY -> SkyOvercastSlate
            SkyMood.RAIN_STORM -> SkyStormDark
        },
        animationSpec = tween(700),
        label = "skyTopColor",
    )
    val bottomColor by animateColorAsState(
        targetValue = when (skyMood) {
            SkyMood.CLEAR_DAY -> SkyHorizonBlue
            SkyMood.CLEAR_NIGHT -> SkyDeepNavy
            SkyMood.CLOUDY -> SkyOvercastMist
            SkyMood.RAIN_STORM -> SkyStormViolet
        },
        animationSpec = tween(700),
        label = "skyBottomColor",
    )

    val skyRes = if (isDay && skyMood == SkyMood.CLEAR_DAY) {
        R.drawable.img_sky_day_1796349691529
    } else {
        R.drawable.img_sky_night_1796349690763
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(topColor, bottomColor, SkyMidnight),
                ),
            ),
    ) {
        Image(
            painter = painterResource(id = skyRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.26f),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            topColor.copy(alpha = 0.35f),
                            SkyMidnight.copy(alpha = 0.88f),
                        ),
                    ),
                ),
        )
    }
}

@Composable
fun TopControlHeader(
    isCelsius: Boolean,
    isRefreshing: Boolean,
    isSearchActive: Boolean,
    onToggleSearch: () -> Unit,
    onToggleUnit: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "refreshSpin")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "refreshAngle",
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Surface(
            onClick = onToggleSearch,
            shape = RoundedCornerShape(50),
            color = GlassSurfaceDark,
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("search_toggle_button"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (isSearchActive) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.search_button_desc),
                    tint = TextOnSkyPrimary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.search_city_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextOnSkySecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Surface(
            onClick = onToggleUnit,
            shape = RoundedCornerShape(50),
            color = GlassSurfaceDark,
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("unit_toggle_button"),
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (isCelsius) "°C" else "°F",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextOnSkyPrimary,
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Surface(
            onClick = onRefresh,
            shape = CircleShape,
            color = GlassSurfaceDark,
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier
                .size(48.dp)
                .testTag("refresh_button"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.refresh_weather_desc),
                    tint = TextOnSkyPrimary,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(if (isRefreshing) rotation else 0f),
                )
            }
        }
    }
}

@Composable
fun SearchPanel(
    visible: Boolean,
    query: String,
    results: List<CitySearchResult>,
    quickCities: List<CitySearchResult>,
    isSearching: Boolean,
    searchError: String?,
    onQueryChange: (String) -> Unit,
    onSelectCity: (CitySearchResult) -> Unit,
    onClose: () -> Unit,
) {
    val keyboardController = LocalSoftwareKeyboardController.current

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)) + expandVertically(tween(240)),
        exit = fadeOut(tween(180)) + shrinkVertically(tween(200)),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SkyDeepNavy.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_city_hint),
                            color = TextOnSkyMuted,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = CyanFrost,
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.clear_search_desc),
                                    tint = TextOnSkySecondary,
                                )
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = { keyboardController?.hide() },
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextOnSkyPrimary,
                        unfocusedTextColor = TextOnSkyPrimary,
                        focusedBorderColor = CyanFrost,
                        unfocusedBorderColor = GlassBorder,
                        cursorColor = CyanFrost,
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("city_search_input"),
                )

                Spacer(modifier = Modifier.height(12.dp))

                when {
                    isSearching -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = CyanFrost,
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Searching cities…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextOnSkySecondary,
                            )
                        }
                    }

                    searchError != null -> {
                        Text(
                            text = stringResource(R.string.search_error_message),
                            style = MaterialTheme.typography.bodyMedium,
                            color = CoralWarm,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }

                    query.trim().length >= 2 && results.isEmpty() -> {
                        Text(
                            text = stringResource(R.string.search_no_results),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextOnSkySecondary,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }

                    results.isNotEmpty() -> {
                        results.forEachIndexed { idx, city ->
                            SearchCityRow(
                                city = city,
                                onClick = {
                                    keyboardController?.hide()
                                    onSelectCity(city)
                                },
                                modifier = Modifier.testTag("search_result_$idx"),
                            )
                            if (idx < results.lastIndex) {
                                HorizontalDivider(color = GlassBorder.copy(alpha = 0.25f))
                            }
                        }
                    }

                    else -> {
                        Text(
                            text = stringResource(R.string.quick_cities_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextOnSkyMuted,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(quickCities, key = { it.id }) { city ->
                                Surface(
                                    onClick = {
                                        keyboardController?.hide()
                                        onSelectCity(city)
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = GlassSurfaceElevated,
                                    border = BorderStroke(1.dp, GlassBorder),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("quick_city_${city.name.lowercase()}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocationOn,
                                            contentDescription = null,
                                            tint = CyanFrost,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = city.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextOnSkyPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onClose) {
                        Text(
                            text = "Close",
                            color = CyanFrost,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchCityRow(
    city: CitySearchResult,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.LocationOn,
            contentDescription = null,
            tint = CyanFrost,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = city.name,
                style = MaterialTheme.typography.titleMedium,
                color = TextOnSkyPrimary,
            )
            if (city.subtitle.isNotBlank()) {
                Text(
                    text = city.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextOnSkySecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            tint = TextOnSkySecondary,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
fun SavedCitiesStrip(
    savedCities: List<CityWeather>,
    isCelsius: Boolean,
    onSelectCity: (CityWeather) -> Unit,
    onDeleteCity: (String) -> Unit,
    onAddCityClick: () -> Unit,
) {
    if (savedCities.isEmpty()) return

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Storage,
                contentDescription = null,
                tint = CyanFrost,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "${stringResource(R.string.saved_cities_title)} (${savedCities.size})",
                style = MaterialTheme.typography.labelMedium,
                color = TextOnSkySecondary,
            )
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 8.dp),
        ) {
            items(savedCities, key = { it.cityKey }) { city ->
                val condition = WeatherFormatter.conditionInfo(city.weatherCode, city.isDay)
                val bg = if (city.isSelected) GlassSurfaceElevated else GlassSurfaceDark
                val border = if (city.isSelected) CyanFrost.copy(alpha = 0.85f) else GlassBorder

                Surface(
                    onClick = { onSelectCity(city) },
                    shape = RoundedCornerShape(18.dp),
                    color = bg,
                    border = BorderStroke(1.dp, border),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("saved_city_chip_${city.cityName.lowercase()}"),
                ) {
                    Row(
                        modifier = Modifier.padding(
                            start = 12.dp,
                            end = if (savedCities.size > 1) 6.dp else 12.dp,
                            top = 8.dp,
                            bottom = 8.dp,
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = condition.icon,
                            contentDescription = condition.label,
                            tint = condition.accentColor,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = city.cityName,
                            style = MaterialTheme.typography.labelLarge,
                            color = TextOnSkyPrimary,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = WeatherFormatter.formatTemp(city.temperatureC, isCelsius),
                            style = MaterialTheme.typography.labelLarge,
                            color = CyanFrost,
                        )
                        if (savedCities.size > 1) {
                            Spacer(modifier = Modifier.width(2.dp))
                            IconButton(
                                onClick = { onDeleteCity(city.cityKey) },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.delete_city_desc),
                                    tint = TextOnSkyMuted,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    onClick = onAddCityClick,
                    shape = RoundedCornerShape(18.dp),
                    color = GlassSurfaceDark,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("add_city_chip"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.search_button_desc),
                            tint = CyanFrost,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Add City",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextOnSkySecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HeroWeatherCard(
    city: CityWeather,
    isCelsius: Boolean,
    isOfflineFallback: Boolean,
    onRetry: () -> Unit,
) {
    val condition = WeatherFormatter.conditionInfo(city.weatherCode, city.isDay)
    val relativeTime = DateUtils.getRelativeTimeSpanString(
        city.lastUpdatedMillis,
        System.currentTimeMillis(),
        DateUtils.MINUTE_IN_MILLIS,
    ).toString()

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (isOfflineFallback) {
            Surface(
                onClick = onRetry,
                shape = RoundedCornerShape(50),
                color = CoralWarm.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, CoralWarm.copy(alpha = 0.55f)),
                modifier = Modifier
                    .padding(bottom = 12.dp)
                    .testTag("retry_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = CoralWarm,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${stringResource(R.string.offline_notice)} • ${stringResource(R.string.retry_action)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextOnSkyPrimary,
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = CyanFrost,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = city.cityName,
                style = MaterialTheme.typography.headlineLarge,
                color = TextOnSkyPrimary,
            )
        }

        if (city.locationSubtitle.isNotBlank()) {
            Text(
                text = city.locationSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextOnSkySecondary,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Surface(
            shape = RoundedCornerShape(50),
            color = GlassSurfaceDark,
            border = BorderStroke(1.dp, GlassBorder),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Storage,
                    contentDescription = null,
                    tint = MintAurora,
                    modifier = Modifier.size(13.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isOfflineFallback) {
                        "${stringResource(R.string.sqlite_cached_badge)} • $relativeTime"
                    } else {
                        "${stringResource(R.string.live_synced_badge)} • $relativeTime"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextOnSkySecondary,
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(condition.accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = condition.icon,
                    contentDescription = condition.label,
                    tint = condition.accentColor,
                    modifier = Modifier.size(44.dp),
                )
            }
            Spacer(modifier = Modifier.width(18.dp))
            Text(
                text = WeatherFormatter.formatTemp(city.temperatureC, isCelsius),
                style = MaterialTheme.typography.displayLarge,
                color = TextOnSkyPrimary,
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = condition.label,
            style = MaterialTheme.typography.headlineSmall,
            color = TextOnSkyPrimary,
        )

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${stringResource(R.string.feels_like_label)} ${
                    WeatherFormatter.formatTemp(city.apparentTemperatureC, isCelsius)
                }",
                style = MaterialTheme.typography.bodyMedium,
                color = TextOnSkySecondary,
            )
            Text(
                text = stringResource(
                    R.string.high_low_format,
                    WeatherFormatter.formatTemp(city.todayHighC, isCelsius),
                    WeatherFormatter.formatTemp(city.todayLowC, isCelsius),
                ),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = TextOnSkyPrimary,
            )
        }
    }
}

@Composable
fun MetricsBentoGrid(city: CityWeather) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MetricTile(
                icon = Icons.Rounded.WaterDrop,
                iconTint = CyanFrost,
                label = stringResource(R.string.humidity_label),
                value = "${city.humidityPercent}%",
                subtitle = if (city.precipitationMm > 0) "${city.precipitationMm} mm precip" else "Dew comfortable",
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                icon = Icons.Rounded.Air,
                iconTint = MintAurora,
                label = stringResource(R.string.wind_label),
                value = "${city.windSpeedKmh.toInt()} km/h",
                subtitle = "From ${WeatherFormatter.windCompass(city.windDirectionDeg)}",
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MetricTile(
                icon = Icons.Rounded.WbTwilight,
                iconTint = SunGold,
                label = stringResource(R.string.uv_index_label),
                value = String.format(java.util.Locale.US, "%.1f", city.uvIndex),
                subtitle = WeatherFormatter.uvSeverity(city.uvIndex),
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                icon = Icons.Rounded.Speed,
                iconTint = CoralWarm,
                label = stringResource(R.string.pressure_label),
                value = "${city.surfacePressureHpa.toInt()} hPa",
                subtitle = if (city.surfacePressureHpa >= 1013) "Steady high" else "Low system",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MetricTile(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = GlassSurfaceDark,
        border = BorderStroke(1.dp, GlassBorder),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextOnSkySecondary,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = TextOnSkyPrimary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextOnSkyMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun HourlyForecastSection(
    hourlyForecast: List<HourlyForecast>,
    isCelsius: Boolean,
) {
    if (hourlyForecast.isEmpty()) return

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = GlassSurfaceDark,
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(vertical = 16.dp)) {
            Text(
                text = stringResource(R.string.hourly_forecast_title),
                style = MaterialTheme.typography.titleMedium,
                color = TextOnSkyPrimary,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(hourlyForecast, key = { it.isoTime }) { item ->
                    val condition = WeatherFormatter.conditionInfo(item.weatherCode, item.isDay)
                    val isNow = item.displayHour == "Now"
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isNow) GlassSurfaceElevated else Color.Transparent,
                        border = if (isNow) BorderStroke(1.dp, CyanFrost.copy(alpha = 0.6f)) else null,
                    ) {
                        Column(
                            modifier = Modifier
                                .width(64.dp)
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = item.displayHour,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isNow) TextOnSkyPrimary else TextOnSkySecondary,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Icon(
                                imageVector = condition.icon,
                                contentDescription = condition.label,
                                tint = condition.accentColor,
                                modifier = Modifier.size(24.dp),
                            )
                            if (item.precipitationProbability >= 15) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${item.precipitationProbability}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanFrost,
                                )
                            } else {
                                Spacer(modifier = Modifier.height(18.dp))
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = WeatherFormatter.formatTemp(item.temperatureC, isCelsius),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextOnSkyPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DailyForecastSection(
    dailyForecast: List<DailyForecast>,
    isCelsius: Boolean,
) {
    if (dailyForecast.isEmpty()) return

    val weekMin = dailyForecast.minOf { it.tempMinC }
    val weekMax = dailyForecast.maxOf { it.tempMaxC }
    val span = (weekMax - weekMin).coerceAtLeast(1.0)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = GlassSurfaceDark,
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.daily_forecast_title),
                style = MaterialTheme.typography.titleMedium,
                color = TextOnSkyPrimary,
            )
            Spacer(modifier = Modifier.height(12.dp))
            dailyForecast.forEachIndexed { index, day ->
                val condition = WeatherFormatter.conditionInfo(day.weatherCode, isDay = true)
                val startFraction = ((day.tempMinC - weekMin) / span).toFloat().coerceIn(0f, 1f)
                val widthFraction = ((day.tempMaxC - day.tempMinC) / span).toFloat().coerceIn(0.12f, 1f - startFraction)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = day.dayLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (index == 0) TextOnSkyPrimary else TextOnSkySecondary,
                        modifier = Modifier.width(62.dp),
                    )
                    Icon(
                        imageVector = condition.icon,
                        contentDescription = condition.label,
                        tint = condition.accentColor,
                        modifier = Modifier.size(22.dp),
                    )
                    Box(
                        modifier = Modifier.width(42.dp),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        if (day.precipitationProbabilityMax >= 15) {
                            Text(
                                text = "${day.precipitationProbabilityMax}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanFrost,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = WeatherFormatter.formatTemp(day.tempMinC, isCelsius),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextOnSkyMuted,
                        modifier = Modifier.width(36.dp),
                    )
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.12f)),
                    ) {
                        val barWidth = maxWidth * widthFraction
                        val barOffset = maxWidth * startFraction
                        Box(
                            modifier = Modifier
                                .offset(x = barOffset)
                                .width(barWidth)
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(CyanFrost, SunGold),
                                    ),
                                ),
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = WeatherFormatter.formatTemp(day.tempMaxC, isCelsius),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextOnSkyPrimary,
                    )
                }

                if (index < dailyForecast.lastIndex) {
                    HorizontalDivider(color = GlassBorder.copy(alpha = 0.22f))
                }
            }
        }
    }
}
