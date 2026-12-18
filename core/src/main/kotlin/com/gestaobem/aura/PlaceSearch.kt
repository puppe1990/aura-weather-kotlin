package com.gestaobem.aura

import org.json.JSONObject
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
  return rankNeighborhoods(neighborhoods, normalized).take(limit).map { neighborhoodToResult(it) }
}

private fun rankNeighborhoods(
  neighborhoods: List<Neighborhood>,
  normalizedQuery: String,
): List<Neighborhood> {
  val startsWith = neighborhoods.filter { normalizePlaceName(it.name).startsWith(normalizedQuery) }
  val contains = neighborhoods.filter { isSubstringMatch(it.name, normalizedQuery) }
  return startsWith + contains
}

private fun isSubstringMatch(
  name: String,
  normalizedQuery: String,
): Boolean {
  val normalizedName = normalizePlaceName(name)
  return !normalizedName.startsWith(normalizedQuery) && normalizedName.contains(normalizedQuery)
}

private fun neighborhoodToResult(neighborhood: Neighborhood): CitySearchResult =
  CitySearchResult(
    id = "sao-paulo-bairro-${normalizePlaceName(neighborhood.name).replace(Regex("\\s+"), "-")}",
    name = neighborhood.name,
    countryCode = "BR",
    admin1 = "São Paulo",
    latitude = neighborhood.latitude,
    longitude = neighborhood.longitude,
    timezoneOffsetMinutes = -180,
    kind = "bairro",
  )

fun searchLocalPlaces(query: String): List<CitySearchResult> =
  searchLocalCities(query, PRESET_CITIES) + searchSaoPauloNeighborhoods(query)

private val NEIGHBORHOOD_PATTERN = Regex("distrito|bairro|subúrbio|suburb|neighbo", RegexOption.IGNORE_CASE)
private val CITY_PATTERN = Regex("cidade|city", RegexOption.IGNORE_CASE)

fun parseReverseGeocode(data: JSONObject?): ReverseGeocodeResult? {
  if (data == null) return null
  val admins = reversedAdministrativeEntries(data)
  val neighborhood = admins.firstOrNull { isNeighborhoodEntry(it) }
  val city = admins.firstOrNull { isCityEntry(it) }
  val name = pickPlaceName(data, neighborhood, city) ?: return null
  val admin1 = jsonName(city) ?: nonEmptyString(data, "principalSubdivision")
  return ReverseGeocodeResult(name, admin1, nonEmptyString(data, "countryCode"))
}

private fun reversedAdministrativeEntries(data: JSONObject): List<JSONObject> {
  val array = data.optJSONObject("localityInfo")?.optJSONArray("administrative") ?: return emptyList()
  return (0 until array.length()).mapNotNull { array.optJSONObject(it) }.reversed()
}

private fun isNeighborhoodEntry(entry: JSONObject): Boolean =
  NEIGHBORHOOD_PATTERN.containsMatchIn(entry.optString("description"))

private fun isCityEntry(entry: JSONObject): Boolean =
  !isNeighborhoodEntry(entry) && CITY_PATTERN.containsMatchIn(entry.optString("description"))

private fun pickPlaceName(
  data: JSONObject,
  neighborhood: JSONObject?,
  city: JSONObject?,
): String? =
  jsonName(neighborhood)
    ?: jsonName(city)
    ?: nonEmptyString(data, "locality")
    ?: nonEmptyString(data, "city")

private fun jsonName(entry: JSONObject?): String? = nonEmptyString(entry, "name")

private fun nonEmptyString(
  obj: JSONObject?,
  key: String,
): String? = obj?.optString(key)?.takeIf { it.isNotEmpty() }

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
  val bairroNames = bairroNameSet(directMatches)
  val seen = directMatches.map { dedupeKey(it) }.toMutableSet()
  val merged = directMatches.toMutableList()
  for (result in prioritized) {
    if (shouldSkipRemote(result, bairroNames)) continue
    if (seen.add(dedupeKey(result))) merged.add(result)
  }
  return merged.take(limit)
}

private fun bairroNameSet(directMatches: List<CitySearchResult>): Set<String> =
  directMatches.filter { it.kind == "bairro" }.map { normalizePlaceName(it.name) }.toSet()

private fun shouldSkipRemote(
  result: CitySearchResult,
  bairroNames: Set<String>,
): Boolean {
  val isSpCity =
    result.countryCode == "BR" && normalizePlaceName(result.admin1 ?: "").contains("sao paulo")
  return isSpCity && normalizePlaceName(result.name) in bairroNames
}

fun parseGeocodingResponse(json: JSONObject): List<CitySearchResult> {
  val results = json.optJSONArray("results") ?: return emptyList()
  return (0 until results.length()).mapNotNull { index ->
    results.optJSONObject(index)?.let { geocodingItemToResult(it) }
  }
}

private fun geocodingItemToResult(item: JSONObject): CitySearchResult? {
  val name = item.optString("name")
  if (name.isEmpty()) return null
  val countryRaw = item.optString("country_code")
  val countryForId = if (countryRaw.isEmpty()) "xx" else countryRaw.lowercase()
  return CitySearchResult(
    id = "${name.lowercase().replace(Regex("\\s+"), "-")}-$countryForId-${item.opt("id")}",
    name = name,
    countryCode = if (countryRaw.isEmpty()) "INTL" else countryRaw.uppercase(),
    admin1 = item.optString("admin1").takeIf { it.isNotEmpty() },
    latitude = item.getDouble("latitude"),
    longitude = item.getDouble("longitude"),
  )
}

fun searchLocalCities(
  query: String,
  cities: List<CityWeather> = PRESET_CITIES,
): List<CitySearchResult> {
  val trimmed = query.trim().lowercase()
  if (trimmed.isEmpty()) return cities.map { cityToSearchResult(it) }
  return cities.filter { city -> matchesCity(city, trimmed) }.map { cityToSearchResult(it) }
}

private fun matchesCity(
  city: CityWeather,
  query: String,
): Boolean =
  city.name.lowercase().contains(query) ||
    city.countryCode.lowercase().contains(query) ||
    city.regionLabel.lowercase().contains(query)
