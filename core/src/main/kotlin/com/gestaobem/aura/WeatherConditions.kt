package com.gestaobem.aura

private val COMPASS_DIRECTIONS = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")

fun mapWmoCodeToCondition(
  code: Int,
  isDay: Boolean,
): ConditionMapping =
  when {
    code in 0..2 -> clearSkyCondition(code, isDay)
    code == 3 || code == 45 || code == 48 -> cloudCodeCondition(code)
    code in 51..57 -> ConditionMapping(WeatherCondition.DRIZZLE, "Drizzle")
    code in 80..82 -> showerCondition(isDay)
    code in 61..67 -> ConditionMapping(WeatherCondition.RAINY, "Rainy")
    code >= 95 -> ConditionMapping(WeatherCondition.THUNDERSTORMS, "Thunderstorms")
    else -> partlyCloudyCondition(isDay)
  }

private fun clearSkyCondition(
  code: Int,
  isDay: Boolean,
): ConditionMapping =
  when (code) {
    0 ->
      dayOrNight(
        isDay,
        ConditionMapping(WeatherCondition.SUNNY, "Sunny"),
        ConditionMapping(WeatherCondition.CLEAR_NIGHT, "Clear Night"),
      )
    1 ->
      dayOrNight(
        isDay,
        ConditionMapping(WeatherCondition.MOSTLY_SUNNY, "Mostly Sunny"),
        ConditionMapping(WeatherCondition.PARTLY_CLOUDY_NIGHT, "Mostly Clear"),
      )
    else -> partlyCloudyCondition(isDay)
  }

private fun dayOrNight(
  isDay: Boolean,
  day: ConditionMapping,
  night: ConditionMapping,
): ConditionMapping = if (isDay) day else night

private fun cloudCodeCondition(code: Int): ConditionMapping =
  ConditionMapping(WeatherCondition.CLOUDY, if (code >= 45) "Misty Clouds" else "Overcast")

private fun showerCondition(isDay: Boolean): ConditionMapping =
  if (isDay) {
    ConditionMapping(WeatherCondition.SCATTERED_SHOWERS, "Scattered Showers")
  } else {
    ConditionMapping(WeatherCondition.LIGHT_RAIN_NIGHT, "Light Rain Shower")
  }

private fun partlyCloudyCondition(isDay: Boolean): ConditionMapping =
  ConditionMapping(
    if (isDay) WeatherCondition.PARTLY_CLOUDY_DAY else WeatherCondition.PARTLY_CLOUDY_NIGHT,
    "Partly Cloudy",
  )

fun degreesToCompass(deg: Int): String = degreesToCompass(deg.toDouble())

fun degreesToCompass(deg: Double): String {
  val normalized = ((deg % 360.0) + 360.0) % 360.0
  val index = jsRound(normalized / 45.0) % 8
  return COMPASS_DIRECTIONS[index]
}

internal fun conditionFromCloudCover(
  cloudCover: Double?,
  isDay: Boolean,
): ConditionMapping {
  val cover = cloudCover ?: 50.0
  return when {
    cover >= 80.0 -> ConditionMapping(WeatherCondition.CLOUDY, "Overcast")
    cover >= 40.0 ->
      ConditionMapping(
        if (isDay) WeatherCondition.PARTLY_CLOUDY_DAY else WeatherCondition.PARTLY_CLOUDY_NIGHT,
        "Partly Cloudy",
      )
    isDay -> ConditionMapping(WeatherCondition.MOSTLY_SUNNY, "Mostly Sunny")
    else -> ConditionMapping(WeatherCondition.CLEAR_NIGHT, "Clear Night")
  }
}

internal fun isPrecipitationCode(code: Int): Boolean = code in 51..67 || code in 80..86 || code >= 95
