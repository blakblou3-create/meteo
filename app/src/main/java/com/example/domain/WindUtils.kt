package com.example.domain

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Hiking
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Sailing
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.WindCalmColor
import com.example.ui.theme.WindFreshColor
import com.example.ui.theme.WindGaleColor
import com.example.ui.theme.WindLightColor
import com.example.ui.theme.WindModerateColor
import com.example.ui.theme.WindStormColor
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

object WindUtils {

    fun convertWind(kmh: Double, unit: WindUnit): Double = when (unit) {
        WindUnit.KMH -> kmh
        WindUnit.KNOTS -> kmh * 0.539957
        WindUnit.MS -> kmh / 3.6
    }

    fun formatWindValue(kmh: Double, unit: WindUnit): String {
        val converted = convertWind(kmh, unit)
        return if (unit == WindUnit.MS) {
            String.format(Locale.FRENCH, "%.1f", converted)
        } else {
            converted.roundToInt().toString()
        }
    }

    fun formatWind(kmh: Double, unit: WindUnit): String =
        "${formatWindValue(kmh, unit)} ${unit.shortUnit}"

    fun convertTemp(celsius: Double, unit: TempUnit): Double = when (unit) {
        TempUnit.CELSIUS -> celsius
        TempUnit.FAHRENHEIT -> (celsius * 9.0 / 5.0) + 32.0
    }

    fun formatTemp(celsius: Double, unit: TempUnit, withUnit: Boolean = false): String {
        val value = convertTemp(celsius, unit).roundToInt()
        return if (withUnit) "$value${unit.symbol}" else "$value°"
    }

    private val cardinalShort = arrayOf(
        "N", "NNE", "NE", "ENE",
        "E", "ESE", "SE", "SSE",
        "S", "SSO", "SO", "OSO",
        "O", "ONO", "NO", "NNO",
    )

    private val cardinalFull = arrayOf(
        "Nord", "Nord-Nord-Est", "Nord-Est", "Est-Nord-Est",
        "Est", "Est-Sud-Est", "Sud-Est", "Sud-Sud-Est",
        "Sud", "Sud-Sud-Ouest", "Sud-Ouest", "Ouest-Sud-Ouest",
        "Ouest", "Ouest-Nord-Ouest", "Nord-Ouest", "Nord-Nord-Ouest",
    )

    fun cardinalCode(degrees: Int): String {
        val normalized = ((degrees % 360) + 360) % 360
        val idx = ((normalized + 11.25) / 22.5).toInt() % 16
        return cardinalShort[idx]
    }

    fun cardinalName(degrees: Int): String {
        val normalized = ((degrees % 360) + 360) % 360
        val idx = ((normalized + 11.25) / 22.5).toInt() % 16
        return cardinalFull[idx]
    }

    fun beaufort(windKmh: Double): BeaufortInfo = when {
        windKmh < 1.0 -> BeaufortInfo(0, "Calme", "Mer d'huile, fumée verticale", WindCalmColor)
        windKmh < 6.0 -> BeaufortInfo(1, "Très légère brise", "Rides légères à la surface", WindCalmColor)
        windKmh < 12.0 -> BeaufortInfo(2, "Légère brise", "Vaguelettes, brise sensible", WindLightColor)
        windKmh < 20.0 -> BeaufortInfo(3, "Petite brise", "Moutons épars, feuilles agitées", WindLightColor)
        windKmh < 29.0 -> BeaufortInfo(4, "Jolie brise", "Petites vagues, idéal voile", WindModerateColor)
        windKmh < 39.0 -> BeaufortInfo(5, "Bonne brise", "Nombreux moutons, vent soutenu", WindModerateColor)
        windKmh < 50.0 -> BeaufortInfo(6, "Vent frais", "Lames formées, fortes rafales", WindFreshColor)
        windKmh < 62.0 -> BeaufortInfo(7, "Grand frais", "Mer grosse, marche difficile", WindFreshColor)
        windKmh < 75.0 -> BeaufortInfo(8, "Coup de vent", "Crêtes déferlantes, prudence", WindGaleColor)
        windKmh < 89.0 -> BeaufortInfo(9, "Fort coup de vent", "Vagues hautes, dégâts légers", WindGaleColor)
        windKmh < 103.0 -> BeaufortInfo(10, "Tempête", "Mer démontée, conditions sévères", WindStormColor)
        windKmh < 118.0 -> BeaufortInfo(11, "Violente tempête", "Vagues exceptionnelles, danger", WindStormColor)
        else -> BeaufortInfo(12, "Ouragan", "Conditions extrêmes, abri impératif", WindStormColor)
    }

    fun windColor(windKmh: Double): Color = beaufort(windKmh).color

