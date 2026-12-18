package com.gestaobem.aura

enum class TemperatureUnit {
  C,
  F,
  ;

  companion object {
    fun parse(raw: String?): TemperatureUnit = if (raw == "F") F else C
  }
}

enum class AppLanguage(
  val wire: String,
) {
  EN("en"),
  PT_BR("pt-BR"),
  ;

  fun toggled(): AppLanguage = if (this == EN) PT_BR else EN

  companion object {
    fun parse(raw: String?): AppLanguage = if (raw != null && raw.startsWith("pt", ignoreCase = true)) PT_BR else EN
  }
}

enum class WeatherCondition(
  val wire: String,
) {
  LIGHT_RAIN_NIGHT("light-rain-night"),
  CLEAR_NIGHT("clear-night"),
  PARTLY_CLOUDY_NIGHT("partly-cloudy-night"),
  PARTLY_CLOUDY_DAY("partly-cloudy-day"),
  SUNNY("sunny"),
  MOSTLY_SUNNY("mostly-sunny"),
  RAINY("rainy"),
  DRIZZLE("drizzle"),
  SCATTERED_SHOWERS("scattered-showers"),
  THUNDERSTORMS("thunderstorms"),
  CLOUDY("cloudy"),
  ;

  companion object {
    fun fromWire(value: String): WeatherCondition = entries.firstOrNull { it.wire == value } ?: CLOUDY
  }
}

enum class RadarLayer(
  val wire: String,
) {
  PRECIPITATION("precipitation"),
  WIND("wind"),
  TEMPERATURE("temperature"),
  ;

  fun next(): RadarLayer = entries[(ordinal + 1) % entries.size]

  companion object {
    fun fromWire(value: String): RadarLayer = entries.firstOrNull { it.wire == value } ?: PRECIPITATION
  }
}

data class WindSpeed(
  val value: Int,
  val label: String,
)

data class HourlyPoint(
  val timeLabel: String,
  val tempC: Int,
  val condition: WeatherCondition,
  val precipChance: Int,
  val windKmh: Int,
  val humidity: Int,
)

data class DailyOutlook(
  val dayLabel: String,
  val condition: WeatherCondition,
  val conditionText: String,
  val highC: Int,
  val lowC: Int,
  val precipChance: Int,
  val windKmh: Int,
  val uvMax: Int,
  val sunrise: String,
  val sunset: String,
)

data class WeatherAlert(
  val id: String,
  val title: String,
  val severity: String,
  val timeframe: String,
  val description: String,
)

data class RadarHotspot(
  val x: Double,
  val y: Double,
  val radius: Double,
  val intensity: Double,
)

data class CurrentWeather(
  val tempC: Int,
  val feelsLikeC: Int,
  val condition: WeatherCondition,
  val conditionText: String,
  val summaryNote: String,
  val humidity: Int,
  val windKmh: Int,
  val windDirection: String,
  val precipChance: Int,
  val airQuality: Int,
  val uvIndex: Int,
)

data class CityWeather(
  val id: String,
  val name: String,
  val countryCode: String,
  val regionLabel: String,
  val latitude: Double,
  val longitude: Double,
  val timezoneOffsetMinutes: Int,
  val current: CurrentWeather,
  val hourly: List<HourlyPoint>,
  val daily: List<DailyOutlook>,
  val alerts: List<WeatherAlert>,
  val radarHotspots: List<RadarHotspot>,
  val isLiveFetched: Boolean = false,
)

data class CitySearchResult(
  val id: String,
  val name: String,
  val countryCode: String,
  val admin1: String? = null,
  val latitude: Double,
  val longitude: Double,
  val timezoneOffsetMinutes: Int? = null,
  val kind: String? = null,
)

data class Neighborhood(
  val name: String,
  val latitude: Double,
  val longitude: Double,
)

data class FormattedClock(
  val time: String,
  val time24: String,
  val seconds: String,
  val period: String,
  val gmtLabel: String,
  val dateLabel: String,
  val progress: Double,
)

data class AqiStatus(
  val label: String,
  val tone: String,
)

data class UvStatus(
  val label: String,
  val tone: String,
)

data class ConditionMapping(
  val condition: WeatherCondition,
  val text: String,
)

data class ReverseGeocodeResult(
  val name: String,
  val admin1: String? = null,
  val countryCode: String? = null,
)

data class HourlyPage(
  val items: List<HourlyPoint>,
  val clampedStart: Int,
  val maxStart: Int,
)

data class OpenMeteoCurrent(
  val time: String? = null,
  val temperature2m: Double,
  val apparentTemperature: Double,
  val relativeHumidity2m: Double,
  val precipitationProbability: Double? = null,
  val precipitation: Double? = null,
  val cloudCover: Double? = null,
  val weatherCode: Int,
  val windSpeed10m: Double,
  val windDirection10m: Double,
  val isDay: Int,
  val uvIndex: Double? = null,
)

data class OpenMeteoHourly(
  val time: List<String>,
  val temperature2m: List<Double>,
  val precipitationProbability: List<Double>,
  val weatherCode: List<Int>,
  val windSpeed10m: List<Double>? = null,
  val relativeHumidity2m: List<Double>? = null,
  val isDay: List<Int>? = null,
)

data class OpenMeteoDaily(
  val time: List<String>,
  val weatherCode: List<Int>,
  val temperature2mMax: List<Double>,
  val temperature2mMin: List<Double>,
  val precipitationProbabilityMax: List<Double>? = null,
  val windSpeed10mMax: List<Double>? = null,
  val uvIndexMax: List<Double>? = null,
  val sunrise: List<String>? = null,
  val sunset: List<String>? = null,
)

data class OpenMeteoRawPayload(
  val utcOffsetSeconds: Int,
  val current: OpenMeteoCurrent,
  val hourly: OpenMeteoHourly,
  val daily: OpenMeteoDaily,
)
