package com.example.data.repository

import com.example.data.local.SavedSpotDao
import com.example.data.local.SavedSpotEntity
import com.example.data.location.ResolvedLocation
import com.example.data.remote.ForecastApi
import com.example.data.remote.ForecastResponse
import com.example.data.remote.GeocodingApi
import com.example.data.remote.MarineApi
import com.example.data.remote.MarineForecastResponse
import com.example.data.remote.OpenMeteoClient
import com.example.domain.CurrentConditions
import com.example.domain.DailyForecast
import com.example.domain.HourlyPoint
import com.example.domain.SavedSpot
import com.example.domain.SearchLocationResult
import com.example.domain.WeatherSnapshot
import com.example.domain.WindUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MeteoRepository(
    private val spotDao: SavedSpotDao,
    private val forecastApi: ForecastApi = OpenMeteoClient.forecastApi,
    private val marineApi: MarineApi = OpenMeteoClient.marineApi,
    private val geocodingApi: GeocodingApi = OpenMeteoClient.geocodingApi,
) {
    private val forecastAdapter = OpenMeteoClient.moshi.adapter(ForecastResponse::class.java)

    val savedSpotsFlow: Flow<List<SavedSpot>> = spotDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun ensureDefaultSpots(): Long = withContext(Dispatchers.IO) {
        if (spotDao.count() == 0) {
            val marseilleId = spotDao.insert(
                SavedSpotEntity(
                    name = "Marseille",
                    region = "Provence-Alpes-Côte d'Azur",
                    country = "France",
                    latitude = 43.2965,
                    longitude = 5.3698,
                ),
            )
            spotDao.insert(
                SavedSpotEntity(
                    name = "Brest",
                    region = "Bretagne",
                    country = "France",
                    latitude = 48.3904,
                    longitude = -4.4861,
                ),
            )
            spotDao.insert(
                SavedSpotEntity(
                    name = "Leucate",
                    region = "Occitanie",
                    country = "France",
                    latitude = 42.9097,
                    longitude = 3.0289,
                ),
            )
            return@withContext marseilleId
        }
        return@withContext spotDao.getAll().first().id
    }

    suspend fun getSpotById(id: Long): SavedSpot? = withContext(Dispatchers.IO) {
        spotDao.getById(id)?.toDomain() ?: spotDao.getAll().firstOrNull()?.toDomain()
    }

    suspend fun fetchWeather(spotId: Long, forceNetwork: Boolean = true): Result<WeatherSnapshot> =
        withContext(Dispatchers.IO) {
            val entity = spotDao.getById(spotId) ?: spotDao.getAll().firstOrNull()
                ?: return@withContext Result.failure(IllegalStateException("Aucun spot enregistré"))

            try {
                if (forceNetwork) {
                    val (response, marine) = fetchForecastAndMarine(entity.latitude, entity.longitude)
                    val json = forecastAdapter.toJson(response)
                    val now = System.currentTimeMillis()
                    val current = response.current
                    val updatedEntity = entity.copy(
                        lastTempC = current?.temperature2m ?: entity.lastTempC,
                        lastWindKmh = current?.windSpeed10m ?: entity.lastWindKmh,
                        lastGustKmh = current?.windGusts10m ?: entity.lastGustKmh,
                        lastWindDirDeg = current?.windDirection10m ?: entity.lastWindDirDeg,
                        lastWeatherCode = current?.weatherCode ?: entity.lastWeatherCode,
                        lastUpdatedMillis = now,
                        cachedForecastJson = json,
                    )
                    spotDao.update(updatedEntity)
                    val snapshot = mapResponseToSnapshot(
                        spot = updatedEntity.toDomain(),
                        response = response,
                        marine = marine,
                        fetchedAtMillis = now,
                        isOffline = false,
                    )
                    return@withContext Result.success(snapshot)
                }
            } catch (e: Exception) {
                val cached = entity.cachedForecastJson?.let { json ->
                    runCatching { forecastAdapter.fromJson(json) }.getOrNull()
                }
                if (cached != null) {
                    return@withContext Result.success(
                        mapResponseToSnapshot(
                            spot = entity.toDomain(),
                            response = cached,
                            marine = null,
                            fetchedAtMillis = entity.lastUpdatedMillis,
                            isOffline = true,
                        ),
                    )
                }
                return@withContext Result.failure(e)
            }

            val cached = entity.cachedForecastJson?.let { json ->
                runCatching { forecastAdapter.fromJson(json) }.getOrNull()
            }
            if (cached != null) {
                Result.success(
                    mapResponseToSnapshot(
                        spot = entity.toDomain(),
                        response = cached,
                        marine = null,
                        fetchedAtMillis = entity.lastUpdatedMillis,
                        isOffline = false,
                    ),
                )
            } else {
                fetchWeather(spotId, forceNetwork = true)
            }
        }

    suspend fun fetchWeatherAtCoordinates(
        latitude: Double,
        longitude: Double,
        label: String,
    ): Result<WeatherSnapshot> = withContext(Dispatchers.IO) {
        try {
            val (response, marine) = fetchForecastAndMarine(latitude, longitude)
            val spot = SavedSpot(
                id = -1L,
                name = label,
                region = String.format(Locale.US, "%.2f°, %.2f°", latitude, longitude),
                country = "",
                latitude = latitude,
                longitude = longitude,
            )
            Result.success(
                mapResponseToSnapshot(
                    spot = spot,
                    response = response,
                    marine = marine,
                    fetchedAtMillis = System.currentTimeMillis(),
                    isOffline = false,
                ),
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun fetchForecastAndMarine(
        latitude: Double,
        longitude: Double,
    ): Pair<ForecastResponse, MarineForecastResponse?> = coroutineScope {
        val forecastDeferred = async {
            forecastApi.getForecast(latitude = latitude, longitude = longitude)
        }
        val marineDeferred = async {
            runCatching {
                marineApi.getMarineForecast(latitude = latitude, longitude = longitude)
            }.getOrNull()
        }
        forecastDeferred.await() to marineDeferred.await()
    }

    suspend fun getCachedSnapshot(spotId: Long): WeatherSnapshot? = withContext(Dispatchers.IO) {
        val entity = spotDao.getById(spotId) ?: return@withContext null
        val cached = entity.cachedForecastJson?.let { json ->
            runCatching { forecastAdapter.fromJson(json) }.getOrNull()
        } ?: return@withContext null
        mapResponseToSnapshot(
            spot = entity.toDomain(),
            response = cached,
            marine = null,
            fetchedAtMillis = entity.lastUpdatedMillis,
            isOffline = true,
        )
    }

    suspend fun searchLocations(query: String): Result<List<SearchLocationResult>> =
        withContext(Dispatchers.IO) {
            if (query.trim().length < 2) return@withContext Result.success(emptyList())
            try {
                val response = geocodingApi.searchLocations(query.trim())
                val mapped = response.results.orEmpty().map { dto ->
                    SearchLocationResult(
                        id = dto.id,
                        name = dto.name,
                        region = dto.admin1.orEmpty(),
                        country = dto.country.orEmpty(),
                        latitude = dto.latitude,
                        longitude = dto.longitude,
                    )
                }
                Result.success(mapped)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun addSpot(result: SearchLocationResult): Long = withContext(Dispatchers.IO) {
        val existing = spotDao.getAll().firstOrNull {
            !it.isCurrentLocation &&
                kotlin.math.abs(it.latitude - result.latitude) < 0.02 &&
                kotlin.math.abs(it.longitude - result.longitude) < 0.02
        }
        if (existing != null) return@withContext existing.id

        spotDao.insert(
            SavedSpotEntity(
                name = result.name,
                region = result.region,
                country = result.country,
                latitude = result.latitude,
                longitude = result.longitude,
            ),
        )
    }

    suspend fun addCoordinatesAsSpot(
        name: String,
        latitude: Double,
        longitude: Double,
    ): Long = withContext(Dispatchers.IO) {
        val existing = spotDao.getAll().firstOrNull {
            !it.isCurrentLocation &&
                kotlin.math.abs(it.latitude - latitude) < 0.02 &&
                kotlin.math.abs(it.longitude - longitude) < 0.02
        }
        if (existing != null) return@withContext existing.id

        spotDao.insert(
            SavedSpotEntity(
                name = name,
                region = String.format(Locale.US, "%.2f°, %.2f°", latitude, longitude),
                country = "Point carte",
                latitude = latitude,
                longitude = longitude,
            ),
        )
    }

    suspend fun upsertCurrentLocationSpot(location: ResolvedLocation): Long =
        withContext(Dispatchers.IO) {
            val existing = spotDao.getCurrentLocationSpot()
            if (existing != null) {
                val updated = existing.copy(
                    name = location.name,
                    region = location.region,
                    country = location.country,
                    latitude = location.latitude,
                    longitude = location.longitude,
                )
                spotDao.update(updated)
                updated.id
            } else {
                spotDao.insert(
                    SavedSpotEntity(
                        name = location.name,
                        region = location.region,
                        country = location.country,
                        latitude = location.latitude,
                        longitude = location.longitude,
                        isCurrentLocation = true,
                    ),
                )
            }
        }

    suspend fun deleteSpot(spotId: Long): Long? = withContext(Dispatchers.IO) {
        val all = spotDao.getAll()
        if (all.size <= 1) return@withContext all.firstOrNull()?.id
        spotDao.deleteById(spotId)
        spotDao.getAll().firstOrNull()?.id
    }

    private fun mapResponseToSnapshot(
        spot: SavedSpot,
        response: ForecastResponse,
        marine: MarineForecastResponse?,
        fetchedAtMillis: Long,
        isOffline: Boolean,
    ): WeatherSnapshot {
        val currentDto = response.current
        val hourlyDto = response.hourly
        val dailyDto = response.daily

        val currentTimePrefix = currentDto?.time?.take(13)
        val hourlyTimes = hourlyDto?.time.orEmpty()
        val startIndex = if (currentTimePrefix != null) {
            hourlyTimes.indexOfFirst { it.startsWith(currentTimePrefix) }.coerceAtLeast(0)
        } else {
            0
        }

        val endIndex = (startIndex + 24).coerceAtMost(hourlyTimes.size)
        val hourlyPoints = (startIndex until endIndex).map { i ->
            val iso = hourlyTimes[i]
            HourlyPoint(
                timeIso = iso,
                hourLabel = WindUtils.formatHourFromIso(iso),
                temperatureC = hourlyDto?.temperature2m?.getOrNull(i) ?: 0.0,
                weatherCode = hourlyDto?.weatherCode?.getOrNull(i) ?: 0,
                windSpeedKmh = hourlyDto?.windSpeed10m?.getOrNull(i) ?: 0.0,
                windDirectionDeg = hourlyDto?.windDirection10m?.getOrNull(i) ?: 0,
                windGustsKmh = hourlyDto?.windGusts10m?.getOrNull(i) ?: 0.0,
                precipProbPercent = hourlyDto?.precipitationProbability?.getOrNull(i) ?: 0,
                rainMm = hourlyDto?.rain?.getOrNull(i) ?: 0.0,
                visibilityMeters = hourlyDto?.visibility?.getOrNull(i) ?: 10000.0,
                capeJkg = hourlyDto?.cape?.getOrNull(i) ?: 0.0,
            )
        }

        val dailyTimes = dailyDto?.time.orEmpty()
        val dailyList = dailyTimes.indices.map { i ->
            val dateIso = dailyTimes[i]
            val (dayName, shortDate) = formatFrenchDateLabels(dateIso, i)
            DailyForecast(
                dateIso = dateIso,
                dayName = dayName,
                shortDate = shortDate,
                weatherCode = dailyDto?.weatherCode?.getOrNull(i) ?: 0,
                tempMaxC = dailyDto?.temperature2mMax?.getOrNull(i) ?: 0.0,
                tempMinC = dailyDto?.temperature2mMin?.getOrNull(i) ?: 0.0,
                sunriseIso = dailyDto?.sunrise?.getOrNull(i).orEmpty(),
                sunsetIso = dailyDto?.sunset?.getOrNull(i).orEmpty(),
                uvIndexMax = dailyDto?.uvIndexMax?.getOrNull(i) ?: 0.0,
                precipProbMax = dailyDto?.precipitationProbabilityMax?.getOrNull(i) ?: 0,
                rainSumMm = dailyDto?.rainSum?.getOrNull(i) ?: 0.0,
                windSpeedMaxKmh = dailyDto?.windSpeed10mMax?.getOrNull(i) ?: 0.0,
                windGustsMaxKmh = dailyDto?.windGusts10mMax?.getOrNull(i) ?: 0.0,
                windDirDominantDeg = dailyDto?.windDirection10mDominant?.getOrNull(i) ?: 0,
            )
        }

        val todayDaily = dailyList.firstOrNull()
        val currentHourPoint = hourlyPoints.firstOrNull()
        val marineCurrent = marine?.current

        val currentConditions = CurrentConditions(
            temperatureC = currentDto?.temperature2m ?: 0.0,
            apparentTempC = currentDto?.apparentTemperature ?: 0.0,
            humidityPercent = currentDto?.relativeHumidity2m ?: 0,
            isDay = (currentDto?.isDay ?: 1) == 1,
            precipitationMm = currentDto?.precipitation ?: 0.0,
            rainMm = currentDto?.rain ?: 0.0,
            showersMm = currentDto?.showers ?: 0.0,
            rainProbNowPercent = currentHourPoint?.precipProbPercent ?: (todayDaily?.precipProbMax ?: 0),
            weatherCode = currentDto?.weatherCode ?: 0,
            cloudCoverPercent = currentDto?.cloudCover ?: 0,
            pressureHpa = currentDto?.pressureMsl ?: 1013.0,
            windSpeedKmh = currentDto?.windSpeed10m ?: 0.0,
            windDirectionDeg = currentDto?.windDirection10m ?: 0,
            windGustsKmh = currentDto?.windGusts10m ?: 0.0,
            uvIndexMaxToday = todayDaily?.uvIndexMax ?: 0.0,
            visibilityMeters = currentHourPoint?.visibilityMeters ?: 10000.0,
            capeJkg = currentHourPoint?.capeJkg ?: 0.0,
            waveHeightMeters = marineCurrent?.waveHeight,
            wavePeriodSeconds = marineCurrent?.wavePeriod,
            waveDirectionDeg = marineCurrent?.waveDirection,
            swellHeightMeters = marineCurrent?.swellWaveHeight,
            sunriseIso = todayDaily?.sunriseIso.orEmpty(),
            sunsetIso = todayDaily?.sunsetIso.orEmpty(),
        )

        return WeatherSnapshot(
            spot = spot,
            utcOffsetSeconds = response.utcOffsetSeconds,
            current = currentConditions,
            hourlyNext24h = hourlyPoints,
            daily7Days = dailyList,
            fetchedAtMillis = fetchedAtMillis,
            isFromOfflineCache = isOffline,
        )
    }

    private fun formatFrenchDateLabels(dateIso: String, dayIndex: Int): Pair<String, String> {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = parser.parse(dateIso) ?: return Pair(dateIso, dateIso)
            val cal = Calendar.getInstance(Locale.FRENCH).apply { time = date }
            val shortFmt = SimpleDateFormat("d MMM", Locale.FRENCH)
            val shortDate = shortFmt.format(date)
            val dayName = when (dayIndex) {
                0 -> "Aujourd'hui"
                1 -> "Demain"
                else -> {
                    val fmt = SimpleDateFormat("EEEE", Locale.FRENCH)
                    fmt.format(cal.time).replaceFirstChar { it.titlecase(Locale.FRENCH) }
                }
            }
            Pair(dayName, shortDate)
        } catch (_: Exception) {
            Pair(dateIso, dateIso)
        }
    }

    private fun SavedSpotEntity.toDomain(): SavedSpot = SavedSpot(
        id = id,
        name = name,
        region = region,
        country = country,
        latitude = latitude,
        longitude = longitude,
        isCurrentLocation = isCurrentLocation,
        lastTempC = lastTempC,
        lastWindKmh = lastWindKmh,
        lastGustKmh = lastGustKmh,
        lastWindDirDeg = lastWindDirDeg,
        lastWeatherCode = lastWeatherCode,
    )
}
