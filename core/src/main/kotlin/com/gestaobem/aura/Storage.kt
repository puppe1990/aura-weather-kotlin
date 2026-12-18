package com.gestaobem.aura

import org.json.JSONObject
import java.util.Locale

fun parseStoredSelection(raw: String?): CitySearchResult? {
  if (raw.isNullOrEmpty()) return null
  return try {
    decodeStoredSelection(JSONObject(raw))
  } catch (_: Exception) {
    null
  }
}

private fun decodeStoredSelection(parsed: JSONObject): CitySearchResult? {
  val name = parsed.opt("name") as? String
  val countryCode = parsed.opt("countryCode") as? String
  val latitude = parsed.opt("latitude") as? Number
  val longitude = parsed.opt("longitude") as? Number
  if (name.isNullOrEmpty() || countryCode == null || latitude == null || longitude == null) return null
  val lat = latitude.toDouble()
  val lon = longitude.toDouble()
  return CitySearchResult(
    id = storedSelectionId(parsed, lat, lon),
    name = name,
    countryCode = countryCode,
    admin1 = parsed.opt("admin1") as? String,
    latitude = lat,
    longitude = lon,
    timezoneOffsetMinutes = (parsed.opt("timezoneOffsetMinutes") as? Number)?.toInt(),
    kind = (parsed.opt("kind") as? String)?.takeIf { it == "bairro" || it == "city" },
  )
}

private fun storedSelectionId(
  parsed: JSONObject,
  lat: Double,
  lon: Double,
): String {
  val rawId = parsed.opt("id") as? String
  return if (!rawId.isNullOrEmpty()) rawId else String.format(Locale.US, "geo-%.4f-%.4f", lat, lon)
}

fun parseSavedCities(raw: String?): List<CityWeather> {
  if (raw.isNullOrEmpty()) return emptyList()
  return try {
    val array = org.json.JSONArray(raw)
    (0 until array.length()).mapNotNull { index ->
      runCatching { parseCityObject(array.getJSONObject(index)) }.getOrNull()
    }
  } catch (_: Exception) {
    emptyList()
  }
}

fun parseUnit(raw: String?): TemperatureUnit = TemperatureUnit.parse(raw)

fun parseLanguage(raw: String?): AppLanguage = AppLanguage.parse(raw)

fun serializeSelection(selection: CitySearchResult): String {
  val obj = JSONObject()
  obj.put("id", selection.id)
  obj.put("name", selection.name)
  obj.put("countryCode", selection.countryCode)
  selection.admin1?.let { obj.put("admin1", it) }
  obj.put("latitude", selection.latitude)
  obj.put("longitude", selection.longitude)
  selection.timezoneOffsetMinutes?.let { obj.put("timezoneOffsetMinutes", it) }
  selection.kind?.let { obj.put("kind", it) }
  return obj.toString()
}

fun cityToSearchResult(city: CityWeather): CitySearchResult =
  CitySearchResult(
    id = city.id,
    name = city.name,
    countryCode = city.countryCode,
    admin1 = city.regionLabel,
    latitude = city.latitude,
    longitude = city.longitude,
    timezoneOffsetMinutes = city.timezoneOffsetMinutes,
  )
