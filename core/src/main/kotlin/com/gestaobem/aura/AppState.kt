package com.gestaobem.aura

data class AuraState(
  val unit: TemperatureUnit = TemperatureUnit.C,
  val language: AppLanguage = AppLanguage.EN,
  val city: CityWeather = PRESET_CITIES.first(),
  val hourlyStart: Int = 0,
  val radarLayer: RadarLayer = RadarLayer.PRECIPITATION,
  val hiddenSections: List<DashboardSection> = emptyList(),
  val fontScale: Double = 1.0,
  val layout: DashboardLayout = DEFAULT_LAYOUT,
  val savedCities: List<CityWeather> = PRESET_CITIES.take(4),
) {
  fun toggleUnit(): AuraState = copy(unit = if (unit == TemperatureUnit.C) TemperatureUnit.F else TemperatureUnit.C)

  fun toggleLanguage(): AuraState = copy(language = language.toggled())

  fun selectCity(city: CityWeather): AuraState = copy(city = city, hourlyStart = 0)

  fun shiftHourly(
    delta: Int,
    visibleCount: Int = 6,
  ): AuraState {
    val page = paginateHourly(city.hourly, hourlyStart + delta, visibleCount)
    return copy(hourlyStart = page.clampedStart)
  }

  fun cycleRadarLayer(): AuraState = copy(radarLayer = radarLayer.next())

  fun toggleSection(section: DashboardSection): AuraState {
    val next = if (section in hiddenSections) hiddenSections - section else hiddenSections + section
    return copy(hiddenSections = DASHBOARD_SECTIONS.filter { it in next })
  }

  fun cycleFontScale(): AuraState = copy(fontScale = nextFontScale(fontScale))

  fun toggleSaved(city: CityWeather): AuraState {
    val exists = savedCities.any { it.id == city.id }
    val next = if (exists) savedCities.filter { it.id != city.id } else savedCities + city
    return copy(savedCities = next)
  }
}

fun nextFontScale(current: Double): Double {
  val index = FONT_SCALES.indexOfFirst { kotlin.math.abs(it - current) < 1e-9 }
  return if (index < 0) 1.0 else FONT_SCALES[(index + 1) % FONT_SCALES.size]
}
