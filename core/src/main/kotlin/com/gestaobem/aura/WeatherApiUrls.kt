package com.gestaobem.aura

import org.json.JSONObject
import java.net.URLEncoder

private fun encodeValue(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")

fun geocodingUrl(query: String): String {
  val trimmed = query.trim()
  return "https://geocoding-api.open-meteo.com/v1/search?name=${encodeValue(trimmed)}&count=6&language=pt&format=json"
}

fun forecastUrl(
  latitude: Double,
  longitude: Double,
): String =
  "https://api.open-meteo.com/v1/forecast?latitude=$latitude&longitude=$longitude" +
    "&current=temperature_2m,apparent_temperature,relative_humidity_2m,precipitation_probability," +
    "precipitation,cloud_cover,weather_code,wind_speed_10m,wind_direction_10m,is_day,uv_index" +
    "&hourly=temperature_2m,precipitation_probability,weather_code,wind_speed_10m,relative_humidity_2m,is_day" +
    "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max," +
    "wind_speed_10m_max,uv_index_max,sunrise,sunset" +
    "&timezone=auto&forecast_days=7"

fun airQualityUrl(
  latitude: Double,
  longitude: Double,
): String =
  "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=$latitude&longitude=$longitude&current=european_aqi"

fun reverseGeocodeUrl(
  latitude: Double,
  longitude: Double,
): String =
  "https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=$latitude&longitude=$longitude&localityLanguage=pt"

fun parseAirQuality(json: JSONObject?): Int? {
  val value = json?.optJSONObject("current")?.opt("european_aqi") as? Number ?: return null
  return jsRound(value.toDouble())
}
