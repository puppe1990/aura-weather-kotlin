package com.gestaobem.aura

private val PT_CONDITIONS =
  mapOf(
    WeatherCondition.LIGHT_RAIN_NIGHT to "Chuva leve",
    WeatherCondition.CLEAR_NIGHT to "Noite limpa",
    WeatherCondition.PARTLY_CLOUDY_NIGHT to "Parcialmente nublado",
    WeatherCondition.PARTLY_CLOUDY_DAY to "Parcialmente nublado",
    WeatherCondition.SUNNY to "Ensolarado",
    WeatherCondition.MOSTLY_SUNNY to "Predomínio de sol",
    WeatherCondition.RAINY to "Chuvoso",
    WeatherCondition.DRIZZLE to "Garoa",
    WeatherCondition.SCATTERED_SHOWERS to "Pancadas de chuva",
    WeatherCondition.THUNDERSTORMS to "Tempestades",
    WeatherCondition.CLOUDY to "Nublado",
  )

private val EN_CONDITIONS =
  mapOf(
    WeatherCondition.LIGHT_RAIN_NIGHT to "Light Rain Shower",
    WeatherCondition.CLEAR_NIGHT to "Clear Night",
    WeatherCondition.PARTLY_CLOUDY_NIGHT to "Partly Cloudy",
    WeatherCondition.PARTLY_CLOUDY_DAY to "Partly Cloudy",
    WeatherCondition.SUNNY to "Sunny",
    WeatherCondition.MOSTLY_SUNNY to "Mostly Sunny",
    WeatherCondition.RAINY to "Rainy",
    WeatherCondition.DRIZZLE to "Light Drizzle",
    WeatherCondition.SCATTERED_SHOWERS to "Scattered Showers",
    WeatherCondition.THUNDERSTORMS to "Thunderstorms",
    WeatherCondition.CLOUDY to "Cloudy",
  )

fun conditionLabel(
  condition: WeatherCondition,
  language: AppLanguage,
): String =
  if (language ==
    AppLanguage.PT_BR
  ) {
    PT_CONDITIONS[condition] ?: condition.wire
  } else {
    EN_CONDITIONS[condition] ?: condition.wire
  }

private val PT_SUMMARIES =
  mapOf(
    "Rain expected until 1:00 AM" to "Chuva prevista até 1:00",
    "Crisp clear skies through morning" to "Céu limpo e nítido durante a manhã",
    "Breezy Atlantic rain easing after midnight" to "Chuva atlântica com vento, diminuindo após a meia-noite",
    "Dry cold front settling overnight" to "Frente fria seca se estabilizando durante a noite",
    "Gentle ocean breeze along Guanabara Bay" to "Brisa suave do mar na Baía de Guanabara",
    "Calm winter cloud deck over the Seine" to "Nuvens de inverno calmas sobre o Sena",
  )

private val PRECIP_SUMMARY = Regex("Precipitation likely over the next several hours \\((\\d+)% chance\\)")
private val LIVE_SUMMARY = Regex("^(.+) conditions continuing with gentle (.+) winds$")

fun summaryText(
  note: String,
  condition: WeatherCondition,
  language: AppLanguage,
): String {
  if (language == AppLanguage.EN) return note
  PT_SUMMARIES[note]?.let { return it }
  if (note.startsWith("Clear skies expected")) return "Céu limpo com condições calmas durante o período"
  return translateLiveSummary(note, condition, language)
}

private fun translateLiveSummary(
  note: String,
  condition: WeatherCondition,
  language: AppLanguage,
): String {
  val precipMatch = PRECIP_SUMMARY.find(note)
  if (precipMatch != null) {
    return "Precipitação provável nas próximas horas (${precipMatch.groupValues[1]}% de chance)"
  }
  val liveMatch = LIVE_SUMMARY.find(note) ?: return note
  return "${conditionLabel(condition, language)} com ventos suaves de ${liveMatch.groupValues[2]}"
}
