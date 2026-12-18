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

fun summaryText(
  note: String,
  condition: WeatherCondition,
  language: AppLanguage,
): String {
  if (language == AppLanguage.EN) return note
  PT_SUMMARIES[note]?.let { return it }
  if (note.startsWith("Clear skies expected")) {
    return "Céu limpo com condições calmas durante o período"
  }
  val precipMatch = Regex("Precipitation likely over the next several hours \\((\\d+)% chance\\)").find(note)
  if (precipMatch != null) {
    return "Precipitação provável nas próximas horas (${precipMatch.groupValues[1]}% de chance)"
  }
  val liveMatch = Regex("^(.+) conditions continuing with gentle (.+) winds$").find(note)
  if (liveMatch != null) {
    return "${conditionLabel(condition, language)} com ventos suaves de ${liveMatch.groupValues[2]}"
  }
  return note
}

class UiStrings(
  val language: AppLanguage,
) {
  private val pt = language == AppLanguage.PT_BR

  val brand: String = "AURA WEATHER"
  val searchPlaceholder: String get() = if (pt) "Buscar cidade ou bairro..." else "Search city or neighborhood..."
  val useMyLocation: String get() = if (pt) "Usar minha localização" else "Use my location"
  val myLocation: String get() = if (pt) "Minha localização" else "My location"
  val matchingLocations: String get() = if (pt) "Cidades encontradas" else "Matching Locations"
  val featuredCities: String get() = if (pt) "Cidades em destaque" else "Featured Cities"
  val savedLocations: String get() = if (pt) "Cidades salvas" else "Saved Locations"
  val searching: String get() = if (pt) "Buscando…" else "Searching…"
  val localTime: String get() = if (pt) "Hora local" else "Local time"
  val hourlyTitle: String get() = if (pt) "Previsão por hora" else "Hourly Forecast"
  val metricsTitle: String get() = if (pt) "Métricas do tempo" else "Weather Metrics"
  val humidity: String get() = if (pt) "Umidade" else "Humidity"
  val wind: String get() = if (pt) "Vento" else "Wind Speed"
  val precipitation: String get() = if (pt) "Chuva" else "Precipitation"
  val airQuality: String get() = if (pt) "Qual. ar" else "Air Quality"
  val uv: String get() = if (pt) "UV" else "UV Index"
  val outlookTitle: String get() = if (pt) "Previsão de 7 dias" else "7-Day Outlook"
  val radarTitle: String get() = if (pt) "Radar ao vivo" else "Live Radar Map"
  val radarRain: String get() = if (pt) "Chuva" else "Rain"
  val radarWind: String get() = if (pt) "Vento" else "Wind"
  val radarTemp: String get() = if (pt) "Temp" else "Temp"
  val customize: String get() = if (pt) "Personalizar painel" else "Customize dashboard"
  val showAll: String get() = if (pt) "Mostrar tudo" else "Show all"
  val textSize: String get() = if (pt) "Tamanho da fonte" else "Text size"
  val resetLayout: String get() = if (pt) "Restaurar layout" else "Reset layout"
  val saved: String get() = if (pt) "Salva" else "Saved"
  val myLocationError: String get() =
    if (pt) {
      "Não foi possível obter sua localização. Verifique a permissão e tente novamente."
    } else {
      "Could not get your location. Check the permission and try again."
    }

  fun noMatches(query: String): String =
    if (pt) "Nenhuma cidade encontrada para “$query”." else "No cities matched “$query”."

  fun feelsLike(temp: String): String = if (pt) "Sensação de $temp" else "Feels like $temp"

  fun sectionName(section: DashboardSection): String =
    when (section) {
      DashboardSection.CLOCK -> if (pt) "Relógio" else "Clock"
      DashboardSection.CURRENT -> if (pt) "Condição atual" else "Current conditions"
      DashboardSection.HOURLY -> if (pt) "Previsão por hora" else "Hourly forecast"
      DashboardSection.METRICS -> if (pt) "Métricas do tempo" else "Weather metrics"
      DashboardSection.OUTLOOK -> if (pt) "Previsão de 7 dias" else "7-day outlook"
      DashboardSection.RADAR -> if (pt) "Radar ao vivo" else "Live radar"
    }

  fun aqiLabel(tone: String): String =
    when (tone) {
      "good" -> if (pt) "Boa" else "Good"
      "moderate" -> if (pt) "Moderada" else "Moderate"
      else -> if (pt) "Insalubre" else "Unhealthy"
    }

  fun uvLabel(tone: String): String =
    when (tone) {
      "low" -> if (pt) "Baixo" else "Low"
      "moderate" -> if (pt) "Moderado" else "Moderate"
      else -> if (pt) "Alto" else "High"
    }

  fun fontScaleLabel(scale: Double): String =
    when {
      kotlin.math.abs(scale - 1.15) < 1e-9 -> if (pt) "Grande" else "Large"
      kotlin.math.abs(scale - 1.3) < 1e-9 -> if (pt) "Maior" else "Larger"
      else -> if (pt) "Normal" else "Normal"
    }
}
