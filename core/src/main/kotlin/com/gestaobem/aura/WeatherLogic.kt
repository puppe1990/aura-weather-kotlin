package com.gestaobem.aura

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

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

fun formatGmtOffset(offsetMinutes: Int): String {
  val sign = if (offsetMinutes >= 0) "+" else "-"
  val absMinutes = kotlin.math.abs(offsetMinutes)
  val hours = absMinutes / 60
  val minutes = absMinutes % 60
  return if (minutes == 0) {
    "GMT $sign$hours"
  } else {
    "GMT $sign$hours:${minutes.toString().padStart(2, '0')}"
  }
}

private val WEEKDAYS = listOf("SUNDAY", "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY")
private val MONTHS = listOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")
private val PT_WEEKDAYS =
  mapOf(
    "SUNDAY" to "domingo",
    "MONDAY" to "segunda",
    "TUESDAY" to "terça",
    "WEDNESDAY" to "quarta",
    "THURSDAY" to "quinta",
    "FRIDAY" to "sexta",
    "SATURDAY" to "sábado",
  )
private val PT_MONTHS =
  mapOf(
    "JAN" to "jan",
    "FEB" to "fev",
    "MAR" to "mar",
    "APR" to "abr",
    "MAY" to "mai",
    "JUN" to "jun",
    "JUL" to "jul",
    "AUG" to "ago",
    "SEP" to "set",
    "OCT" to "out",
    "NOV" to "nov",
    "DEC" to "dez",
  )
private val PT_WEEKDAYS_SHORT =
  mapOf(
    "SUN" to "dom",
    "MON" to "seg",
    "TUE" to "ter",
    "WED" to "qua",
    "THU" to "qui",
    "FRI" to "sex",
    "SAT" to "sáb",
  )
private val SHORT_WEEKDAYS = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
private val SHORT_MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

fun translateDayLabel(
  dayLabel: String,
  language: AppLanguage,
): String {
  if (language == AppLanguage.EN) return dayLabel
  val match = Regex("^(\\w+), (\\w+) (\\d+)$").find(dayLabel) ?: return dayLabel
  val (weekday, month, day) = match.destructured
  val shortWeekday = PT_WEEKDAYS_SHORT[weekday.uppercase()] ?: weekday
  val shortMonth = PT_MONTHS[month.uppercase()] ?: month
  return "$shortWeekday, $day $shortMonth"
}

fun formatHourFrom24(hour24: Int): String {
  val period = if (hour24 >= 12) "PM" else "AM"
  val hour = hour24 % 12
  val hour12 = if (hour == 0) 12 else hour
  return "$hour12 $period"
}

fun formatDayLabel(date: Date): String {
  val calendar = utcCalendar(date.time)
  val weekday = SHORT_WEEKDAYS[calendar.get(Calendar.DAY_OF_WEEK) - 1]
  val month = SHORT_MONTHS[calendar.get(Calendar.MONTH)]
  return "$weekday, $month ${calendar.get(Calendar.DAY_OF_MONTH)}"
}

fun alignPresetForecastToNow(
  city: CityWeather,
  nowMs: Long = System.currentTimeMillis(),
): CityWeather {
  val shifted = utcCalendar(nowMs + city.timezoneOffsetMinutes * 60_000L)
  val baseHour = shifted.get(Calendar.HOUR_OF_DAY)
  val baseDay = utcCalendar(shifted.timeInMillis)
  baseDay.set(Calendar.HOUR_OF_DAY, 0)
  baseDay.set(Calendar.MINUTE, 0)
  baseDay.set(Calendar.SECOND, 0)
  baseDay.set(Calendar.MILLISECOND, 0)
  return city.copy(
    hourly =
      city.hourly.mapIndexed { index, point ->
        point.copy(timeLabel = formatHourFrom24((baseHour + index) % 24))
      },
    daily =
      city.daily.mapIndexed { index, day ->
        val dayCal = utcCalendar(baseDay.timeInMillis)
        dayCal.add(Calendar.DAY_OF_YEAR, index)
        day.copy(dayLabel = formatDayLabel(dayCal.time))
      },
  )
}

