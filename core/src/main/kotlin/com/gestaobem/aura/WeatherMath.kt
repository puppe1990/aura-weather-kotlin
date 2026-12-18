package com.gestaobem.aura

internal fun jsRound(value: Double): Int = Math.floor(value + 0.5).toInt()

fun convertTemp(
  tempC: Int,
  unit: TemperatureUnit,
): Int = if (unit == TemperatureUnit.F) jsRound(tempC * 9.0 / 5.0 + 32.0) else jsRound(tempC.toDouble())

fun formatTemp(
  tempC: Int,
  unit: TemperatureUnit,
  includeUnit: Boolean = false,
): String = "${convertTemp(tempC, unit)}°${if (includeUnit) unit.name else ""}"

fun convertWindSpeed(
  kmh: Int,
  unit: TemperatureUnit,
): WindSpeed =
  if (unit == TemperatureUnit.F) {
    WindSpeed(jsRound(kmh * 0.621371), "mph")
  } else {
    WindSpeed(jsRound(kmh.toDouble()), "km/h")
  }

fun getAqiStatus(aqi: Int): AqiStatus =
  when {
    aqi <= 50 -> AqiStatus("Good", "good")
    aqi <= 100 -> AqiStatus("Moderate", "moderate")
    else -> AqiStatus("Unhealthy", "poor")
  }

fun getUvStatus(uv: Int): UvStatus =
  when {
    uv <= 2 -> UvStatus("Low", "low")
    uv <= 5 -> UvStatus("Moderate", "moderate")
    else -> UvStatus("High", "high")
  }

fun paginateHourly(
  hourly: List<HourlyPoint>,
  startIndex: Int,
  visibleCount: Int,
): HourlyPage {
  if (hourly.isEmpty() || visibleCount <= 0) return HourlyPage(emptyList(), 0, 0)
  val maxStart = maxOf(0, hourly.size - visibleCount)
  val clampedStart = maxOf(0, minOf(startIndex, maxStart))
  return HourlyPage(hourly.drop(clampedStart).take(visibleCount), clampedStart, maxStart)
}
