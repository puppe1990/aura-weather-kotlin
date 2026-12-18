package com.gestaobem.aura

import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherLogicTest {
  @Test
  fun temperatureConversionsBetweenCelsiusAndFahrenheit() {
    assertEquals(21, convertTemp(21, TemperatureUnit.C))
    assertEquals(70, convertTemp(21, TemperatureUnit.F))
    assertEquals(32, convertTemp(0, TemperatureUnit.F))
    assertEquals("21°C", formatTemp(21, TemperatureUnit.C, includeUnit = true))
    assertEquals("70°F", formatTemp(21, TemperatureUnit.F, includeUnit = true))
  }

  @Test
  fun windSpeedConversionScalesKmhToMphWhenUnitIsF() {
    assertEquals(WindSpeed(12, "km/h"), convertWindSpeed(12, TemperatureUnit.C))
    assertEquals(WindSpeed(7, "mph"), convertWindSpeed(12, TemperatureUnit.F))
  }

  @Test
  fun gmtOffsetAndCityLocalTimeFormatting() {
    assertEquals("GMT -3", formatGmtOffset(-180))
    assertEquals("GMT +0", formatGmtOffset(0))
    assertEquals("GMT +9", formatGmtOffset(540))
    assertEquals("GMT +5:30", formatGmtOffset(330))

    val utcMs = utcMillis(2026, 12, 14, 1, 42, 0)
    val clock = getCityLocalTime(-180, utcMs)
    assertEquals("10:42", clock.time)
    assertEquals("PM", clock.period)
    assertEquals("GMT -3", clock.gmtLabel)
    assertEquals("SUNDAY, DEC 13", clock.dateLabel)
  }

  @Test
  fun clockExposesZeroPaddedSeconds() {
    val utcMs = utcMillis(2026, 12, 14, 1, 42, 7)
    val clock = getCityLocalTime(0, utcMs)
    assertEquals("1:42", clock.time)
    assertEquals("01:42", clock.time24)
    assertEquals("07", clock.seconds)
  }

  @Test
  fun ptBrDayAndHourLabels() {
    assertEquals("seg, 14 dez", translateDayLabel("Mon, Dec 14", AppLanguage.PT_BR))
    assertEquals("Mon, Dec 14", translateDayLabel("Mon, Dec 14", AppLanguage.EN))
    assertEquals("23h", formatHourLabel("11 PM", AppLanguage.PT_BR))
    assertEquals("0h", formatHourLabel("12 AM", AppLanguage.PT_BR))
    assertEquals("12h", formatHourLabel("12 PM", AppLanguage.PT_BR))
    assertEquals("11 PM", formatHourLabel("11 PM", AppLanguage.EN))
  }

  @Test
  fun ptBrClockUses24hTimeAndTranslatedDate() {
    val utcMs = utcMillis(2026, 12, 14, 1, 42, 0)
    val clock = getCityLocalTime(-180, utcMs, AppLanguage.PT_BR)
    assertEquals("22:42", clock.time24)
    assertEquals("domingo, 13 dez", clock.dateLabel)
  }

  @Test
  fun presetForecastLabelsFollowTheCityCurrentHourAndDay() {
    val nowMs = utcMillis(2026, 12, 14, 4, 5, 0)
    val aligned = alignPresetForecastToNow(PRESET_CITIES[0], nowMs)

    assertEquals("1 AM", aligned.hourly[0].timeLabel)
    assertEquals("6 AM", aligned.hourly[5].timeLabel)
    assertEquals("Mon, Dec 14", aligned.daily[0].dayLabel)
    assertEquals("Sat, Dec 19", aligned.daily[5].dayLabel)
    assertEquals("11 PM", PRESET_CITIES[0].hourly[0].timeLabel)
  }

  @Test
  fun hourlyForecastPaginationClampsStartIndexCleanly() {
    val spHourly = PRESET_CITIES[0].hourly
    val page1 = paginateHourly(spHourly, 0, 6)
    assertEquals(6, page1.items.size)
    assertEquals("11 PM", page1.items[0].timeLabel)
    assertEquals(0, page1.clampedStart)

    val page2 = paginateHourly(spHourly, 4, 6)
    assertEquals("3 AM", page2.items[0].timeLabel)

    val over = paginateHourly(spHourly, 999, 6)
    assertEquals(spHourly.size - 6, over.clampedStart)
  }

  @Test
  fun aqiAndUvStatusCategorization() {
    assertEquals("Good", getAqiStatus(42).label)
    assertEquals("Moderate", getAqiStatus(78).label)
    assertEquals("Unhealthy", getAqiStatus(135).label)

    assertEquals("Low", getUvStatus(0).label)
    assertEquals("Moderate", getUvStatus(4).label)
    assertEquals("High", getUvStatus(8).label)
  }

  @Test
  fun localCitySearchMatchesNameCountryAndRegion() {
    val tokyoMatches = searchLocalCities("tokyo", PRESET_CITIES)
    assertEquals(1, tokyoMatches.size)
    assertEquals("JP", tokyoMatches[0].countryCode)

    val brMatches = searchLocalCities("BR", PRESET_CITIES)
    assertEquals(2, brMatches.size)
  }

  @Test
  fun compassDirectionAndOpenMeteoNormalization() {
    assertEquals("SE", degreesToCompass(135))
    assertEquals("NW", degreesToCompass(315))

    val city =
      CitySearchResult(
        id = "berlin-de",
        name = "Berlin",
        countryCode = "DE",
        admin1 = null,
        latitude = 52.52,
        longitude = 13.4,
      )
    val payload =
      parseOpenMeteoPayload(
        org.json.JSONObject(
          """
          {
            "utc_offset_seconds": 3600,
            "current": {
              "temperature_2m": 9.4,
              "apparent_temperature": 7.1,
              "relative_humidity_2m": 75,
              "precipitation_probability": 40,
              "weather_code": 2,
              "wind_speed_10m": 15.2,
              "wind_direction_10m": 270,
              "is_day": 1,
              "uv_index": 2
            },
            "hourly": {
              "time": ["2026-12-13T12:00", "2026-12-13T13:00"],
              "temperature_2m": [9, 10],
              "precipitation_probability": [40, 30],
              "weather_code": [2, 1]
            },
            "daily": {
              "time": ["2026-12-13", "2026-12-14"],
              "weather_code": [2, 61],
              "temperature_2m_max": [10, 8],
              "temperature_2m_min": [4, 2]
            }
          }
          """.trimIndent(),
        ),
      )
    val normalized = normalizeOpenMeteoResponse(city, payload)

    assertEquals("Berlin", normalized.name)
    assertEquals(9, normalized.current.tempC)
    assertEquals("W", normalized.current.windDirection)
    assertEquals(2, normalized.daily.size)
    assertEquals("Partly Cloudy", normalized.daily[0].conditionText)
    assertEquals("Rainy", normalized.daily[1].conditionText)
  }

  @Test
  fun rainCodesWithoutMeasurablePrecipitationDescribeTheSkyNotRain() {
    val city =
      CitySearchResult(
        id = "test-br",
        name = "Test",
        countryCode = "BR",
        admin1 = null,
        latitude = 0.0,
        longitude = 0.0,
      )
    val baseJson =
      """
      {
        "utc_offset_seconds": 0,
        "current": {
          "temperature_2m": 24,
          "apparent_temperature": 25,
          "relative_humidity_2m": 70,
          "precipitation_probability": 20,
          "precipitation": 0.03,
          "cloud_cover": 81,
          "weather_code": 51,
          "wind_speed_10m": 10,
          "wind_direction_10m": 180,
          "is_day": 1,
          "uv_index": 5
        },
        "hourly": {
          "time": ["2026-12-14T13:00"],
          "temperature_2m": [24],
          "precipitation_probability": [20],
          "weather_code": [51]
        },
        "daily": {
          "time": ["2026-12-14"],
          "weather_code": [51],
          "temperature_2m_max": [28],
          "temperature_2m_min": [19]
        }
      }
      """.trimIndent()
    val dry = normalizeOpenMeteoResponse(city, parseOpenMeteoPayload(org.json.JSONObject(baseJson)))
    assertEquals(WeatherCondition.CLOUDY, dry.current.condition)
    assertEquals("Overcast", dry.current.conditionText)

    val rainingJson = baseJson.replace("\"precipitation\": 0.03", "\"precipitation\": 0.5")
    val raining =
      normalizeOpenMeteoResponse(
        city,
        parseOpenMeteoPayload(org.json.JSONObject(rainingJson)),
      )
    assertEquals(WeatherCondition.DRIZZLE, raining.current.condition)
  }

  private fun utcMillis(
    year: Int,
    month: Int,
    day: Int,
    hour: Int,
    minute: Int,
    second: Int,
  ): Long {
    val calendar = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
    calendar.clear()
    calendar.set(year, month - 1, day, hour, minute, second)
    return calendar.timeInMillis
  }
}
