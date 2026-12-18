package com.gestaobem.aura

import org.json.JSONObject

fun parseOpenMeteoPayload(json: JSONObject): OpenMeteoRawPayload {
  val currentObj = json.optJSONObject("current") ?: JSONObject()
  val hourlyObj = json.optJSONObject("hourly") ?: JSONObject()
  val dailyObj = json.optJSONObject("daily") ?: JSONObject()
  return OpenMeteoRawPayload(
    utcOffsetSeconds = json.optInt("utc_offset_seconds", 0),
    current = parseCurrentWeather(currentObj),
    hourly = parseHourlyForecast(hourlyObj),
    daily = parseDailyForecast(dailyObj),
  )
}

private fun parseCurrentWeather(obj: JSONObject): OpenMeteoCurrent =
  OpenMeteoCurrent(
    time = obj.nullableString("time"),
    temperature2m = obj.optDouble("temperature_2m", 0.0),
    apparentTemperature = obj.optDouble("apparent_temperature", 0.0),
    relativeHumidity2m = obj.optDouble("relative_humidity_2m", 0.0),
    precipitationProbability = obj.nullableDouble("precipitation_probability"),
    precipitation = obj.nullableDouble("precipitation"),
    cloudCover = obj.nullableDouble("cloud_cover"),
    weatherCode = obj.optInt("weather_code", 0),
    windSpeed10m = obj.optDouble("wind_speed_10m", 0.0),
    windDirection10m = obj.optDouble("wind_direction_10m", 0.0),
    isDay = obj.optInt("is_day", 0),
    uvIndex = obj.nullableDouble("uv_index"),
  )

private fun parseHourlyForecast(obj: JSONObject): OpenMeteoHourly =
  OpenMeteoHourly(
    time = obj.requireStringList("time"),
    temperature2m = obj.requireDoubleList("temperature_2m"),
    precipitationProbability = obj.requireDoubleList("precipitation_probability"),
    weatherCode = obj.requireIntList("weather_code"),
    windSpeed10m = obj.doubleList("wind_speed_10m"),
    relativeHumidity2m = obj.doubleList("relative_humidity_2m"),
    isDay = obj.intList("is_day"),
  )

private fun parseDailyForecast(obj: JSONObject): OpenMeteoDaily =
  OpenMeteoDaily(
    time = obj.requireStringList("time"),
    weatherCode = obj.requireIntList("weather_code"),
    temperature2mMax = obj.requireDoubleList("temperature_2m_max"),
    temperature2mMin = obj.requireDoubleList("temperature_2m_min"),
    precipitationProbabilityMax = obj.doubleList("precipitation_probability_max"),
    windSpeed10mMax = obj.doubleList("wind_speed_10m_max"),
    uvIndexMax = obj.doubleList("uv_index_max"),
    sunrise = obj.stringList("sunrise"),
    sunset = obj.stringList("sunset"),
  )

private fun JSONObject.doubleList(key: String): List<Double>? {
  val array = optJSONArray(key) ?: return null
  return (0 until array.length()).map { array.optDouble(it, 0.0) }
}

private fun JSONObject.intList(key: String): List<Int>? {
  val array = optJSONArray(key) ?: return null
  return (0 until array.length()).map { array.optInt(it, 0) }
}

private fun JSONObject.stringList(key: String): List<String>? {
  val array = optJSONArray(key) ?: return null
  return (0 until array.length()).map { array.optString(it, "") }
}

private fun JSONObject.requireDoubleList(key: String): List<Double> = doubleList(key) ?: emptyList()

private fun JSONObject.requireIntList(key: String): List<Int> = intList(key) ?: emptyList()

private fun JSONObject.requireStringList(key: String): List<String> = stringList(key) ?: emptyList()

private fun JSONObject.nullableDouble(key: String): Double? = if (has(key) && !isNull(key)) optDouble(key) else null

private fun JSONObject.nullableString(key: String): String? = if (has(key) && !isNull(key)) optString(key) else null

fun fallbackWeather(
  selection: CitySearchResult,
  presets: List<CityWeather> = PRESET_CITIES,
): CityWeather = matchingPreset(selection, presets) ?: synthesizedFallback(selection, presets[1])

private fun matchingPreset(
  selection: CitySearchResult,
  presets: List<CityWeather>,
): CityWeather? =
  presets.firstOrNull { city ->
    city.id == selection.id ||
      (
        city.name.equals(selection.name, ignoreCase = true) &&
          city.countryCode.equals(selection.countryCode, ignoreCase = true)
      )
  }

private fun synthesizedFallback(
  selection: CitySearchResult,
  fallback: CityWeather,
): CityWeather {
  val baseTemp = jsRound(24.0 - kotlin.math.abs(selection.latitude) * 0.28)
  return fallback.copy(
    id = selection.id,
    name = selection.name,
    countryCode = selection.countryCode,
    regionLabel = selection.admin1 ?: selection.countryCode,
    latitude = selection.latitude,
    longitude = selection.longitude,
    timezoneOffsetMinutes = jsRound(selection.longitude / 15.0) * 60,
    current = fallback.current.copy(tempC = baseTemp, feelsLikeC = baseTemp - 1),
  )
}
