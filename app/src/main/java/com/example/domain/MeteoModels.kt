package com.example.domain

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class WindUnit(val label: String, val shortUnit: String) {
    KMH("Kilomètres/heure", "km/h"),
    KNOTS("Nœuds", "nds"),
    MS("Mètres/seconde", "m/s"),
}

enum class TempUnit(val label: String, val symbol: String) {
    CELSIUS("Celsius (°C)", "°C"),
    FAHRENHEIT("Fahrenheit (°F)", "°F"),
}

enum class ThemePreference(val label: String) {
    DARK("Sombre"),
    LIGHT("Clair"),
    SYSTEM("Système"),
}

data class SavedSpot(
    val id: Long = 0,
    val name: String,
    val region: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val isCurrentLocation: Boolean = false,
    val lastTempC: Double? = null,
    val lastWindKmh: Double? = null,
    val lastGustKmh: Double? = null,
    val lastWindDirDeg: Int? = null,
    val lastWeatherCode: Int? = null,
)

data class SearchLocationResult(
    val id: Long,
    val name: String,
    val region: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
)

data class CurrentConditions(
    val temperatureC: Double,
    val apparentTempC: Double,
    val humidityPercent: Int,
    val isDay: Boolean,
    val precipitationMm: Double,
    val rainMm: Double,
    val showersMm: Double,
    val rainProbNowPercent: Int,
    val weatherCode: Int,
    val cloudCoverPercent: Int,
    val pressureHpa: Double,
    val windSpeedKmh: Double,
    val windDirectionDeg: Int,
    val windGustsKmh: Double,
    val uvIndexMaxToday: Double,
    val visibilityMeters: Double,
    val capeJkg: Double,
    val waveHeightMeters: Double? = null,
    val wavePeriodSeconds: Double? = null,
    val waveDirectionDeg: Int? = null,
    val swellHeightMeters: Double? = null,
    val sunriseIso: String,
    val sunsetIso: String,
)

data class HourlyPoint(
    val timeIso: String,
    val hourLabel: String,
    val temperatureC: Double,
    val weatherCode: Int,
    val windSpeedKmh: Double,
    val windDirectionDeg: Int,
    val windGustsKmh: Double,
    val precipProbPercent: Int,
    val rainMm: Double,
    val visibilityMeters: Double,
    val capeJkg: Double,
)

data class DailyForecast(
    val dateIso: String,
    val dayName: String,
    val shortDate: String,
    val weatherCode: Int,
    val tempMaxC: Double,
    val tempMinC: Double,
    val sunriseIso: String,
    val sunsetIso: String,
    val uvIndexMax: Double,
    val precipProbMax: Int,
    val rainSumMm: Double,
    val windSpeedMaxKmh: Double,
    val windGustsMaxKmh: Double,
    val windDirDominantDeg: Int,
)

data class WeatherSnapshot(
    val spot: SavedSpot,
    val utcOffsetSeconds: Int = 0,
    val current: CurrentConditions,
    val hourlyNext24h: List<HourlyPoint>,
    val daily7Days: List<DailyForecast>,
    val fetchedAtMillis: Long,
    val isFromOfflineCache: Boolean = false,
)

data class BeaufortInfo(
    val force: Int,
    val title: String,
    val description: String,
    val color: Color,
)

data class StormRiskInfo(
    val title: String,
    val detail: String,
    val color: Color,
    val isThunderActive: Boolean,
)

enum class SuitabilityLevel(val label: String) {
    IDEAL("Idéal"),
    CORRECT("Correct"),
    PRUDENCE("Prudence"),
    DECONSEILLE("Déconseillé"),
}

data class ActivityCondition(
    val name: String,
    val icon: ImageVector,
    val level: SuitabilityLevel,
    val detail: String,
)

sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data class Success(val snapshot: WeatherSnapshot) : WeatherUiState
    data class Error(val message: String, val cachedSnapshot: WeatherSnapshot? = null) : WeatherUiState
}
