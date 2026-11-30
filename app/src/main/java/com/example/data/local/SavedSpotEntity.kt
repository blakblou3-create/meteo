package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_spots")
data class SavedSpotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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
    val lastUpdatedMillis: Long = 0L,
    val cachedForecastJson: String? = null,
)
