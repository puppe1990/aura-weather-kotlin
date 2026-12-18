package com.gestaobem.aura

import org.json.JSONObject
import java.net.URLEncoder
import java.text.Normalizer

fun normalizePlaceName(value: String): String =
  Normalizer
    .normalize(value, Normalizer.Form.NFD)
    .replace(Regex("[\\u0300-\\u036f]"), "")
    .lowercase()
    .trim()

fun searchSaoPauloNeighborhoods(
  query: String,
  limit: Int = 5,
  neighborhoods: List<Neighborhood> = SAO_PAULO_NEIGHBORHOODS,
): List<CitySearchResult> {
  val normalized = normalizePlaceName(query)
  if (normalized.length < 2) return emptyList()
  val startsWith = neighborhoods.filter { normalizePlaceName(it.name).startsWith(normalized) }
  val contains =
    neighborhoods.filter {
      val name = normalizePlaceName(it.name)
      !name.startsWith(normalized) && name.contains(normalized)
    }
  return (startsWith + contains).take(limit).map { item ->
    CitySearchResult(
      id = "sao-paulo-bairro-${normalizePlaceName(item.name).replace(Regex("\\s+"), "-")}",
      name = item.name,
      countryCode = "BR",
      admin1 = "São Paulo",
      latitude = item.latitude,
      longitude = item.longitude,
      timezoneOffsetMinutes = -180,
      kind = "bairro",
    )
  }
}

fun searchLocalPlaces(query: String): List<CitySearchResult> =
  searchLocalCities(query, PRESET_CITIES) + searchSaoPauloNeighborhoods(query)

private val NEIGHBORHOOD_PATTERN = Regex("distrito|bairro|subúrbio|suburb|neighbo", RegexOption.IGNORE_CASE)
private val CITY_PATTERN = Regex("cidade|city", RegexOption.IGNORE_CASE)

fun parseReverseGeocode(data: JSONObject?): ReverseGeocodeResult? {
  if (data == null) return null
  val adminsArray = data.optJSONObject("localityInfo")?.optJSONArray("administrative")
  val admins = mutableListOf<JSONObject>()
  if (adminsArray != null) {
    for (index in 0 until adminsArray.length()) {
      val item = adminsArray.optJSONObject(index) ?: continue
      admins.add(item)
    }
  }
  admins.reverse()

  fun description(entry: JSONObject): String = entry.optString("description")

  fun isNeighborhood(entry: JSONObject): Boolean = NEIGHBORHOOD_PATTERN.containsMatchIn(description(entry))
  val neighborhood = admins.firstOrNull { isNeighborhood(it) }
  val city = admins.firstOrNull { !isNeighborhood(it) && CITY_PATTERN.containsMatchIn(description(it)) }

  fun nameOf(entry: JSONObject?): String? = entry?.optString("name")?.takeIf { it.isNotEmpty() }
  val name =
    nameOf(neighborhood)
      ?: nameOf(city)
      ?: data.optString("locality").takeIf { it.isNotEmpty() }
      ?: data.optString("city").takeIf { it.isNotEmpty() }
      ?: return null
  val admin1 = nameOf(city) ?: data.optString("principalSubdivision").takeIf { it.isNotEmpty() }
  val countryCode = data.optString("countryCode").takeIf { it.isNotEmpty() }
  return ReverseGeocodeResult(name, admin1, countryCode)
}

fun rankSearchResult(result: CitySearchResult): Int {
  var score = 0
  if (result.countryCode == "BR") score += 2
  if (normalizePlaceName(result.admin1 ?: "").contains("sao paulo")) score += 2
  return score
}

private fun dedupeKey(result: CitySearchResult): String =
  if (result.kind == "bairro") {
    "bairro|${normalizePlaceName(result.name)}|${normalizePlaceName(result.admin1 ?: "")}"
  } else {
    "${normalizePlaceName(result.name)}|${result.countryCode}"
  }

fun mergeSearchResults(
  directMatches: List<CitySearchResult>,
  remoteResults: List<CitySearchResult>,
  limit: Int = 7,
): List<CitySearchResult> {
  val prioritized = remoteResults.sortedByDescending { rankSearchResult(it) }
  val bairroNames =
    directMatches
      .filter { it.kind == "bairro" }
      .map { normalizePlaceName(it.name) }
      .toSet()
  val seen = directMatches.map { dedupeKey(it) }.toMutableSet()
  val merged = directMatches.toMutableList()
  for (result in prioritized) {
    val isSpCity =
      result.countryCode == "BR" &&
        normalizePlaceName(result.admin1 ?: "").contains("sao paulo")
    if (isSpCity && normalizePlaceName(result.name) in bairroNames) continue
    val key = dedupeKey(result)
    if (seen.add(key)) merged.add(result)
  }
  return merged.take(limit)
}

