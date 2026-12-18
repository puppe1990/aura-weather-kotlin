package com.gestaobem.auraweather

import com.gestaobem.aura.CitySearchResult
import com.gestaobem.aura.CityWeather
import com.gestaobem.aura.ReverseGeocodeResult
import com.gestaobem.aura.airQualityUrl
import com.gestaobem.aura.fallbackWeather
import com.gestaobem.aura.forecastUrl
import com.gestaobem.aura.geocodingUrl
import com.gestaobem.aura.normalizeOpenMeteoResponse
import com.gestaobem.aura.parseAirQuality
import com.gestaobem.aura.parseGeocodingResponse
import com.gestaobem.aura.parseOpenMeteoPayload
import com.gestaobem.aura.parseReverseGeocode
import com.gestaobem.aura.reverseGeocodeUrl
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class WeatherRepository {
  fun fetchCityWeather(selection: CitySearchResult): CityWeather {
    val live = fetchLiveWeather(selection)
    return live ?: fallbackWeather(selection)
  }

  fun searchRemoteCities(query: String): List<CitySearchResult> {
    val json = fetchJson(geocodingUrl(query), 3500) ?: return emptyList()
    return parseGeocodingResponse(json)
  }

  fun reverseGeocode(
    latitude: Double,
    longitude: Double,
  ): ReverseGeocodeResult? {
    val json = fetchJson(reverseGeocodeUrl(latitude, longitude)) ?: return null
    return parseReverseGeocode(json)
  }

  private fun fetchLiveWeather(selection: CitySearchResult): CityWeather? {
    val payloadJson = fetchJson(forecastUrl(selection.latitude, selection.longitude)) ?: return null
    val aqi = parseAirQuality(fetchJson(airQualityUrl(selection.latitude, selection.longitude))) ?: 38
    return normalizeOpenMeteoResponse(selection, parseOpenMeteoPayload(payloadJson), aqi)
  }

  private fun fetchJson(
    url: String,
    timeoutMs: Int = 4500,
  ): JSONObject? {
    var connection: HttpURLConnection? = null
    return try {
      connection =
        (URL(url).openConnection() as HttpURLConnection).apply {
          requestMethod = "GET"
          connectTimeout = timeoutMs
          readTimeout = timeoutMs
          useCaches = false
          setRequestProperty("Accept", "application/json")
        }
      if (connection.responseCode !in 200..299) return null
      val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
      JSONObject(body)
    } catch (_: Exception) {
      null
    } finally {
      connection?.disconnect()
    }
  }
}
