package com.gestaobem.aura

fun normalizeOpenMeteoResponse(
  city: CitySearchResult,
  payload: OpenMeteoRawPayload,
  aqiValue: Int = 38,
): CityWeather {
  val offsetMinutes = jsRound(payload.utcOffsetSeconds / 60.0)
  val currentCondition = resolveCurrentCondition(payload)
  val hourly = normalizeHourlySlice(payload, startHourIndex(payload, offsetMinutes))
  val daily = normalizeDailySlice(payload)
  val currentPrecipRaw = resolveCurrentPrecip(payload, hourly)
  val currentPrecip = jsRound(currentPrecipRaw)
  return buildCityWeather(
    city = city,
    payload = payload,
    offsetMinutes = offsetMinutes,
    currentCondition = currentCondition,
    hourly = hourly,
    daily = daily,
    currentPrecip = currentPrecip,
    currentPrecipRaw = currentPrecipRaw,
    aqiValue = aqiValue,
  )
}

private fun resolveCurrentCondition(payload: OpenMeteoRawPayload): ConditionMapping {
  val current = payload.current
  val isDay = current.isDay == 1
  val mapped = mapWmoCodeToCondition(current.weatherCode, isDay)
  val hasRainNow = (current.precipitation ?: 0.0) >= 0.1
  return if (isPrecipitationCode(current.weatherCode) && !hasRainNow) {
    conditionFromCloudCover(current.cloudCover, isDay)
  } else {
    mapped
  }
}

private fun startHourIndex(
  payload: OpenMeteoRawPayload,
  offsetMinutes: Int,
): Int {
  val prefix = (payload.current.time ?: utcIsoOfNow(offsetMinutes)).take(13)
  val index = payload.hourly.time.indexOfFirst { it.take(13) >= prefix }
  return if (index < 0) 0 else index
}

private fun normalizeHourlySlice(
  payload: OpenMeteoRawPayload,
  startIdx: Int,
): List<HourlyPoint> {
  val end = minOf(startIdx + 12, payload.hourly.time.size)
  return (startIdx until end).map { absIdx -> hourlyPointAt(payload, absIdx) }
}

private fun hourlyPointAt(
  payload: OpenMeteoRawPayload,
  index: Int,
): HourlyPoint {
  val hourNum =
    payload.hourly.time[index]
      .substring(11, 13)
      .toInt()
  val isDay =
    payload.hourly.isDay
      ?.getOrNull(index)
      ?.let { it == 1 } ?: (hourNum in 6..17)
  val mapped = mapWmoCodeToCondition(payload.hourly.weatherCode.getOrNull(index) ?: 0, isDay)
  return HourlyPoint(
    timeLabel = formatHourFrom24(hourNum),
    tempC = jsRound(payload.hourly.temperature2m.getOrNull(index) ?: payload.current.temperature2m),
    condition = mapped.condition,
    precipChance = jsRound(payload.hourly.precipitationProbability.getOrNull(index) ?: 0.0),
    windKmh = jsRound(payload.hourly.windSpeed10m?.getOrNull(index) ?: payload.current.windSpeed10m),
    humidity = jsRound(payload.hourly.relativeHumidity2m?.getOrNull(index) ?: payload.current.relativeHumidity2m),
  )
}

private fun normalizeDailySlice(payload: OpenMeteoRawPayload): List<DailyOutlook> {
  val count = minOf(7, payload.daily.time.size)
  return (0 until count).map { index -> dailyOutlookAt(payload, index) }
}

private fun dailyOutlookAt(
  payload: OpenMeteoRawPayload,
  index: Int,
): DailyOutlook {
  val daily = payload.daily
  val mapped = mapWmoCodeToCondition(daily.weatherCode.getOrNull(index) ?: 1, true)
  return DailyOutlook(
    dayLabel = dayLabelFromIso(daily.time[index]),
    condition = mapped.condition,
    conditionText = mapped.text,
    highC = jsRound(daily.temperature2mMax.getOrNull(index) ?: 24.0),
    lowC = jsRound(daily.temperature2mMin.getOrNull(index) ?: 16.0),
    precipChance = jsRound(daily.precipitationProbabilityMax?.getOrNull(index) ?: 15.0),
    windKmh = jsRound(daily.windSpeed10mMax?.getOrNull(index) ?: 14.0),
    uvMax = jsRound(daily.uvIndexMax?.getOrNull(index) ?: 5.0),
    sunrise = sliceClock(daily.sunrise?.getOrNull(index), "05:45"),
    sunset = sliceClock(daily.sunset?.getOrNull(index), "18:30"),
  )
}