fun parseGeocodingResponse(json: JSONObject): List<CitySearchResult> {
  val results = json.optJSONArray("results") ?: return emptyList()
  val list = mutableListOf<CitySearchResult>()
  for (index in 0 until results.length()) {
    val item = results.optJSONObject(index) ?: continue
    val name = item.optString("name")
    if (name.isEmpty()) continue
    val countryRaw = item.optString("country_code")
    val countryForId = if (countryRaw.isEmpty()) "xx" else countryRaw.lowercase()
    val idPart = item.opt("id")?.toString() ?: ""
    val namePart = name.lowercase().replace(Regex("\\s+"), "-")
    list.add(
      CitySearchResult(
        id = "$namePart-$countryForId-$idPart",
        name = name,
        countryCode = if (countryRaw.isEmpty()) "INTL" else countryRaw.uppercase(),
        admin1 = item.optString("admin1").takeIf { it.isNotEmpty() },
        latitude = item.getDouble("latitude"),
        longitude = item.getDouble("longitude"),
      ),
    )
  }
  return list
}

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

fun parseOpenMeteoPayload(json: JSONObject): OpenMeteoRawPayload {
  val currentObj = json.optJSONObject("current") ?: JSONObject()
  val hourlyObj = json.optJSONObject("hourly") ?: JSONObject()
  val dailyObj = json.optJSONObject("daily") ?: JSONObject()
  return OpenMeteoRawPayload(
    utcOffsetSeconds = json.optInt("utc_offset_seconds", 0),
    current =
      OpenMeteoCurrent(
        time = if (currentObj.has("time") && !currentObj.isNull("time")) currentObj.optString("time") else null,
        temperature2m = currentObj.optDouble("temperature_2m", 0.0),
        apparentTemperature = currentObj.optDouble("apparent_temperature", 0.0),
        relativeHumidity2m = currentObj.optDouble("relative_humidity_2m", 0.0),
        precipitationProbability = currentObj.nullableDouble("precipitation_probability"),
        precipitation = currentObj.nullableDouble("precipitation"),
        cloudCover = currentObj.nullableDouble("cloud_cover"),
        weatherCode = currentObj.optInt("weather_code", 0),
        windSpeed10m = currentObj.optDouble("wind_speed_10m", 0.0),
        windDirection10m = currentObj.optDouble("wind_direction_10m", 0.0),
        isDay = currentObj.optInt("is_day", 0),
        uvIndex = currentObj.nullableDouble("uv_index"),
      ),
    hourly =
      OpenMeteoHourly(
        time = hourlyObj.requireStringList("time"),
        temperature2m = hourlyObj.requireDoubleList("temperature_2m"),
        precipitationProbability = hourlyObj.requireDoubleList("precipitation_probability"),
        weatherCode = hourlyObj.requireIntList("weather_code"),
        windSpeed10m = hourlyObj.doubleList("wind_speed_10m"),
        relativeHumidity2m = hourlyObj.doubleList("relative_humidity_2m"),
        isDay = hourlyObj.intList("is_day"),
      ),
    daily =
      OpenMeteoDaily(
        time = dailyObj.requireStringList("time"),
        weatherCode = dailyObj.requireIntList("weather_code"),
        temperature2mMax = dailyObj.requireDoubleList("temperature_2m_max"),
        temperature2mMin = dailyObj.requireDoubleList("temperature_2m_min"),
        precipitationProbabilityMax = dailyObj.doubleList("precipitation_probability_max"),
        windSpeed10mMax = dailyObj.doubleList("wind_speed_10m_max"),
        uvIndexMax = dailyObj.doubleList("uv_index_max"),
        sunrise = dailyObj.stringList("sunrise"),
        sunset = dailyObj.stringList("sunset"),
      ),
  )
}

fun fallbackWeather(
  selection: CitySearchResult,
  presets: List<CityWeather> = PRESET_CITIES,
): CityWeather {
  val preset =
    presets.firstOrNull { city ->
      city.id == selection.id ||
        (
          city.name.equals(selection.name, ignoreCase = true) &&
            city.countryCode.equals(selection.countryCode, ignoreCase = true)
        )
    }
  if (preset != null) return preset
  val baseTemp = jsRound(24.0 - kotlin.math.abs(selection.latitude) * 0.28)
  val fallback = presets[1]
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
