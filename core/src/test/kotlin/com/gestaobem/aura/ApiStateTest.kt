package com.gestaobem.aura

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiStateTest {
  @Test
  fun localPlacesMergePresetCitiesAndNeighborhoods() {
    val places = searchLocalPlaces("mooca")
    assertTrue(places.any { it.kind == "bairro" && it.name == "Mooca" })
    val tokyo = searchLocalPlaces("tokyo")
    assertEquals("JP", tokyo.first().countryCode)
  }

  @Test
  fun geocodingResponseParsesRemoteResultsAndMergePrefersBrazilSp() {
    val remoteJson =
      JSONObject(
        """
        {
          "results": [
            {"id": 1, "name": "Springfield", "country_code": "US", "admin1": "Illinois", "latitude": 39.8, "longitude": -89.6},
            {"id": 2, "name": "Mooca", "country_code": "BR", "admin1": "São Paulo", "latitude": -23.56, "longitude": -46.59},
            {"id": 3, "name": "São Paulo", "country_code": "BR", "admin1": "São Paulo", "latitude": -23.55, "longitude": -46.63}
          ]
        }
        """.trimIndent(),
      )
    val remote = parseGeocodingResponse(remoteJson)
    assertEquals(3, remote.size)
    assertEquals("springfield-us-1", remote[0].id)
    assertEquals("US", remote[0].countryCode)

    val direct = searchLocalPlaces("mooca")
    val merged = mergeSearchResults(direct, remote)
    assertEquals(0, merged.indexOfFirst { it.kind == "bairro" && it.name == "Mooca" })
    assertTrue(merged.none { it.name == "Mooca" && it.kind != "bairro" })
    assertTrue(merged.indexOfFirst { it.name == "São Paulo" } < merged.indexOfFirst { it.name == "Springfield" })
    assertTrue(merged.size <= 7)
  }

  @Test
  fun apiUrlsCarryCoordinatesAndParameters() {
    val geo = geocodingUrl("São Paulo")
    assertTrue(geo.startsWith("https://geocoding-api.open-meteo.com/v1/search?name="))
    assertTrue(geo.contains("count=6"))
    assertTrue(geo.contains("language=pt"))
    assertTrue(geo.contains("format=json"))
    assertTrue(geo.contains("S%C3%A3o%20Paulo"))

    val forecast = forecastUrl(-23.55, -46.63)
    assertTrue(forecast.startsWith("https://api.open-meteo.com/v1/forecast?latitude=-23.55&longitude=-46.63"))
    assertTrue(forecast.contains("current=temperature_2m"))
    assertTrue(forecast.contains("timezone=auto"))
    assertTrue(forecast.contains("forecast_days=7"))

    assertTrue(
      airQualityUrl(-23.55, -46.63).startsWith(
        "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=-23.55&longitude=-46.63",
      ),
    )
    assertTrue(reverseGeocodeUrl(-23.55, -46.63).contains("localityLanguage=pt"))
  }

  @Test
  fun parsesAirQualityAndOpenMeteoPayloadWithOptionalFields() {
    assertEquals(42, parseAirQuality(JSONObject("""{"current":{"european_aqi":41.6}}""")))
    assertEquals(null, parseAirQuality(JSONObject("{}")))

    val payload =
      parseOpenMeteoPayload(
        JSONObject(
          """
          {
            "utc_offset_seconds": -10800,
            "current": {
              "temperature_2m": 21.2,
              "apparent_temperature": 20.4,
              "relative_humidity_2m": 84,
              "precipitation_probability": 65,
              "precipitation": 0.2,
              "cloud_cover": 90,
              "weather_code": 61,
              "wind_speed_10m": 12.4,
              "wind_direction_10m": 135,
              "is_day": 1,
              "uv_index": 3.2
            },
            "hourly": {
              "time": ["2026-12-14T10:00"],
              "temperature_2m": [21],
              "precipitation_probability": [65],
              "weather_code": [61],
              "wind_speed_10m": [12],
              "relative_humidity_2m": [84],
              "is_day": [1]
            },
            "daily": {
              "time": ["2026-12-14"],
              "weather_code": [61],
              "temperature_2m_max": [26],
              "temperature_2m_min": [18],
              "sunrise": ["2026-12-14T05:16"],
              "sunset": ["2026-12-14T18:52"]
            }
          }
          """.trimIndent(),
        ),
      )
    assertEquals(-180, payload.utcOffsetSeconds / 60)
    assertEquals(21.2, payload.current.temperature2m, 0.0)
    assertEquals(1, payload.hourly.time.size)

    val city =
      CitySearchResult(
        id = "sao-paulo-br",
        name = "São Paulo",
        countryCode = "BR",
        admin1 = "São Paulo",
        latitude = -23.55,
        longitude = -46.63,
      )
    val weather = normalizeOpenMeteoResponse(city, payload, aqiValue = 42)
    assertEquals(WeatherCondition.RAINY, weather.current.condition)
    assertEquals("SE", weather.current.windDirection)
    assertEquals("05:16", weather.daily[0].sunrise)
    assertEquals("18:52", weather.daily[0].sunset)
    assertTrue(weather.alerts.isNotEmpty())
    assertTrue(weather.isLiveFetched)
  }

  @Test
  fun fallbackWeatherUsesPresetOrSynthesizesFromCoordinates() {
    val spSelection = cityToSearchResult(PRESET_CITIES[0])
    assertEquals("sao-paulo-br", fallbackWeather(spSelection).id)

    val custom =
      CitySearchResult(
        id = "custom-au",
        name = "Custom",
        countryCode = "AU",
        admin1 = "NSW",
        latitude = -33.87,
        longitude = 151.2,
      )
    val fallback = fallbackWeather(custom)
    assertEquals("Custom", fallback.name)
    assertEquals("AU", fallback.countryCode)
    assertEquals("NSW", fallback.regionLabel)
    assertEquals(round(24 - 33.87 * 0.28), fallback.current.tempC)
    assertEquals(round(151.2 / 15) * 60, fallback.timezoneOffsetMinutes)
  }

  @Test
  fun savedCitiesAndPreferencesParseSafely() {
    assertEquals(TemperatureUnit.C, parseUnit(null))
    assertEquals(TemperatureUnit.F, parseUnit("F"))
    assertEquals(AppLanguage.EN, parseLanguage(null))
    assertEquals(AppLanguage.PT_BR, parseLanguage("pt-BR"))
    val saved = parseSavedCities(JSONArray(listOf(JSONObject(cityJson(PRESET_CITIES[0])))).toString())
    assertEquals(1, saved.size)
    assertEquals("sao-paulo-br", saved[0].id)
    assertEquals(emptyList<CityWeather>(), parseSavedCities("not-json"))
  }

  @Test
  fun stateTogglesUnitLanguageRadarLayerAndSections() {
    val initial = AuraState()
    assertEquals(TemperatureUnit.F, initial.toggleUnit().unit)
    assertEquals(AppLanguage.PT_BR, initial.toggleLanguage().language)
    assertEquals(RadarLayer.WIND, initial.cycleRadarLayer().radarLayer)
    assertEquals(
      listOf(DashboardSection.CLOCK),
      initial.toggleSection(DashboardSection.CLOCK).hiddenSections,
    )
    assertEquals(
      PRESET_CITIES[1].id,
      initial.selectCity(PRESET_CITIES[1]).city.id,
    )
    assertEquals(1.15, nextFontScale(1.0), 0.0)
    assertEquals(1.0, nextFontScale(1.3), 0.0)
  }

  @Test
  fun translationsCoverConditionsAndSummaries() {
    assertEquals("Chuva leve", conditionLabel(WeatherCondition.LIGHT_RAIN_NIGHT, AppLanguage.PT_BR))
    assertEquals("Light Rain Shower", conditionLabel(WeatherCondition.LIGHT_RAIN_NIGHT, AppLanguage.EN))
    assertEquals(
      "Chuva prevista até 1:00",
      summaryText("Rain expected until 1:00 AM", WeatherCondition.LIGHT_RAIN_NIGHT, AppLanguage.PT_BR),
    )
    assertEquals(
      "Previsão por hora",
      UiStrings(AppLanguage.PT_BR).hourlyTitle,
    )
  }

  private fun round(v: Double): Int = Math.floor(v + 0.5).toInt()

  private fun cityJson(city: CityWeather): String =
    """{
      "id":"${city.id}","name":"${city.name}","countryCode":"${city.countryCode}",
      "regionLabel":"${city.regionLabel}","latitude":${city.latitude},"longitude":${city.longitude},
      "timezoneOffsetMinutes":${city.timezoneOffsetMinutes},
      "current":{"tempC":${city.current.tempC},"feelsLikeC":${city.current.feelsLikeC},
        "condition":"${city.current.condition.wire}","conditionText":"${city.current.conditionText}",
        "summaryNote":"${city.current.summaryNote}","humidity":${city.current.humidity},
        "windKmh":${city.current.windKmh},"windDirection":"${city.current.windDirection}",
        "precipChance":${city.current.precipChance},"airQuality":${city.current.airQuality},
        "uvIndex":${city.current.uvIndex}},
      "hourly":[],"daily":[],"alerts":[],"radarHotspots":[]
    }"""
}