    fun stormRisk(weatherCode: Int, capeJkg: Double, windGustsKmh: Double): StormRiskInfo = when {
        weatherCode >= 95 -> StormRiskInfo(
            title = "Orage & Tonnerre actifs",
            detail = "Foudre et rafales (${capeJkg.roundToInt()} J/kg)",
            color = WindStormColor,
            isThunderActive = true,
        )
        capeJkg >= 1500.0 -> StormRiskInfo(
            title = "Risque orageux élevé",
            detail = "Tonnerre probable · CAPE ${capeJkg.roundToInt()} J/kg",
            color = WindGaleColor,
            isThunderActive = true,
        )
        capeJkg >= 450.0 -> StormRiskInfo(
            title = "Risque d'orage modéré",
            detail = "Instabilité convective (${capeJkg.roundToInt()} J/kg)",
            color = WindFreshColor,
            isThunderActive = false,
        )
        windGustsKmh >= 65.0 -> StormRiskInfo(
            title = "Coup de vent",
            detail = "Sans activité orageuse · CAPE ${capeJkg.roundToInt()} J/kg",
            color = WindFreshColor,
            isThunderActive = false,
        )
        else -> StormRiskInfo(
            title = "Calme électrique",
            detail = "Pas de tonnerre · CAPE ${capeJkg.roundToInt()} J/kg",
            color = WindCalmColor,
            isThunderActive = false,
        )
    }

    fun seaStateLabel(waveHeightMeters: Double): String = when {
        waveHeightMeters < 0.1 -> "Mer calme"
        waveHeightMeters < 0.5 -> "Mer belle"
        waveHeightMeters < 1.25 -> "Mer peu agitée"
        waveHeightMeters < 2.5 -> "Mer agitée"
        waveHeightMeters < 4.0 -> "Mer forte"
        waveHeightMeters < 6.0 -> "Mer très forte"
        else -> "Mer grosse"
    }

    fun cloudCoverLabel(percent: Int): String = when {
        percent < 15 -> "Ciel clair"
        percent < 40 -> "Voile léger"
        percent < 70 -> "Nuages épars"
        percent < 90 -> "Très nuageux"
        else -> "Couvert"
    }

    fun rainStatusLabel(rainMm: Double, probPercent: Int): String = when {
        rainMm >= 4.0 -> "Forte pluie (${String.format(Locale.FRENCH, "%.1f", rainMm)} mm)"
        rainMm >= 0.5 -> "Pluie (${String.format(Locale.FRENCH, "%.1f", rainMm)} mm)"
        rainMm > 0.0 -> "Bruine (${String.format(Locale.FRENCH, "%.1f", rainMm)} mm)"
        probPercent >= 40 -> "Risque d'averse ($probPercent%)"
        else -> "Temps sec ($probPercent%)"
    }

    fun formatSpotDateTime(utcOffsetSeconds: Int, nowMillis: Long = System.currentTimeMillis()): Pair<String, String> {
        val shiftedMillis = nowMillis + utcOffsetSeconds * 1000L
        val utcTz = TimeZone.getTimeZone("UTC")
        val dateFmt = SimpleDateFormat("EEEE d MMMM yyyy", Locale.FRENCH).apply { timeZone = utcTz }
        val timeFmt = SimpleDateFormat("HH:mm", Locale.FRENCH).apply { timeZone = utcTz }
        val cal = Calendar.getInstance(utcTz).apply { timeInMillis = shiftedMillis }
        val dateStr = dateFmt.format(Date(cal.timeInMillis)).replaceFirstChar { it.titlecase(Locale.FRENCH) }
        val timeStr = timeFmt.format(Date(cal.timeInMillis))
        return dateStr to timeStr
    }

    fun wmoDescription(code: Int): String = when (code) {
        0 -> "Ciel dégagé"
        1 -> "Principalement dégagé"
        2 -> "Partiellement nuageux"
        3 -> "Couvert"
        45, 48 -> "Brouillard"
        51, 53, 55 -> "Bruine"
        56, 57 -> "Bruine verglaçante"
        61 -> "Pluie faible"
        63 -> "Pluie modérée"
        65 -> "Forte pluie"
        66, 67 -> "Pluie verglaçante"
        71, 73, 75 -> "Chutes de neige"
        77 -> "Grains de neige"
        80, 81, 82 -> "Averses de pluie"
        85, 86 -> "Averses de neige"
        95 -> "Orage et tonnerre"
        96, 99 -> "Orage violent avec grêle"
        else -> "Conditions variables"
    }

    fun wmoIcon(code: Int, isDay: Boolean = true): ImageVector = when (code) {
        0, 1 -> if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay
        2 -> Icons.Rounded.WbCloudy
        3 -> Icons.Rounded.Cloud
        45, 48 -> Icons.Rounded.BlurOn
        51, 53, 55, 56, 57 -> Icons.Rounded.Grain
        61, 63, 65, 66, 67 -> Icons.Rounded.WaterDrop
        71, 73, 75, 77, 85, 86 -> Icons.Rounded.AcUnit
        80, 81, 82 -> Icons.Rounded.Umbrella
        95, 96, 99 -> Icons.Rounded.Thunderstorm
        else -> Icons.Rounded.Air
    }