fun formatHourLabel(
  timeLabel: String,
  language: AppLanguage,
): String {
  if (language == AppLanguage.EN) return timeLabel
  val match = Regex("^(\\d{1,2}) (AM|PM)$").find(timeLabel) ?: return timeLabel
  var hours = match.groupValues[1].toInt() % 12
  if (match.groupValues[2] == "PM") hours += 12
  return "${hours}h"
}

fun getCityLocalTime(
  timezoneOffsetMinutes: Int,
  nowMs: Long = System.currentTimeMillis(),
  language: AppLanguage = AppLanguage.EN,
): FormattedClock {
  val gmtLabel = formatGmtOffset(timezoneOffsetMinutes)
  val shifted = utcCalendar(nowMs + timezoneOffsetMinutes * 60_000L)
  val hours24 = shifted.get(Calendar.HOUR_OF_DAY)
  val minutes = shifted.get(Calendar.MINUTE)
  val seconds = shifted.get(Calendar.SECOND)
  val period = if (hours24 >= 12) "PM" else "AM"
  val hour = hours24 % 12
  val hours12 = if (hour == 0) 12 else hour
  val time = "$hours12:${minutes.toString().padStart(2, '0')}"
  val time24 = "${hours24.toString().padStart(2, '0')}:${minutes.toString().padStart(2, '0')}"
  val day = shifted.get(Calendar.DAY_OF_MONTH)
  val weekday = WEEKDAYS[shifted.get(Calendar.DAY_OF_WEEK) - 1]
  val month = MONTHS[shifted.get(Calendar.MONTH)]
  val dateLabel =
    if (language == AppLanguage.PT_BR) {
      "${PT_WEEKDAYS[weekday]}, $day ${PT_MONTHS[month]}"
    } else {
      "$weekday, $month $day"
    }
  val progress = ((hours24 % 12) + minutes / 60.0 + seconds / 3600.0) / 12.0
  return FormattedClock(
    time = time,
    time24 = time24,
    seconds = seconds.toString().padStart(2, '0'),
    period = period,
    gmtLabel = gmtLabel,
    dateLabel = dateLabel,
    progress = progress,
  )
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

fun searchLocalCities(
  query: String,
  cities: List<CityWeather> = PRESET_CITIES,
): List<CitySearchResult> {
  val trimmed = query.trim().lowercase()
  if (trimmed.isEmpty()) return cities.map { cityToSearchResult(it) }
  return cities
    .filter { city ->
      city.name.lowercase().contains(trimmed) ||
        city.countryCode.lowercase().contains(trimmed) ||
        city.regionLabel.lowercase().contains(trimmed)
    }.map { cityToSearchResult(it) }
}

fun mapWmoCodeToCondition(
  code: Int,
  isDay: Boolean,
): ConditionMapping =
  when {
    code == 0 ->
      if (isDay) {
        ConditionMapping(WeatherCondition.SUNNY, "Sunny")
      } else {
        ConditionMapping(WeatherCondition.CLEAR_NIGHT, "Clear Night")
      }
    code == 1 ->
      if (isDay) {
        ConditionMapping(WeatherCondition.MOSTLY_SUNNY, "Mostly Sunny")
      } else {
        ConditionMapping(WeatherCondition.PARTLY_CLOUDY_NIGHT, "Mostly Clear")
      }
    code == 2 ->
      if (isDay) {
        ConditionMapping(WeatherCondition.PARTLY_CLOUDY_DAY, "Partly Cloudy")
      } else {
        ConditionMapping(WeatherCondition.PARTLY_CLOUDY_NIGHT, "Partly Cloudy")
      }
    code == 3 || code == 45 || code == 48 ->
      ConditionMapping(WeatherCondition.CLOUDY, if (code >= 45) "Misty Clouds" else "Overcast")
    code in 51..57 -> ConditionMapping(WeatherCondition.DRIZZLE, "Drizzle")
    code in 80..82 ->
      if (isDay) {
        ConditionMapping(WeatherCondition.SCATTERED_SHOWERS, "Scattered Showers")
      } else {
        ConditionMapping(WeatherCondition.LIGHT_RAIN_NIGHT, "Light Rain Shower")
      }
    code in 61..67 -> ConditionMapping(WeatherCondition.RAINY, "Rainy")
    code >= 95 -> ConditionMapping(WeatherCondition.THUNDERSTORMS, "Thunderstorms")
    else ->
      if (isDay) {
        ConditionMapping(WeatherCondition.PARTLY_CLOUDY_DAY, "Partly Cloudy")
      } else {
        ConditionMapping(WeatherCondition.PARTLY_CLOUDY_NIGHT, "Partly Cloudy")
      }
  }

fun degreesToCompass(deg: Int): String = degreesToCompass(deg.toDouble())

fun degreesToCompass(deg: Double): String {
  val directions = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
  val normalized = ((deg % 360.0) + 360.0) % 360.0
  val index = jsRound(normalized / 45.0) % 8
  return directions[index]
}

private fun conditionFromCloudCover(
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

private fun isPrecipitationCode(code: Int): Boolean = code in 51..67 || code in 80..86 || code >= 95

fun normalizeOpenMeteoResponse(
  city: CitySearchResult,
  payload: OpenMeteoRawPayload,
  aqiValue: Int = 38,
): CityWeather {
  val offsetMinutes = jsRound(payload.utcOffsetSeconds / 60.0)
  val currentMapped = mapWmoCodeToCondition(payload.current.weatherCode, payload.current.isDay == 1)
  val hasRainNow = (payload.current.precipitation ?: 0.0) >= 0.1
  val currentCondition =
    if (isPrecipitationCode(payload.current.weatherCode) && !hasRainNow) {
      conditionFromCloudCover(payload.current.cloudCover, payload.current.isDay == 1)
    } else {
      currentMapped
    }

  val nowIso = utcIsoOfNow(offsetMinutes)
  val currentLocalIsoPrefix = (payload.current.time ?: nowIso).take(13)
  var startIdx = payload.hourly.time.indexOfFirst { it.take(13) >= currentLocalIsoPrefix }
  if (startIdx < 0) startIdx = 0

  val hourly =
    (startIdx until minOf(startIdx + 12, payload.hourly.time.size)).map { absIdx ->
      val iso = payload.hourly.time[absIdx]
      val hourNum = iso.substring(11, 13).toInt()
      val isDay =
        payload.hourly.isDay
          ?.getOrNull(absIdx)
          ?.let { it == 1 } ?: (hourNum in 6..17)
      val mapped = mapWmoCodeToCondition(payload.hourly.weatherCode.getOrNull(absIdx) ?: 0, isDay)
      HourlyPoint(
        timeLabel = formatHourFrom24(hourNum),
        tempC = jsRound(payload.hourly.temperature2m.getOrNull(absIdx) ?: payload.current.temperature2m),
        condition = mapped.condition,
        precipChance = jsRound(payload.hourly.precipitationProbability.getOrNull(absIdx) ?: 0.0),
        windKmh = jsRound(payload.hourly.windSpeed10m?.getOrNull(absIdx) ?: payload.current.windSpeed10m),
        humidity =
          jsRound(
            payload.hourly.relativeHumidity2m?.getOrNull(absIdx) ?: payload.current.relativeHumidity2m,
          ),
      )
    }

  val daily =
    (0 until minOf(7, payload.daily.time.size)).map { idx ->
      val dayLabel = dayLabelFromIso(payload.daily.time[idx])
      val mapped = mapWmoCodeToCondition(payload.daily.weatherCode.getOrNull(idx) ?: 1, true)
      val sunriseIso = payload.daily.sunrise?.getOrNull(idx)
      val sunsetIso = payload.daily.sunset?.getOrNull(idx)
      DailyOutlook(
        dayLabel = dayLabel,
        condition = mapped.condition,
        conditionText = mapped.text,
        highC = jsRound(payload.daily.temperature2mMax.getOrNull(idx) ?: 24.0),
        lowC = jsRound(payload.daily.temperature2mMin.getOrNull(idx) ?: 16.0),
        precipChance = jsRound(payload.daily.precipitationProbabilityMax?.getOrNull(idx) ?: 15.0),
        windKmh = jsRound(payload.daily.windSpeed10mMax?.getOrNull(idx) ?: 14.0),
        uvMax = jsRound(payload.daily.uvIndexMax?.getOrNull(idx) ?: 5.0),
        sunrise = sliceClock(sunriseIso, "05:45"),
        sunset = sliceClock(sunsetIso, "18:30"),
      )
    }

  val currentPrecipRaw =
    payload.current.precipitationProbability ?: hourly.firstOrNull()?.precipChance?.toDouble() ?: 15.0
  val currentPrecip = jsRound(currentPrecipRaw)
  val isClearNow =
    currentCondition.condition == WeatherCondition.SUNNY ||
      currentCondition.condition == WeatherCondition.MOSTLY_SUNNY ||
      currentCondition.condition == WeatherCondition.CLEAR_NIGHT
  val summaryNote =
    when {
      currentPrecip >= 50 ->
        "Precipitation likely over the next several hours ($currentPrecip% chance)"
      isClearNow -> "Clear skies expected with calm conditions through the period"
      else ->
        "${currentCondition.text} conditions continuing with gentle ${degreesToCompass(
          payload.current.windDirection10m,
        )} winds"
    }
  val alerts =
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

  return CityWeather(
    id = city.id,
    name = city.name,
    countryCode = city.countryCode,
    regionLabel = city.admin1 ?: city.countryCode,
    latitude = city.latitude,
    longitude = city.longitude,
    timezoneOffsetMinutes = offsetMinutes,
    current =
      CurrentWeather(
        tempC = jsRound(payload.current.temperature2m),
        feelsLikeC = jsRound(payload.current.apparentTemperature),
        condition = currentCondition.condition,
        conditionText = currentCondition.text,
        summaryNote = summaryNote,
        humidity = jsRound(payload.current.relativeHumidity2m),
        windKmh = jsRound(payload.current.windSpeed10m),
        windDirection = degreesToCompass(payload.current.windDirection10m),
        precipChance = currentPrecip,
        airQuality = aqiValue,
        uvIndex = jsRound(payload.current.uvIndex ?: 0.0),
      ),
    hourly = hourly,
    daily = daily,
    alerts = alerts,
    radarHotspots =
      listOf(
        RadarHotspot(48.0, 42.0, 18.0, minOf(1.0, maxOf(0.25, currentPrecipRaw / 100.0))),
        RadarHotspot(64.0, 58.0, 14.0, minOf(0.9, maxOf(0.2, currentPrecipRaw / 120.0))),
        RadarHotspot(34.0, 66.0, 11.0, 0.35),
      ),
    isLiveFetched = true,
  )
}

private fun utcCalendar(millis: Long): Calendar =
  Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = millis }

private fun utcIsoOfNow(offsetMinutes: Int): String {
  val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
  format.timeZone = TimeZone.getTimeZone("UTC")
  return format.format(Date(System.currentTimeMillis() + offsetMinutes * 60_000L))
}

private fun dayLabelFromIso(dateStr: String): String {
  val parts = dateStr.split("-")
  if (parts.size < 3) return dateStr
  val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
  calendar.clear()
  calendar.set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt())
  return formatDayLabel(calendar.time)
}

private fun sliceClock(
  iso: String?,
  fallback: String,
): String = if (iso != null && iso.length >= 16) iso.substring(11, 16) else fallback
