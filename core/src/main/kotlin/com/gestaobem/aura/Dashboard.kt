package com.gestaobem.aura

import org.json.JSONArray
import org.json.JSONObject

enum class DashboardSection(
  val wire: String,
) {
  CLOCK("clock"),
  CURRENT("current"),
  HOURLY("hourly"),
  METRICS("metrics"),
  OUTLOOK("outlook"),
  RADAR("radar"),
  ;

  companion object {
    fun fromWire(value: String): DashboardSection? = entries.firstOrNull { it.wire == value }
  }
}

val DASHBOARD_SECTIONS: List<DashboardSection> = DashboardSection.entries

data class DashboardLayout(
  val order: List<DashboardSection>,
  val sizes: Map<DashboardSection, Int>,
)

val DEFAULT_LAYOUT: DashboardLayout =
  DashboardLayout(
    order = DASHBOARD_SECTIONS.toList(),
    sizes = DASHBOARD_SECTIONS.associateWith { 1 },
  )

fun parseDashboardLayout(raw: String?): DashboardLayout {
  if (raw.isNullOrEmpty()) {
    return DEFAULT_LAYOUT.copy(
      order = DEFAULT_LAYOUT.order.toList(),
      sizes = DEFAULT_LAYOUT.sizes.toMap(),
    )
  }
  return try {
    val parsed = JSONObject(raw)
    val order = parseSectionOrder(parsed.optJSONArray("order"))
    val sizes = parseSizes(parsed.optJSONObject("sizes"))
    DashboardLayout(order, sizes)
  } catch (_: Exception) {
    DEFAULT_LAYOUT.copy(order = DEFAULT_LAYOUT.order.toList(), sizes = DEFAULT_LAYOUT.sizes.toMap())
  }
}

private fun parseSectionOrder(array: JSONArray?): List<DashboardSection> {
  val order = mutableListOf<DashboardSection>()
  if (array != null) {
    for (index in 0 until array.length()) {
      val item = array.opt(index) as? String ?: continue
      val section = DashboardSection.fromWire(item) ?: continue
      if (section !in order) order.add(section)
    }
  }
  for (section in DASHBOARD_SECTIONS) if (section !in order) order.add(section)
  return order
}

private fun parseSizes(raw: JSONObject?): Map<DashboardSection, Int> {
  val sizes = DEFAULT_LAYOUT.sizes.toMutableMap()
  if (raw == null) return sizes
  for (section in DASHBOARD_SECTIONS) {
    val size = sectionSize(raw.opt(section.wire)) ?: continue
    sizes[section] = size
  }
  return sizes
}

private fun sectionSize(value: Any?): Int? {
  val number = value as? Number ?: return null
  val asInt = number.toDouble()
  return if (asInt == 1.0 || asInt == 2.0 || asInt == 3.0) asInt.toInt() else null
}

fun nextSectionSize(size: Int): Int =
  when (size) {
    1 -> 2
    2 -> 3
    else -> 1
  }

fun parseHiddenSections(raw: String?): List<DashboardSection> {
  if (raw.isNullOrEmpty()) return emptyList()
  return try {
    val parsed = JSONArray(raw)
    val hidden = (0 until parsed.length()).mapNotNull { parsed.opt(it) as? String }
    DASHBOARD_SECTIONS.filter { it.wire in hidden }
  } catch (_: Exception) {
    emptyList()
  }
}

val FONT_SCALES: List<Double> = listOf(1.0, 1.15, 1.3)

fun parseFontScale(raw: String?): Double {
  val value = raw?.trim()?.toDoubleOrNull() ?: return 1.0
  return FONT_SCALES.firstOrNull { kotlin.math.abs(it - value) < 1e-9 } ?: 1.0
}
