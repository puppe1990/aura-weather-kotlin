package com.gestaobem.auraweather

import android.app.Activity
import android.app.AlertDialog
import com.gestaobem.aura.AppLanguage
import com.gestaobem.aura.CityWeather
import com.gestaobem.aura.UiStrings

fun showWeatherAlertsDialog(
  activity: Activity,
  strings: UiStrings,
  city: CityWeather,
) {
  val pt = strings.language == AppLanguage.PT_BR
  val message = alertsMessage(city, pt)
  AlertDialog
    .Builder(activity)
    .setTitle(alertsTitle(pt))
    .setMessage(message)
    .setPositiveButton("OK", null)
    .show()
}

private fun alertsTitle(pt: Boolean): String = if (pt) "Avisos meteorológicos" else "Weather Advisories"

private fun alertsMessage(
  city: CityWeather,
  pt: Boolean,
): String {
  if (city.alerts.isEmpty()) {
    return if (pt) {
      "Nenhum aviso meteorológico ativo para ${city.name}."
    } else {
      "No active weather advisories for ${city.name}."
    }
  }
  return city.alerts.joinToString("\n\n") { "${it.title}\n${it.timeframe}\n${it.description}" }
}
