package com.gestaobem.auraweather

import com.gestaobem.aura.RadarLayer

sealed class AuraAction {
  data object Search : AuraAction()

  data object ToggleUnit : AuraAction()

  data object ToggleLanguage : AuraAction()

  data object HourlyPrev : AuraAction()

  data object HourlyNext : AuraAction()

  data object RadarNext : AuraAction()

  data class SetRadarLayer(
    val layer: RadarLayer,
  ) : AuraAction()

  data object Settings : AuraAction()

  data object Alerts : AuraAction()

  data object ShowAllSections : AuraAction()

  data class SelectCity(
    val cityId: String,
  ) : AuraAction()
}
