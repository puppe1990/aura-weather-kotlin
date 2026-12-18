package com.gestaobem.aura

import org.json.JSONArray
import org.json.JSONObject

internal fun parsePresetCities(json: String): List<CityWeather> {
  val array = JSONArray(json)
  return (0 until array.length()).map { index -> parseCityObject(array.getJSONObject(index)) }
}

internal fun parseCityObject(raw: JSONObject): CityWeather =
  CityWeather(
    id = raw.getString("id"),
    name = raw.getString("name"),
    countryCode = raw.getString("countryCode"),
    regionLabel = raw.optString("regionLabel", raw.optString("countryCode")),
    latitude = raw.getDouble("latitude"),
    longitude = raw.getDouble("longitude"),
    timezoneOffsetMinutes = raw.getInt("timezoneOffsetMinutes"),
    current = parsePresetCurrent(raw.getJSONObject("current")),
    hourly = parseHourly(raw.optJSONArray("hourly") ?: JSONArray()),
    daily = parseDaily(raw.optJSONArray("daily") ?: JSONArray()),
    alerts = parseAlerts(raw.optJSONArray("alerts") ?: JSONArray()),
    radarHotspots = parseHotspots(raw.optJSONArray("radarHotspots") ?: JSONArray()),
    isLiveFetched = raw.optBoolean("isLiveFetched", false),
  )

private fun parsePresetCurrent(current: JSONObject): CurrentWeather =
  CurrentWeather(
    tempC = current.getDouble("tempC").toInt(),
    feelsLikeC = current.getDouble("feelsLikeC").toInt(),
    condition = WeatherCondition.fromWire(current.getString("condition")),
    conditionText = current.getString("conditionText"),
    summaryNote = current.getString("summaryNote"),
    humidity = current.getDouble("humidity").toInt(),
    windKmh = current.getDouble("windKmh").toInt(),
    windDirection = current.getString("windDirection"),
    precipChance = current.getDouble("precipChance").toInt(),
    airQuality = current.getDouble("airQuality").toInt(),
    uvIndex = current.getDouble("uvIndex").toInt(),
  )

private fun parseHourly(array: JSONArray): List<HourlyPoint> =
  (0 until array.length()).map { index ->
    val item = array.getJSONObject(index)
    HourlyPoint(
      timeLabel = item.getString("timeLabel"),
      tempC = item.getDouble("tempC").toInt(),
      condition = WeatherCondition.fromWire(item.getString("condition")),
      precipChance = item.getDouble("precipChance").toInt(),
      windKmh = item.getDouble("windKmh").toInt(),
      humidity = item.getDouble("humidity").toInt(),
    )
  }

private fun parseDaily(array: JSONArray): List<DailyOutlook> =
  (0 until array.length()).map { index ->
    val item = array.getJSONObject(index)
    DailyOutlook(
      dayLabel = item.getString("dayLabel"),
      condition = WeatherCondition.fromWire(item.getString("condition")),
      conditionText = item.getString("conditionText"),
      highC = item.getDouble("highC").toInt(),
      lowC = item.getDouble("lowC").toInt(),
      precipChance = item.getDouble("precipChance").toInt(),
      windKmh = item.getDouble("windKmh").toInt(),
      uvMax = item.getDouble("uvMax").toInt(),
      sunrise = item.getString("sunrise"),
      sunset = item.getString("sunset"),
    )
  }

private fun parseAlerts(array: JSONArray): List<WeatherAlert> =
  (0 until array.length()).map { index ->
    val item = array.getJSONObject(index)
    WeatherAlert(
      id = item.getString("id"),
      title = item.getString("title"),
      severity = item.getString("severity"),
      timeframe = item.getString("timeframe"),
      description = item.getString("description"),
    )
  }

private fun parseHotspots(array: JSONArray): List<RadarHotspot> =
  (0 until array.length()).map { index ->
    val item = array.getJSONObject(index)
    RadarHotspot(
      x = item.getDouble("x"),
      y = item.getDouble("y"),
      radius = item.getDouble("radius"),
      intensity = item.getDouble("intensity"),
    )
  }

internal fun parseNeighborhoods(json: String): List<Neighborhood> {
  val array = JSONArray(json)
  return (0 until array.length()).map { index ->
    val item = array.getJSONObject(index)
    Neighborhood(
      name = item.getString("name"),
      latitude = item.getDouble("latitude"),
      longitude = item.getDouble("longitude"),
    )
  }
}

val PRESET_CITIES: List<CityWeather> by lazy { parsePresetCities(PRESET_CITIES_JSON) }

val SAO_PAULO_NEIGHBORHOODS: List<Neighborhood> by lazy {
  parseNeighborhoods(SAO_PAULO_NEIGHBORHOODS_JSON)
}