private fun resolveCurrentPrecip(
  payload: OpenMeteoRawPayload,
  hourly: List<HourlyPoint>,
): Double = payload.current.precipitationProbability ?: hourly.firstOrNull()?.precipChance?.toDouble() ?: 15.0

private fun buildCityWeather(
  city: CitySearchResult,
  payload: OpenMeteoRawPayload,
  offsetMinutes: Int,
  currentCondition: ConditionMapping,
  hourly: List<HourlyPoint>,
  daily: List<DailyOutlook>,
  currentPrecip: Int,
  currentPrecipRaw: Double,
  aqiValue: Int,
): CityWeather =
  CityWeather(
    id = city.id,
    name = city.name,
    countryCode = city.countryCode,
    regionLabel = city.admin1 ?: city.countryCode,
    latitude = city.latitude,
    longitude = city.longitude,
    timezoneOffsetMinutes = offsetMinutes,
    current = buildCurrentWeather(payload, currentCondition, currentPrecip, aqiValue),
    hourly = hourly,
    daily = daily,
    alerts = buildAlerts(city, currentPrecip),
    radarHotspots = buildRadarHotspots(currentPrecipRaw),
    isLiveFetched = true,
  )

private fun buildCurrentWeather(
  payload: OpenMeteoRawPayload,
  condition: ConditionMapping,
  currentPrecip: Int,
  aqiValue: Int,
): CurrentWeather {
  val current = payload.current
  return CurrentWeather(
    tempC = jsRound(current.temperature2m),
    feelsLikeC = jsRound(current.apparentTemperature),
    condition = condition.condition,
    conditionText = condition.text,
    summaryNote = buildSummaryNote(condition, currentPrecip, current.windDirection10m),
    humidity = jsRound(current.relativeHumidity2m),
    windKmh = jsRound(current.windSpeed10m),
    windDirection = degreesToCompass(current.windDirection10m),
    precipChance = currentPrecip,
    airQuality = aqiValue,
    uvIndex = jsRound(current.uvIndex ?: 0.0),
  )
}

private fun buildSummaryNote(
  condition: ConditionMapping,
  currentPrecip: Int,
  windDirectionDegrees: Double,
): String =
  when {
    currentPrecip >= 50 -> "Precipitation likely over the next several hours ($currentPrecip% chance)"
    isClearCondition(condition.condition) -> "Clear skies expected with calm conditions through the period"
    else -> "${condition.text} conditions continuing with gentle ${degreesToCompass(windDirectionDegrees)} winds"
  }

private fun isClearCondition(condition: WeatherCondition): Boolean =
  condition == WeatherCondition.SUNNY ||
    condition == WeatherCondition.MOSTLY_SUNNY ||
    condition == WeatherCondition.CLEAR_NIGHT

private fun buildAlerts(
  city: CitySearchResult,
  currentPrecip: Int,
): List<WeatherAlert> =
  if (currentPrecip >= 60) {
    listOf(
      WeatherAlert(
        id = "${city.id}-rain-adv",
        title = "Precipitation Advisory",
        severity = "advisory",
        timeframe = "Next 3 hours",
        description = "Elevated chance of showers ($currentPrecip%) in ${city.name}.",
      ),
    )
  } else {
    emptyList()
  }

private fun buildRadarHotspots(currentPrecipRaw: Double): List<RadarHotspot> =
  listOf(
    RadarHotspot(48.0, 42.0, 18.0, minOf(1.0, maxOf(0.25, currentPrecipRaw / 100.0))),
    RadarHotspot(64.0, 58.0, 14.0, minOf(0.9, maxOf(0.2, currentPrecipRaw / 120.0))),
    RadarHotspot(34.0, 66.0, 11.0, 0.35),
  )

private fun sliceClock(
  iso: String?,
  fallback: String,
): String = if (iso != null && iso.length >= 16) iso.substring(11, 16) else fallback
