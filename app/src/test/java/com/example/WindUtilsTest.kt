package com.example

import com.example.domain.TempUnit
import com.example.domain.WindUnit
import com.example.domain.WindUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WindUtilsTest {

    @Test
    fun beaufortScaleMapsWindSpeedCorrectly() {
        assertEquals(0, WindUtils.beaufort(0.5).force)
        assertEquals(4, WindUtils.beaufort(25.0).force)
        assertEquals(8, WindUtils.beaufort(70.0).force)
        assertEquals(12, WindUtils.beaufort(125.0).force)
    }

    @Test
    fun cardinalDirectionsMapCorrectly() {
        assertEquals("N", WindUtils.cardinalCode(0))
        assertEquals("E", WindUtils.cardinalCode(90))
        assertEquals("S", WindUtils.cardinalCode(180))
        assertEquals("O", WindUtils.cardinalCode(270))
        assertEquals("NO", WindUtils.cardinalCode(315))
    }

    @Test
    fun unitConversionsFormatCleanly() {
        assertEquals("36 km/h", WindUtils.formatWind(36.0, WindUnit.KMH))
        assertTrue(WindUtils.formatWind(37.04, WindUnit.KNOTS).endsWith("nds"))
        assertEquals("10,0 m/s", WindUtils.formatWind(36.0, WindUnit.MS).replace('.', ','))
        assertEquals("68°F", WindUtils.formatTemp(20.0, TempUnit.FAHRENHEIT, withUnit = true))
    }

    @Test
    fun stormRiskAndSeaStateWork() {
        val thunder = WindUtils.stormRisk(weatherCode = 95, capeJkg = 1800.0, windGustsKmh = 60.0)
        assertTrue(thunder.isThunderActive)
        assertEquals("Mer agitée", WindUtils.seaStateLabel(1.8))
    }
}
