package com.gestaobem.aura

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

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

fun formatGmtOffset(offsetMinutes: Int): String {
  val sign = if (offsetMinutes >= 0) "+" else "-"
  val absMinutes = kotlin.math.abs(offsetMinutes)
  val hours = absMinutes / 60
  val minutes = absMinutes % 60
  return formatGmtClock(sign, hours, minutes)
}

private fun formatGmtClock(
  sign: String,
  hours: Int,
  minutes: Int,
): String =
  if (minutes == 0) {
    "GMT $sign$hours"
  } else {
    "GMT $sign$hours:${minutes.toString().padStart(2, '0')}"
  }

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
  val baseDay = utcMidnight(shifted.timeInMillis)
  return city.copy(
    hourly = rebaseHourly(city.hourly, baseHour),
    daily = rebaseDaily(city.daily, baseDay),
  )
}

private fun rebaseHourly(
  hourly: List<HourlyPoint>,
  baseHour: Int,
): List<HourlyPoint> =
  hourly.mapIndexed { index, point ->
    point.copy(timeLabel = formatHourFrom24((baseHour + index) % 24))
  }

private fun rebaseDaily(
  daily: List<DailyOutlook>,
  baseDayCalendar: Calendar,
): List<DailyOutlook> =
  daily.mapIndexed { index, day ->
    val dayCal = utcCalendar(baseDayCalendar.timeInMillis)
    dayCal.add(Calendar.DAY_OF_YEAR, index)
    day.copy(dayLabel = formatDayLabel(dayCal.time))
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
  return FormattedClock(
    time = formatTime12(hours24, minutes),
    time24 = formatTime24(hours24, minutes),
    seconds = seconds.toString().padStart(2, '0'),
    period = if (hours24 >= 12) "PM" else "AM",
    gmtLabel = gmtLabel,
    dateLabel = localDateLabel(shifted, language),
    progress = ((hours24 % 12) + minutes / 60.0 + seconds / 3600.0) / 12.0,
  )
}

private fun formatTime12(
  hours24: Int,
  minutes: Int,
): String {
  val hour = hours24 % 12
  val hours12 = if (hour == 0) 12 else hour
  return "$hours12:${minutes.toString().padStart(2, '0')}"
}

private fun formatTime24(
  hours24: Int,
  minutes: Int,
): String = "${hours24.toString().padStart(2, '0')}:${minutes.toString().padStart(2, '0')}"

private fun localDateLabel(
  shifted: Calendar,
  language: AppLanguage,
): String {
  val day = shifted.get(Calendar.DAY_OF_MONTH)
  val weekday = WEEKDAYS[shifted.get(Calendar.DAY_OF_WEEK) - 1]
  val month = MONTHS[shifted.get(Calendar.MONTH)]
  return if (language == AppLanguage.PT_BR) {
    "${PT_WEEKDAYS[weekday]}, $day ${PT_MONTHS[month]}"
  } else {
    "$weekday, $month $day"
  }
}

internal fun utcCalendar(millis: Long): Calendar =
  Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = millis }

private fun utcMidnight(millis: Long): Calendar =
  utcCalendar(millis).apply {
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
  }

internal fun utcIsoOfNow(offsetMinutes: Int): String {
  val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
  format.timeZone = TimeZone.getTimeZone("UTC")
  return format.format(Date(System.currentTimeMillis() + offsetMinutes * 60_000L))
}

internal fun dayLabelFromIso(dateStr: String): String {
  val parts = dateStr.split("-")
  if (parts.size < 3) return dateStr
  val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
  calendar.clear()
  calendar.set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt())
  return formatDayLabel(calendar.time)
}
