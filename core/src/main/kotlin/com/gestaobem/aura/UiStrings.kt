package com.gestaobem.aura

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
  val resetLayout: String get() = if (pt) "Mostrar layout padrão" else "Reset layout"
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