    fun evaluateActivities(current: CurrentConditions, unit: WindUnit): List<ActivityCondition> {
        val wind = current.windSpeedKmh
        val gust = current.windGustsKmh
        val isStorm = current.weatherCode >= 95
        val isRain = current.precipitationMm > 0.3 || current.weatherCode in 51..86

        val sailing = when {
            isStorm || gust > 65 -> ActivityCondition(
                "Voile / Kite",
                Icons.Rounded.Sailing,
                SuitabilityLevel.DECONSEILLE,
                if (isStorm) "Risque orageux" else "Rafales ${formatWind(gust, unit)}",
            )
            wind in 16.0..45.0 && gust < 55 -> ActivityCondition(
                "Voile / Kite",
                Icons.Rounded.Sailing,
                SuitabilityLevel.IDEAL,
                "Flux établi ${formatWind(wind, unit)}",
            )
            wind in 10.0..52.0 -> ActivityCondition(
                "Voile / Kite",
                Icons.Rounded.Sailing,
                SuitabilityLevel.CORRECT,
                "Vent ${formatWind(wind, unit)}",
            )
            wind < 10.0 -> ActivityCondition(
                "Voile / Kite",
                Icons.Rounded.Sailing,
                SuitabilityLevel.PRUDENCE,
                "Vent très faible",
            )
            else -> ActivityCondition(
                "Voile / Kite",
                Icons.Rounded.Sailing,
                SuitabilityLevel.PRUDENCE,
                "Vent soutenu",
            )
        }

        val drone = when {
            isStorm || isRain || gust > 38 -> ActivityCondition(
                "Drone",
                Icons.Rounded.Flight,
                SuitabilityLevel.DECONSEILLE,
                if (isRain || isStorm) "Précipitations" else "Rafales ${formatWind(gust, unit)}",
            )
            wind <= 18 && gust <= 26 -> ActivityCondition(
                "Drone",
                Icons.Rounded.Flight,
                SuitabilityLevel.IDEAL,
                "Air calme",
            )
            wind <= 26 && gust <= 38 -> ActivityCondition(
                "Drone",
                Icons.Rounded.Flight,
                SuitabilityLevel.PRUDENCE,
                "Rafales modérées",
            )
            else -> ActivityCondition(
                "Drone",
                Icons.Rounded.Flight,
                SuitabilityLevel.DECONSEILLE,
                "Vent trop fort",
            )
        }

        val cycling = when {
            isStorm || gust > 55 -> ActivityCondition(
                "Vélo",
                Icons.Rounded.DirectionsBike,
                SuitabilityLevel.DECONSEILLE,
                "Rafales dangereuses",
            )
            !isRain && wind <= 22 -> ActivityCondition(
                "Vélo",
                Icons.Rounded.DirectionsBike,
                SuitabilityLevel.IDEAL,
                "Vent léger",
            )
            wind <= 35 && !isRain -> ActivityCondition(
                "Vélo",
                Icons.Rounded.DirectionsBike,
                SuitabilityLevel.CORRECT,
                "Vent de face sensible",
            )
            else -> ActivityCondition(
                "Vélo",
                Icons.Rounded.DirectionsBike,
                SuitabilityLevel.PRUDENCE,
                if (isRain) "Chaussée humide" else "Fort vent latéral",
            )
        }

        val hiking = when {
            isStorm || gust > 65 -> ActivityCondition(
                "Rando",
                Icons.Rounded.Hiking,
                SuitabilityLevel.DECONSEILLE,
                "Conditions sévères",
            )
            !isRain && wind <= 28 -> ActivityCondition(
                "Rando",
                Icons.Rounded.Hiking,
                SuitabilityLevel.IDEAL,
                "Bonnes conditions",
            )
            wind <= 45 -> ActivityCondition(
                "Rando",
                Icons.Rounded.Hiking,
                SuitabilityLevel.CORRECT,
                if (isRain) "Pluie passagère" else "Crêtes ventilées",
            )
            else -> ActivityCondition(
                "Rando",
                Icons.Rounded.Hiking,
                SuitabilityLevel.PRUDENCE,
                "Crêtes exposées",
            )
        }

        return listOf(sailing, drone, cycling, hiking)
    }

    fun formatHourFromIso(iso: String): String {
        val tIndex = iso.indexOf('T')
        return if (tIndex >= 0 && iso.length >= tIndex + 6) {
            iso.substring(tIndex + 1, tIndex + 6)
        } else {
            iso
        }
    }

    fun formatUvLabel(uv: Double): String = when {
        uv < 3.0 -> "${uv.roundToInt()} (Faible)"
        uv < 6.0 -> "${uv.roundToInt()} (Modéré)"
        uv < 8.0 -> "${uv.roundToInt()} (Élevé)"
        uv < 11.0 -> "${uv.roundToInt()} (Très élevé)"
        else -> "${uv.roundToInt()} (Extrême)"
    }

    fun formatVisibility(meters: Double): String = if (meters >= 1000.0) {
        val km = (meters / 1000.0).roundToInt()
        "$km km"
    } else {
        "${meters.roundToInt()} m"
    }
}
