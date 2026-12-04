package com.example.ui.weather

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.model.SkyMood
import com.example.data.model.WeatherFormatter
import com.example.ui.theme.CyanFrost
import com.example.ui.theme.GlassSurfaceDark
import com.example.ui.theme.SkyDeepNavy
import com.example.ui.theme.SunGold
import com.example.ui.theme.TextOnSkyPrimary
import com.example.ui.theme.TextOnSkySecondary

@Composable
fun WeatherScreen(
    viewModel: WeatherViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(enabled = uiState.isSearchActive) {
        viewModel.onToggleSearch(false)
    }

    val selectedCity = uiState.selectedCity
    val conditionInfo = selectedCity?.let {
        WeatherFormatter.conditionInfo(it.weatherCode, it.isDay)
    }
    val skyMood = conditionInfo?.skyMood ?: SkyMood.CLEAR_NIGHT
    val isDay = selectedCity?.isDay ?: false

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = SkyDeepNavy,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            AtmosphericBackdrop(
                skyMood = skyMood,
                isDay = isDay,
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    TopControlHeader(
                        isCelsius = uiState.isCelsius,
                        isRefreshing = uiState.isRefreshing,
                        isSearchActive = uiState.isSearchActive,
                        onToggleSearch = { viewModel.onToggleSearch(!uiState.isSearchActive) },
                        onToggleUnit = viewModel::toggleTemperatureUnit,
                        onRefresh = viewModel::refreshCurrentCity,
                    )

                    SearchPanel(
                        visible = uiState.isSearchActive,
                        query = uiState.searchQuery,
                        results = uiState.searchResults,
                        quickCities = viewModel.quickCities,
                        isSearching = uiState.isSearching,
                        searchError = uiState.searchError,
                        onQueryChange = viewModel::onSearchQueryChanged,
                        onSelectCity = viewModel::selectCityFromSearch,
                        onClose = { viewModel.onToggleSearch(false) },
                    )

                    SavedCitiesStrip(
                        savedCities = uiState.savedCities,
                        isCelsius = uiState.isCelsius,
                        onSelectCity = viewModel::selectSavedCity,
                        onDeleteCity = viewModel::deleteSavedCity,
                        onAddCityClick = { viewModel.onToggleSearch(true) },
                    )

                    when {
                        selectedCity != null -> {
                            HeroWeatherCard(
                                city = selectedCity,
                                isCelsius = uiState.isCelsius,
                                isOfflineFallback = uiState.isOfflineFallback,
                                onRetry = viewModel::refreshCurrentCity,
                            )

                            MetricsBentoGrid(city = selectedCity)

                            HourlyForecastSection(
                                hourlyForecast = selectedCity.hourlyForecast,
                                isCelsius = uiState.isCelsius,
                            )

                            DailyForecastSection(
                                dailyForecast = selectedCity.dailyForecast,
                                isCelsius = uiState.isCelsius,
                            )
                        }

                        uiState.isRefreshing -> {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = GlassSurfaceDark,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 32.dp),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    CircularProgressIndicator(
                                        color = CyanFrost,
                                        modifier = Modifier.size(36.dp),
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = "Loading live forecast & saving to SQLite…",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = TextOnSkySecondary,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }

                        else -> {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = GlassSurfaceDark,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 24.dp),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WbSunny,
                                        contentDescription = null,
                                        tint = SunGold,
                                        modifier = Modifier.size(52.dp),
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = stringResource(R.string.empty_state_title),
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = TextOnSkyPrimary,
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = uiState.statusError
                                            ?: stringResource(R.string.empty_state_subtitle),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextOnSkySecondary,
                                        textAlign = TextAlign.Center,
                                    )
                                    Spacer(modifier = Modifier.height(18.dp))
                                    Button(
                                        onClick = { viewModel.onToggleSearch(true) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = CyanFrost,
                                            contentColor = SkyDeepNavy,
                                        ),
                                        modifier = Modifier.testTag("empty_search_button"),
                                    ) {
                                        Text(text = stringResource(R.string.search_button_desc))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}
